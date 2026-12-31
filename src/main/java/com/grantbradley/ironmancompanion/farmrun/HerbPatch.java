package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The herb patches in route order. Each one names the farming region it
 * belongs to (as RuneLite's farming data calls it), and reads from the
 * settings whether it's in your run and how you get there.
 */
public enum HerbPatch
{
	ARDOUGNE("Ardougne", "Ardougne", IronmanCompanionConfig::herbArdougne, IronmanCompanionConfig::travelArdougne),
	CATHERBY("Catherby", "Catherby", IronmanCompanionConfig::herbCatherby, IronmanCompanionConfig::travelCatherby),
	FALADOR("Falador", "Falador", IronmanCompanionConfig::herbFalador, IronmanCompanionConfig::travelFalador),
	MORYTANIA("Port Phasmatys", "Morytania", IronmanCompanionConfig::herbMorytania, IronmanCompanionConfig::travelMorytania),
	HOSIDIUS("Hosidius", "Kourend", IronmanCompanionConfig::herbHosidius, IronmanCompanionConfig::travelHosidius),
	FARMING_GUILD("Farming Guild", "Farming Guild", IronmanCompanionConfig::herbFarmingGuild, IronmanCompanionConfig::travelFarmingGuild),
	ORTUS("Ortus Farm", "Civitas illa Fortis", IronmanCompanionConfig::herbOrtus, IronmanCompanionConfig::travelOrtus),
	TROLL_STRONGHOLD("Troll Stronghold", "Troll Stronghold", IronmanCompanionConfig::herbTrollStronghold, IronmanCompanionConfig::travelTrollStronghold),
	WEISS("Weiss", "Weiss", IronmanCompanionConfig::herbWeiss, IronmanCompanionConfig::travelWeiss),
	HARMONY("Harmony Island", "Harmony", IronmanCompanionConfig::herbHarmony, IronmanCompanionConfig::travelHarmony);

	public final String label;
	/** The region name used by the farming data (FarmingWorld). */
	public final String regionName;
	private final Predicate<IronmanCompanionConfig> enabled;
	private final Function<IronmanCompanionConfig, ? extends Travel> travel;

	HerbPatch(String label, String regionName, Predicate<IronmanCompanionConfig> enabled, Function<IronmanCompanionConfig, ? extends Travel> travel)
	{
		this.label = label;
		this.regionName = regionName;
		this.enabled = enabled;
		this.travel = travel;
	}

	public boolean enabled(IronmanCompanionConfig config)
	{
		return enabled.test(config);
	}

	public Travel travel(IronmanCompanionConfig config)
	{
		return travel.apply(config);
	}
}
