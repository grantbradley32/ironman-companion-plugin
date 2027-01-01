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

	@ConfigItem(
		position = 7,
		keyName = "shareScreenshots",
		name = "Attach screenshots",
		description = "Add a small screenshot of the game to each shared event (like RuneLite's Screenshot plugin). Your chatbox is visible in it."
	)
	default boolean shareScreenshots()
	{
		return true;
	}

	@ConfigSection(
		name = "What to share",
		description = "Which moments go to your friends in the IronOS app",
		position = 10
	)
	String shareSection = "share";

	@ConfigItem(position = 11, keyName = "shareCollectionLog", name = "Collection log slots", description = "New collection log slots", section = shareSection)
	default boolean shareCollectionLog()
	{
		return true;
	}

	@ConfigItem(position = 12, keyName = "shareQuests", name = "Quests", description = "Quest completions", section = shareSection)
	default boolean shareQuests()
	{
		return true;
	}

	@ConfigItem(position = 13, keyName = "sharePets", name = "Pets", description = "New and duplicate pets", section = shareSection)
	default boolean sharePets()
	{
		return true;
	}

	@ConfigItem(position = 14, keyName = "shareDiaries", name = "Achievement diaries", description = "Finishing an area's easy, medium, hard or elite diary", section = shareSection)
	default boolean shareDiaries()
	{
		return true;
	}

	@ConfigItem(position = 15, keyName = "shareCombatTasks", name = "Combat tasks", description = "Combat achievement tasks", section = shareSection)
	default boolean shareCombatTasks()
	{
		return true;
	}

	@ConfigItem(position = 16, keyName = "shareClues", name = "Clue scrolls", description = "Finishing a clue scroll (Treasure Trail)", section = shareSection)
	default boolean shareClues()
	{
		return true;
	}

	@ConfigItem(position = 17, keyName = "shareSlayer", name = "Slayer tasks", description = "Finishing a Slayer task", section = shareSection)
	default boolean shareSlayer()
	{
		return true;
	}

	@ConfigItem(position = 18, keyName = "shareKillCountEvery", name = "Kill counts every", description = "Share your first kill of a boss and then every this many kills (0 turns it off)", section = shareSection)
	default int shareKillCountEvery()
	{
		return 50;
	}

	@ConfigItem(position = 19, keyName = "sharePersonalBests", name = "Personal bests", description = "New personal best kill times", section = shareSection)
	default boolean sharePersonalBests()
	{
		return true;
	}

	@ConfigItem(position = 20, keyName = "shareDeaths", name = "Deaths", description = "When you die", section = shareSection)
	default boolean shareDeaths()
	{
		return true;
	}

	@ConfigSection(
		name = "Farm run: herbs",
		description = "Plan a herb run: which patches you have, how you travel to each, and what to plant",
		position = 30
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

	@ConfigItem(position = 24, keyName = "herbBringSecateurs", name = "Magic secateurs", description = "Bring magic secateurs for 10% more herbs", section = herbRunSection)
	default boolean herbBringSecateurs()
	{
		return true;
	}

	@ConfigItem(position = 25, keyName = "herbFarmerOutfit", name = "Farmer's outfit", description = "Wear the farmer's outfit (strawhat, jacket or shirt, trousers, boots) for bonus Farming XP", section = herbRunSection)
	default boolean herbFarmerOutfit()
	{
		return false;
	}

	@ConfigItem(position = 23, keyName = "herbBringRake", name = "Bring a rake", description = "Bring a rake for weeds (not needed if your patches stay clear)", section = herbRunSection)
	default boolean herbBringRake()
	{
		return false;
	}


	@ConfigItem(position = 31, keyName = "travelArdougne", name = "Ardougne", description = "How you get to the Ardougne herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Ardougne travelArdougne()
	{
		return Travel.Ardougne.ARDOUGNE_CLOAK;
	}


	@ConfigItem(position = 33, keyName = "travelCatherby", name = "Catherby", description = "How you get to the Catherby herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Catherby travelCatherby()
	{
		return Travel.Catherby.CAMELOT_TABLET;
	}


	@ConfigItem(position = 35, keyName = "travelFalador", name = "Falador", description = "How you get to the Falador herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Falador travelFalador()
	{
		return Travel.Falador.EXPLORERS_RING;
	}


	@ConfigItem(position = 37, keyName = "travelMorytania", name = "Port Phasmatys", description = "How you get to the Port Phasmatys herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Morytania travelMorytania()
	{
		return Travel.Morytania.ECTOPHIAL;
	}


	@ConfigItem(position = 39, keyName = "travelHosidius", name = "Hosidius", description = "How you get to the Hosidius herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Hosidius travelHosidius()
	{
		return Travel.Hosidius.XERICS_TALISMAN;
	}


	@ConfigItem(position = 41, keyName = "travelFarmingGuild", name = "Farming Guild", description = "How you get to the Farming Guild herb patch, or Off to leave it out of your run (needs 65 Farming)", section = herbRunSection)
	default Travel.FarmingGuild travelFarmingGuild()
	{
		return Travel.FarmingGuild.OFF;
	}


	@ConfigItem(position = 43, keyName = "travelOrtus", name = "Ortus Farm", description = "How you get to the Ortus Farm herb patch, or Off to leave it out of your run", section = herbRunSection)
	default Travel.Ortus travelOrtus()
	{
		return Travel.Ortus.OFF;
	}


	@ConfigItem(position = 45, keyName = "travelTrollStronghold", name = "Troll Stronghold", description = "How you get to the Troll Stronghold herb patch, or Off to leave it out of your run (needs My Arm's Big Adventure)", section = herbRunSection)
	default Travel.TrollStronghold travelTrollStronghold()
	{
		return Travel.TrollStronghold.OFF;
	}


	@ConfigItem(position = 47, keyName = "travelWeiss", name = "Weiss", description = "How you get to the Weiss herb patch, or Off to leave it out of your run (needs Making Friends with My Arm)", section = herbRunSection)
	default Travel.Weiss travelWeiss()
	{
		return Travel.Weiss.OFF;
	}


	@ConfigItem(position = 49, keyName = "travelHarmony", name = "Harmony Island", description = "How you get to the Harmony Island herb patch, or Off to leave it out of your run (needs Morytania Elite diary)", section = herbRunSection)
	default Travel.Harmony travelHarmony()
	{
		return Travel.Harmony.OFF;
	}

	@ConfigItem(position = 60, keyName = "herbRouteOrder", name = "Herb route order", description = "Set by dragging patches in the farm run panel", hidden = true, section = herbRunSection)
	default String herbRouteOrder()
	{
		return "";
	}
}
