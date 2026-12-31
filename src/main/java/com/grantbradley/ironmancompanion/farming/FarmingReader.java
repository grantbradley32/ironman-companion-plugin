/*
 * Copyright (c) 2018 Abex
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *     list of conditions and the following disclaimer.
 *  2. Redistributions in binary form must reproduce the above copyright notice,
 *     this list of conditions and the following disclaimer in the documentation
 *     and/or other materials provided with the distribution.
 *
 *  THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 *  ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 *  WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 *  DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 *  ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 *  (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 *  LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 *  ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 *  (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 *  SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.grantbradley.ironmancompanion.farming;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.timetracking.SummaryState;
import net.runelite.client.plugins.timetracking.Tab;
import net.runelite.client.plugins.timetracking.TimeTrackingConfig;

/**
 * Reads farming patches and bird houses from the data RuneLite's Time Tracking
 * plugin saves in your RuneScape profile settings. The prediction and tick
 * maths are adapted from RuneLite's FarmingTracker and BirdHouseTracker
 * (BSD 2-clause licence, notice above).
 */
public class FarmingReader
{
	private static final int BIRD_HOUSE_DURATION = 50 * 60;

	private final ConfigManager configManager;
	private final Client client;
	private final FarmingWorld world = new FarmingWorld();

	public FarmingReader(ConfigManager configManager, Client client)
	{
		this.configManager = configManager;
		this.client = client;
	}

	/** The game variables of every herb patch, used to recognise patch objects. */
	public java.util.Set<Integer> allHerbVarbits()
	{
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		for (Set<FarmingPatch> tab : world.getTabs().values())
		{
			for (FarmingPatch patch : tab)
			{
				if (patch.getImplementation() == PatchImplementation.HERB)
				{
					ids.add(patch.getVarbit());
				}
			}
		}
		return ids;
	}

