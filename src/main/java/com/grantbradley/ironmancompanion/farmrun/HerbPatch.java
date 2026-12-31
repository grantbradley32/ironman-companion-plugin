package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import java.util.function.Function;
import net.runelite.api.coords.WorldPoint;

/**
 * The herb patches in route order. Each one names the farming region it
 * belongs to (as RuneLite's farming data calls it), and reads from the
 * settings how you get there (Off leaves it out of your run).
 */
public enum HerbPatch
{
	ARDOUGNE("Ardougne", "Ardougne", new WorldPoint(2667, 3375, 0), IronmanCompanionConfig::travelArdougne),
	CATHERBY("Catherby", "Catherby", new WorldPoint(2810, 3464, 0), IronmanCompanionConfig::travelCatherby),
	FALADOR("Falador", "Falador", new WorldPoint(3055, 3308, 0), IronmanCompanionConfig::travelFalador),
	MORYTANIA("Port Phasmatys", "Morytania", new WorldPoint(3602, 3526, 0), IronmanCompanionConfig::travelMorytania),
	HOSIDIUS("Hosidius", "Kourend", new WorldPoint(1735, 3555, 0), IronmanCompanionConfig::travelHosidius),
	FARMING_GUILD("Farming Guild", "Farming Guild", new WorldPoint(1239, 3727, 0), IronmanCompanionConfig::travelFarmingGuild),
	ORTUS("Ortus Farm", "Civitas illa Fortis", new WorldPoint(1586, 3099, 0), IronmanCompanionConfig::travelOrtus),
	TROLL_STRONGHOLD("Troll Stronghold", "Troll Stronghold", new WorldPoint(2828, 3696, 0), IronmanCompanionConfig::travelTrollStronghold),
	WEISS("Weiss", "Weiss", new WorldPoint(2847, 3933, 0), IronmanCompanionConfig::travelWeiss),
	HARMONY("Harmony Island", "Harmony", new WorldPoint(3790, 2838, 0), IronmanCompanionConfig::travelHarmony);

	public final String label;
	/** The region name used by the farming data (FarmingWorld). */
	public final String regionName;
	/** Where the patch is (from the OSRS Wiki's map), for pointing the way there. */
	public final WorldPoint location;
	private final Function<IronmanCompanionConfig, ? extends Travel> travel;

	HerbPatch(String label, String regionName, WorldPoint location, Function<IronmanCompanionConfig, ? extends Travel> travel)
	{
		this.label = label;
		this.regionName = regionName;
		this.location = location;
		this.travel = travel;
	}

	/** In your run unless its travel setting is Off. */
	public boolean enabled(IronmanCompanionConfig config)
	{
		return !travel(config).isOff();
	}

	public Travel travel(IronmanCompanionConfig config)
	{
		return travel.apply(config);
	}
}
