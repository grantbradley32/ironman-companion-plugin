package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;

/**
 * Works out what to do right now, the way Quest Helper does: which item to
 * click, which patch to go to, and a one-line instruction. It also keeps track
 * of the herb patch objects in the loaded area so the plugin can outline the
 * right one and point a hint arrow at it. Runs on the client thread.
 */
public class FarmRunGuide
{
	/** What the current stop needs from you. */
	public enum Phase
	{
		NONE, TRAVEL, RAKE, CLEAR, CURE, HARVEST, PLANT, COMPOST
	}

	// Herb patch objects (base ids); patches not listed are recognised by name
	private static final Set<Integer> HERB_PATCH_IDS = new HashSet<>(Arrays.asList(8150, 8151, 8152, 8153, 9372, 18816, 27115));

	private final Client client;
	private final IronmanCompanionConfig config;
	private final Set<GameObject> patchesInScene = new HashSet<>();

	private Phase phase = Phase.NONE;
	private String instruction;
	private List<ItemReq> clickItems = Collections.emptyList();

	public FarmRunGuide(Client client, IronmanCompanionConfig config)
	{
		this.client = client;
		this.config = config;
	}

	// ---- herb patch objects in the loaded area ----

	public void objectSpawned(GameObject object)
	{
		if (isHerbPatch(object))
		{
			patchesInScene.add(object);
		}
	}

	public void objectDespawned(GameObject object)
	{
		patchesInScene.remove(object);
	}

	public void sceneCleared()
	{
		patchesInScene.clear();
	}

	private boolean isHerbPatch(GameObject object)
	{
		if (HERB_PATCH_IDS.contains(object.getId()))
		{
			return true;
		}
		ObjectComposition def = client.getObjectDefinition(object.getId());
		return def != null && def.getImpostorIds() != null && "Herb patch".equalsIgnoreCase(def.getName());
	}

	/** The herb patch to walk to, if you're at the current stop. */
	public GameObject targetPatch()
	{
		if (phase == Phase.NONE || phase == Phase.TRAVEL)
		{
			return null;
		}
		Player me = client.getLocalPlayer();
		GameObject best = null;
		int bestDist = Integer.MAX_VALUE;
		for (GameObject o : patchesInScene)
		{
			if (o.getPlane() != client.getPlane())
			{
				continue;
			}
			int d = me == null ? 0 : o.getWorldLocation().distanceTo(me.getWorldLocation());
			if (d < bestDist)
			{
				bestDist = d;
				best = o;
			}
		}
		return best;
	}

	// ---- what to do now ----

	public Phase phase()
	{
		return phase;
	}

	public String instruction()
	{
		return instruction;
	}

	/** Items to click right now (shown filled in your inventory or equipment). */
	public boolean shouldClick(String itemName)
	{
		for (ItemReq r : clickItems)
		{
			if (r.matches(itemName))
			{
				return true;
			}
		}
		return false;
	}

	/** Recalculate from the run and the herb patches around you. */
	public void update(FarmRun run, Map<String, String> herbStatesHere)
	{
		FarmRun.Step step = run.isActive() ? run.current() : null;
		if (step == null)
		{
			set(Phase.NONE, null);
			return;
		}
		String state = herbStatesHere.get(step.patch.regionName);
		if (state == null)
		{
			List<ItemReq> items = new ArrayList<>();
			for (ItemReq r : step.travel.items())
			{
				if (!r.optional || r.label.contains("staff"))
				{
					items.add(r);
				}
			}
			set(Phase.TRAVEL, step.travel.how(), items);
			return;
		}
		ItemReq seed = ItemReq.supply(config.herbSeed().itemName, 1, config.herbSeed().itemName);
		ItemReq compost = config.herbCompost().req(1);
		switch (state)
		{
			case "WEEDS":
				set(Phase.RAKE, "Rake the weeds off the patch", ItemReq.of("Rake", 1, "Rake"));
				break;
			case "DEAD":
				set(Phase.CLEAR, "Clear the dead herbs with a spade", ItemReq.of("Spade", 1, "Spade"));
				break;
			case "DISEASED":
				set(Phase.CURE, "Cure the patch with plant cure, or dig it up", ItemReq.of("Plant cure", 1, "Plant cure"));
				break;
			case "HARVESTABLE":
				set(Phase.HARVEST, "Pick the herbs");
				break;
			case "EMPTY":
				if (compost != null && !step.composted)
				{
					set(Phase.PLANT, "Use your " + compostName() + ", then plant a " + seedName(), compost, seed);
				}
				else
				{
					set(Phase.PLANT, "Plant a " + seedName(), seed);
				}
				break;
			case "GROWING":
				if (compost != null && !step.composted)
				{
					// Planted but not composted yet: don't move on until it is
					set(Phase.COMPOST, "Use your " + compostName() + " on the herbs before moving on", compost);
					break;
				}
				set(Phase.NONE, null);
				break;
			default:
				set(Phase.NONE, null);
		}
	}

	private String seedName()
	{
		return config.herbSeed().itemName.toLowerCase();
	}

	private String compostName()
	{
		return config.herbCompost() == Compost.BOTTOMLESS ? "bottomless compost bucket" : config.herbCompost().toString().toLowerCase();
	}

	private void set(Phase phase, String instruction, ItemReq... items)
	{
		set(phase, instruction, Arrays.asList(items));
	}

	private void set(Phase phase, String instruction, List<ItemReq> items)
	{
		this.phase = phase;
		this.instruction = instruction;
		this.clickItems = items;
	}
}