	/** The game variables of the herb patches in the area you're standing in. */
	public java.util.Set<Integer> herbVarbitsHere()
	{
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return ids;
		}
		WorldPoint here = WorldPoint.fromLocalInstance(client, player.getLocalLocation());
		for (FarmingRegion region : world.getRegionsForLocation(here))
		{
			for (FarmingPatch patch : region.getPatches())
			{
				if (patch.getImplementation() == PatchImplementation.HERB)
				{
					ids.add(patch.getVarbit());
				}
			}
		}
		return ids;
	}

	/**
	 * Herb patches in the area you're standing in, read live from the game:
	 * region name to "WEEDS", "GROWING", "HARVESTABLE", "DISEASED", "DEAD" or "EMPTY".
	 * Call on the client thread.
	 */
	public Map<String, String> herbStatesHere()
	{
		Map<String, String> states = new LinkedHashMap<>();
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return states;
		}
		WorldPoint here = WorldPoint.fromLocalInstance(client, player.getLocalLocation());
		for (FarmingRegion region : world.getRegionsForLocation(here))
		{
			for (FarmingPatch patch : region.getPatches())
			{
				if (patch.getImplementation() != PatchImplementation.HERB)
				{
					continue;
				}
				PatchState state = patch.getImplementation().forVarbitValue(client.getVarbitValue(patch.getVarbit()));
				if (state == null)
				{
					continue;
				}
				// A fully raked patch is still "weeds" at stage 0; report it as empty
				String name = state.getProduce() == Produce.WEEDS
					? (state.getStage() == 0 ? "EMPTY" : "WEEDS")
					: state.getCropState().name();
				states.put(region.getName(), name);
			}
		}
		return states;
	}

	/** One entry per farming tab plus bird houses: name, state, readyAt. */
	public List<Map<String, Object>> timers()
	{
		List<Map<String, Object>> timers = new ArrayList<>();
		long now = Instant.now().getEpochSecond();
		for (Map.Entry<Tab, Set<FarmingPatch>> tab : world.getTabs().entrySet())
		{
			long latest = 0;
			boolean allUnknown = true;
			boolean allEmpty = true;
			for (FarmingPatch patch : tab.getValue())
			{
				PatchPrediction p = predictPatch(patch);
				if (p == null || p.getProduce().getItemID() < 0)
				{
					continue;
				}
				allUnknown = false;
				if (p.getProduce() != Produce.WEEDS && p.getProduce() != Produce.SCARECROW
					&& p.getCropState() != CropState.EMPTY && p.getCropState() != CropState.FILLING)
				{
					allEmpty = false;
					latest = Math.max(latest, p.getDoneEstimate());
				}
			}
			SummaryState state = allUnknown ? SummaryState.UNKNOWN
				: allEmpty ? SummaryState.EMPTY
				: latest <= now ? SummaryState.COMPLETED
				: SummaryState.IN_PROGRESS;
			timers.add(timer(tab.getKey().getName(), state, state == SummaryState.IN_PROGRESS ? latest : 0));
		}
		timers.add(birdHouses(now));
		return timers;
	}

	/** Every patch with something growing: crop, state, stage and ready time. */
	public List<Map<String, Object>> patches()
	{
		List<Map<String, Object>> patches = new ArrayList<>();
		for (Map.Entry<Tab, Set<FarmingPatch>> tab : world.getTabs().entrySet())
		{
			for (FarmingPatch patch : tab.getValue())
			{
				PatchPrediction p = predictPatch(patch);
				if (p == null || p.getProduce() == null)
				{
					continue;
				}
				Map<String, Object> m = new LinkedHashMap<>();
				m.put("tab", tab.getKey().getName());
				m.put("location", patch.getRegion().getName());
				if (patch.getName() != null && !patch.getName().isEmpty())
				{
					m.put("patch", patch.getName());
				}
				m.put("crop", p.getProduce().getName());
				m.put("cropItemId", p.getProduce().getItemID());
				m.put("state", p.getCropState() == null ? "UNKNOWN" : p.getCropState().name());
				m.put("stage", p.getStage());
				m.put("stages", p.getStages());
				if (p.getDoneEstimate() > 0)
				{
					m.put("readyAt", Instant.ofEpochSecond(p.getDoneEstimate()).toString());
				}
				patches.add(m);
			}
		}
		return patches;
	}

	private Map<String, Object> birdHouses(long now)
	{
		boolean any = false;
		boolean allEmpty = true;
		long latest = 0;
		for (BirdHouseSpace space : BirdHouseSpace.values())
		{
			String stored = configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP,
				TimeTrackingConfig.BIRD_HOUSE + "." + space.getVarp());
			long[] parsed = parse(stored);
			if (parsed == null)
			{
				continue;
			}
			any = true;
			BirdHouseState state = BirdHouseState.fromVarpValue((int) parsed[0]);
			if (state != BirdHouseState.EMPTY)
			{
				allEmpty = false;
			}
			if (state == BirdHouseState.SEEDED)
			{
				latest = Math.max(latest, parsed[1] + BIRD_HOUSE_DURATION);
			}
		}
		SummaryState state = !any ? SummaryState.UNKNOWN
			: allEmpty ? SummaryState.EMPTY
			: latest <= now ? SummaryState.COMPLETED
			: SummaryState.IN_PROGRESS;
		return timer("Bird houses", state, state == SummaryState.IN_PROGRESS ? latest : 0);
	}

	private static Map<String, Object> timer(String name, SummaryState state, long readyAt)
	{
		Map<String, Object> t = new LinkedHashMap<>();
		t.put("name", name);
		t.put("state", state.name());
		if (readyAt > 0)
		{
			t.put("readyAt", Instant.ofEpochSecond(readyAt).toString());
		}
		return t;
	}

	/** "value:unixTime" as saved by Time Tracking, or null. */
	private static long[] parse(String stored)
	{
		if (stored == null)
		{
			return null;
		}
		String[] parts = stored.split(":");
		if (parts.length != 2)
		{
			return null;
		}
		try
		{
			long[] out = {Integer.parseInt(parts[0]), Long.parseLong(parts[1])};
			return out[1] > 0 ? out : null;
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	// Adapted from RuneLite's FarmingTracker.predictPatch
	private PatchPrediction predictPatch(FarmingPatch patch)
	{
		long unixNow = Instant.now().getEpochSecond();
		// Autoweed.ON is stored as its position, 2
		boolean autoweed = "2".equals(configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP, TimeTrackingConfig.AUTOWEED));

		long[] parsed = parse(configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP, patch.configKey()));
		if (parsed == null)
		{
			return null;
		}
		PatchState state = patch.getImplementation().forVarbitValue((int) parsed[0]);
		if (state == null)
		{
			return null;
		}

		int stage = state.getStage();
		int stages = state.getStages();
		int tickrate = state.getTickRate();
		if (client.getWorldType().contains(WorldType.SEASONAL))
		{
			tickrate = tickrate / 5;
		}
		if (autoweed && state.getProduce() == Produce.WEEDS)
		{
			stage = 0;
			stages = 1;
			tickrate = 0;
		}

		long doneEstimate = 0;
		if (tickrate > 0)
		{
			long tickNow = getTickTime(tickrate, 0, unixNow);
			long tickTime = getTickTime(tickrate, 0, parsed[1]);
			int delta = (int) (tickNow - tickTime) / (tickrate * 60);
			doneEstimate = getTickTime(tickrate, stages - 1 - stage, tickTime);
			stage = Math.min(stage + delta, stages - 1);
		}
		return new PatchPrediction(state.getProduce(), state.getCropState(), doneEstimate, stage, stages);
	}

	// Adapted from RuneLite's FarmingTracker.getTickTime
	private long getTickTime(int tickRate, int ticks, long requestedTime)
	{
		Integer precision = configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP, TimeTrackingConfig.FARM_TICK_OFFSET_PRECISION, int.class);
		Integer offset = configManager.getRSProfileConfiguration(TimeTrackingConfig.CONFIG_GROUP, TimeTrackingConfig.FARM_TICK_OFFSET, int.class);
		long offsetSeconds = 0L;
		if (precision != null && offset != null && (precision >= tickRate || precision >= 40))
		{
			offsetSeconds = (offset % tickRate) * 60L;
		}
		long now = requestedTime + offsetSeconds;
		long currentTick = now - (now % (tickRate * 60L));
		return currentTick + ((long) ticks * tickRate * 60) - offsetSeconds;
	}
}
