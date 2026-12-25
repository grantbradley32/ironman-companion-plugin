package com.grantbradley.ironmancompanion;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(IronmanCompanionConfig.GROUP)
public interface IronmanCompanionConfig extends Config
{
	String GROUP = "ironmancompanionsettings";

	@ConfigItem(
		position = 1,
		keyName = "syncEnabled",
		name = "Sync to phone",
		description = "Upload your bank, farm runs and Miscellania to the Ironman Companion phone app"
	)
	default boolean syncEnabled()
	{
		return false;
	}

	@ConfigItem(
		position = 2,
		keyName = "firebaseEmail",
		name = "App email",
		description = "The email you use to sign in to the Ironman Companion app"
	)
	default String firebaseEmail()
	{
		return "";
	}

	@ConfigItem(
		position = 3,
		keyName = "firebasePassword",
		name = "App password",
		description = "Your Ironman Companion app password (stored only on this computer)",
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
}
