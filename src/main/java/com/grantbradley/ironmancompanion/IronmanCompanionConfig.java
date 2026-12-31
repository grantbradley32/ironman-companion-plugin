package com.grantbradley.ironmancompanion;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import com.grantbradley.ironmancompanion.farmrun.Compost;
import com.grantbradley.ironmancompanion.farmrun.HerbSeed;
import com.grantbradley.ironmancompanion.farmrun.Travel;

@ConfigGroup(IronmanCompanionConfig.GROUP)
public interface IronmanCompanionConfig extends Config
{
	String GROUP = "ironmancompanionsettings";

	@ConfigItem(
		position = 1,
		keyName = "syncEnabled",
		name = "Sync to phone",
		description = "Upload your bank, farm runs and Miscellania to the IronOS phone app"
	)
	default boolean syncEnabled()
	{
		return false;
	}

	@ConfigItem(
		position = 2,
		keyName = "firebaseEmail",
		name = "App email",
		description = "The email you use to sign in to the IronOS app"
	)
	default String firebaseEmail()
	{
		return "";
	}

	@ConfigItem(
		position = 3,
		keyName = "firebasePassword",
		name = "App password",
		description = "Your IronOS app password (stored only on this computer)",
		secret = true
	)
	default String firebasePassword()
	{
		return "";
	}

