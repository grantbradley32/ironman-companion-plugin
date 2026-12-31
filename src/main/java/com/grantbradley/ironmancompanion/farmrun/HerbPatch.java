package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import java.util.function.Function;

/**
 * The herb patches in route order. Each one names the farming region it
 * belongs to (as RuneLite's farming data calls it), and reads from the
 * settings how you get there (Off leaves it out of your run).
 */
public enum HerbPatch
{
	ARDOUGNE("Ardougne", "Ardougne", IronmanCompanionConfig::travelArdougne),
	CATHERBY("Catherby", "Catherby", IronmanCompanionConfig::travelCatherby),
	FALADOR("Falador", "Falador", IronmanCompanionConfig::travelFalador),
	MORYTANIA("Port Phasmatys", "Morytania", IronmanCompanionConfig::travelMorytania),
	HOSIDIUS("Hosidius", "Kourend", IronmanCompanionConfig::travelHosidius),
	FARMING_GUILD("Farming Guild", "Farming Guild", IronmanCompanionConfig::travelFarmingGuild),
	ORTUS("Ortus Farm", "Civitas illa Fortis", IronmanCompanionConfig::travelOrtus),
	TROLL_STRONGHOLD("Troll Stronghold", "Troll Stronghold", IronmanCompanionConfig::travelTrollStronghold),
	WEISS("Weiss", "Weiss", IronmanCompanionConfig::travelWeiss),
	HARMONY("Harmony Island", "Harmony", IronmanCompanionConfig::travelHarmony);

	public final String label;
	/** The region name used by the farming data (FarmingWorld). */
	public final String regionName;
	private final Function<IronmanCompanionConfig, ? extends Travel> travel;

	HerbPatch(String label, String regionName, Function<IronmanCompanionConfig, ? extends Travel> travel)
	{
		this.label = label;
		this.regionName = regionName;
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