	@ConfigItem(
		position = 4,
		keyName = "shareEvents",
		name = "Share with friends",
		description = "Post level-ups, collection log slots, pets, quests and valuable drops to friends in the phone app"
	)
	default boolean shareEvents()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "shareMinLevel",
		name = "Share levels from",
		description = "Only share level-ups at or above this level"
	)
	default int shareMinLevel()
	{
		return 50;
	}

	@ConfigItem(
		position = 6,
		keyName = "shareMinValue",
		name = "Share drops worth at least",
		description = "Share a drop when one item stack is worth at least this many coins"
	)
	default int shareMinValue()
	{
		return 1000000;
	}

	@ConfigSection(
		name = "Farm run: herbs",
		description = "Plan a herb run: which patches you have, how you travel to each, and what to plant",
		position = 20
	)
	String herbRunSection = "herbRun";

	@ConfigItem(position = 21, keyName = "herbSeed", name = "Seed", description = "The herb seed to plant in every patch", section = herbRunSection)
	default HerbSeed herbSeed()
	{
		return HerbSeed.RANARR;
	}

	@ConfigItem(position = 22, keyName = "herbCompost", name = "Compost", description = "What to put on each patch after planting", section = herbRunSection)
	default Compost herbCompost()
	{
		return Compost.ULTRACOMPOST;
	}

	@ConfigItem(position = 23, keyName = "herbBringRake", name = "Bring a rake", description = "Bring a rake for weeds (not needed if your patches stay clear)", section = herbRunSection)
	default boolean herbBringRake()
	{
		return false;
	}

	@ConfigItem(position = 30, keyName = "herbArdougne", name = "Ardougne", description = "Include the Ardougne herb patch", section = herbRunSection)
	default boolean herbArdougne()
	{
		return true;
	}

	@ConfigItem(position = 31, keyName = "travelArdougne", name = "  Travel", description = "How you get to the Ardougne herb patch", section = herbRunSection)
	default Travel.Ardougne travelArdougne()
	{
		return Travel.Ardougne.ARDOUGNE_CLOAK;
	}

	@ConfigItem(position = 32, keyName = "herbCatherby", name = "Catherby", description = "Include the Catherby herb patch", section = herbRunSection)
	default boolean herbCatherby()
	{
		return true;
	}

	@ConfigItem(position = 33, keyName = "travelCatherby", name = "  Travel", description = "How you get to the Catherby herb patch", section = herbRunSection)
	default Travel.Catherby travelCatherby()
	{
		return Travel.Catherby.CAMELOT_TABLET;
	}

	@ConfigItem(position = 34, keyName = "herbFalador", name = "Falador", description = "Include the Falador herb patch", section = herbRunSection)
	default boolean herbFalador()
	{
		return true;
	}

	@ConfigItem(position = 35, keyName = "travelFalador", name = "  Travel", description = "How you get to the Falador herb patch", section = herbRunSection)
	default Travel.Falador travelFalador()
	{
		return Travel.Falador.EXPLORERS_RING;
	}

	@ConfigItem(position = 36, keyName = "herbMorytania", name = "Port Phasmatys", description = "Include the Port Phasmatys herb patch", section = herbRunSection)
	default boolean herbMorytania()
	{
		return true;
	}

	@ConfigItem(position = 37, keyName = "travelMorytania", name = "  Travel", description = "How you get to the Port Phasmatys herb patch", section = herbRunSection)
	default Travel.Morytania travelMorytania()
	{
		return Travel.Morytania.ECTOPHIAL;
	}

	@ConfigItem(position = 38, keyName = "herbHosidius", name = "Hosidius", description = "Include the Hosidius herb patch", section = herbRunSection)
	default boolean herbHosidius()
	{
		return true;
	}

	@ConfigItem(position = 39, keyName = "travelHosidius", name = "  Travel", description = "How you get to the Hosidius herb patch", section = herbRunSection)
	default Travel.Hosidius travelHosidius()
	{
		return Travel.Hosidius.XERICS_TALISMAN;
	}

	@ConfigItem(position = 40, keyName = "herbFarmingGuild", name = "Farming Guild", description = "Include the Farming Guild herb patch (65 Farming)", section = herbRunSection)
	default boolean herbFarmingGuild()
	{
		return false;
	}

	@ConfigItem(position = 41, keyName = "travelFarmingGuild", name = "  Travel", description = "How you get to the Farming Guild herb patch", section = herbRunSection)
	default Travel.FarmingGuild travelFarmingGuild()
	{
		return Travel.FarmingGuild.SKILLS_NECKLACE;
	}

	@ConfigItem(position = 42, keyName = "herbOrtus", name = "Ortus Farm", description = "Include the Ortus Farm herb patch", section = herbRunSection)
	default boolean herbOrtus()
	{
		return false;
	}

	@ConfigItem(position = 43, keyName = "travelOrtus", name = "  Travel", description = "How you get to the Ortus Farm herb patch", section = herbRunSection)
	default Travel.Ortus travelOrtus()
	{
		return Travel.Ortus.QUETZAL_WHISTLE;
	}

	@ConfigItem(position = 44, keyName = "herbTrollStronghold", name = "Troll Stronghold", description = "Include the Troll Stronghold herb patch (My Arm's Big Adventure)", section = herbRunSection)
	default boolean herbTrollStronghold()
	{
		return false;
	}

	@ConfigItem(position = 45, keyName = "travelTrollStronghold", name = "  Travel", description = "How you get to the Troll Stronghold herb patch", section = herbRunSection)
	default Travel.TrollStronghold travelTrollStronghold()
	{
		return Travel.TrollStronghold.STONY_BASALT;
	}

	@ConfigItem(position = 46, keyName = "herbWeiss", name = "Weiss", description = "Include the Weiss herb patch (Making Friends with My Arm)", section = herbRunSection)
	default boolean herbWeiss()
	{
		return false;
	}

	@ConfigItem(position = 47, keyName = "travelWeiss", name = "  Travel", description = "How you get to the Weiss herb patch", section = herbRunSection)
	default Travel.Weiss travelWeiss()
	{
		return Travel.Weiss.ICY_BASALT;
	}

	@ConfigItem(position = 48, keyName = "herbHarmony", name = "Harmony Island", description = "Include the Harmony Island herb patch (Morytania Elite diary)", section = herbRunSection)
	default boolean herbHarmony()
	{
		return false;
	}

	@ConfigItem(position = 49, keyName = "travelHarmony", name = "  Travel", description = "How you get to the Harmony Island herb patch", section = herbRunSection)
	default Travel.Harmony travelHarmony()
	{
		return Travel.Harmony.TABLET;
	}
}
