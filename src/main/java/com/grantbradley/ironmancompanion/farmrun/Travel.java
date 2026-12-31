package com.grantbradley.ironmancompanion.farmrun;

import java.util.Arrays;
import java.util.List;

/**
 * How to get to each herb patch, from the OSRS Wiki's herb patch and Portal
 * Nexus pages. Each patch has its own list so the settings only offer options
 * that go there. Spell runes are optional, because a staff or rune pouch can
 * cover them.
 */
public interface Travel
{
	String label();

	/** "Off" means this patch isn't in your run. */
	boolean isOff();

	/** What to click, e.g. "Right-click Ardougne cloak > Farm Teleport". */
	String how();

	List<ItemReq> items();

	// ---- shared pieces ----
	ItemReq FAIRY_STAFF = ItemReq.optional("Dramen or Lunar staff", 1, "Dramen staff", "Lunar staff");
	ItemReq LAW = ItemReq.runes("Law rune", 1, "Law rune");
	ItemReq SKILLS = ItemReq.of("Skills necklace", 1, "Skills necklace(*");
	/** Getting to your house for a portal or the Portal Nexus: a tab, construction cape or max cape. */
	ItemReq HOUSE = ItemReq.of("House teleport (tab or cape)", 1, "Teleport to house", "Construction cape*", "Max cape");

	static List<ItemReq> list(ItemReq... reqs)
	{
		return Arrays.asList(reqs);
	}

	enum Falador implements Travel
	{
		OFF("Off", "Off", ""),
		EXPLORERS_RING("Explorer's ring", "Explorer's ring (2+)", "Right-click Explorer's ring > Teleport", ItemReq.of("Explorer's ring 2+", 1, "Explorer's ring 2", "Explorer's ring 3", "Explorer's ring 4")),
		NEXUS("House portal", "House portal: Falador", "Teleport to house, then the Falador portal or Portal Nexus", HOUSE),
		TABLET("Teleport tablet", "Falador teleport tablet", "Break the Falador teleport tablet", ItemReq.supply("Falador teleport", 1, "Falador teleport")),
		SPELL("Teleport spell", "Falador Teleport spell", "Cast Falador Teleport", LAW, ItemReq.runes("Air rune", 3, "Air rune"), ItemReq.runes("Water rune", 1, "Water rune")),
		GLORY("Amulet of glory", "Amulet of glory: Draynor", "Rub amulet of glory > Draynor Village", ItemReq.of("Amulet of glory", 1, "Amulet of glory(*", "Amulet of eternal glory")),
		RING_OF_WEALTH("Ring of wealth", "Ring of wealth: Falador Park", "Rub ring of wealth > Falador Park", ItemReq.of("Ring of wealth", 1, "Ring of wealth (*")),
		SKILLS_NECKLACE("Skills necklace", "Skills necklace: Mining Guild", "Rub skills necklace > Mining Guild", SKILLS);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Falador(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Morytania implements Travel
	{
		OFF("Off", "Off", ""),
		ECTOPHIAL("Ectophial", "Ectophial", "Empty the Ectophial", ItemReq.of("Ectophial", 1, "Ectophial")),
		NEXUS("House portal", "House portal: Kharyrll", "Teleport to house, then the Kharyrll portal or Portal Nexus", HOUSE),
		FAIRY_RING("Fairy ring", "Fairy ring ALQ", "Use a fairy ring: ALQ", FAIRY_STAFF),
		FENKENSTRAIN("Fenkenstrain tablet", "Fenkenstrain's Castle tablet", "Break the Fenkenstrain's Castle tablet", ItemReq.supply("Fenkenstrain's castle teleport", 1, "Fenkenstrain's castle teleport")),
		KHARYRLL("Kharyrll tablet", "Kharyrll tablet", "Break the Kharyrll tablet", ItemReq.supply("Kharyrll teleport", 1, "Kharyrll teleport"));

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Morytania(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Catherby implements Travel
	{
		OFF("Off", "Off", ""),
		CATHERBY_SPELL("Lunar spell", "Catherby Teleport (Lunar)", "Cast Catherby Teleport", LAW, ItemReq.runes("Astral rune", 3, "Astral rune"), ItemReq.runes("Water rune", 10, "Water rune")),
		NEXUS("House portal", "House portal: Catherby", "Teleport to house, then the Catherby portal or Portal Nexus", HOUSE),
		CAMELOT_TABLET("Camelot tablet", "Camelot teleport tablet", "Break the Camelot tablet, run east", ItemReq.supply("Camelot teleport", 1, "Camelot teleport")),
		CAMELOT_SPELL("Camelot spell", "Camelot Teleport spell", "Cast Camelot Teleport, run east", LAW, ItemReq.runes("Air rune", 5, "Air rune"));

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Catherby(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Ardougne implements Travel
	{
		OFF("Off", "Off", ""),
		ARDOUGNE_CLOAK("Ardougne cloak", "Ardougne cloak (2+)", "Right-click Ardougne cloak > Farm Teleport", ItemReq.of("Ardougne cloak 2+", 1, "Ardougne cloak 2", "Ardougne cloak 3", "Ardougne cloak 4", "Ardougne max cape")),
		MAX_CAPE("Max cape", "Max or fishing cape: Fishing Guild", "Cape teleport > Fishing Guild", ItemReq.of("Max cape or fishing cape", 1, "Max cape", "Fishing cape*", "Ardougne max cape")),
		NEXUS("House portal", "House portal: Fishing Guild", "Teleport to house, then the Fishing Guild portal or Portal Nexus", HOUSE),
		SKILLS_NECKLACE("Skills necklace", "Skills necklace: Fishing Guild", "Rub skills necklace > Fishing Guild", SKILLS),
		TABLET("Teleport tablet", "Ardougne teleport tablet", "Break the Ardougne tablet", ItemReq.supply("Ardougne teleport", 1, "Ardougne teleport")),
		SPELL("Teleport spell", "Ardougne Teleport spell", "Cast Ardougne Teleport", LAW.times(2), ItemReq.runes("Water rune", 2, "Water rune")),
		QUEST_CAPE("Quest cape", "Quest point cape", "Quest point cape teleport", ItemReq.of("Quest point cape", 1, "Quest point cape*")),
		FAIRY_RING("Fairy ring", "Fairy ring BLR", "Use a fairy ring: BLR", FAIRY_STAFF);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Ardougne(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Hosidius implements Travel
	{
		OFF("Off", "Off", ""),
		XERICS_TALISMAN("Xeric's talisman", "Xeric's talisman: Xeric's Glade", "Rub Xeric's talisman > Xeric's Glade", ItemReq.of("Xeric's talisman", 1, "Xeric's talisman")),
		MAX_CAPE("Max cape", "Max or construction cape: Hosidius", "Cape teleport > Hosidius house portal", ItemReq.of("Max cape or construction cape", 1, "Max cape", "Construction cape*")),
		HOUSE_TAB("House tab", "House tab (house in Hosidius)", "Break a house tab (house in Hosidius)", ItemReq.supply("Teleport to house", 1, "Teleport to house")),
		MEMOIRS("Kharedst's memoirs", "Kharedst's memoirs: Lancalliums", "Kharedst's memoirs > Lunch by the Lancalliums", ItemReq.of("Kharedst's memoirs", 1, "Kharedst's memoirs", "Book of the dead")),
		FAIRY_RING("Fairy ring", "Fairy ring AKR", "Use a fairy ring: AKR, run west", FAIRY_STAFF);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Hosidius(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum FarmingGuild implements Travel
	{
		OFF("Off", "Off", ""),
		FARMING_CAPE("Max cape", "Max or farming cape", "Cape teleport > Farming Guild", ItemReq.of("Max cape or farming cape", 1, "Max cape", "Farming cape*")),
		SKILLS_NECKLACE("Skills necklace", "Skills necklace: Farming Guild", "Rub skills necklace > Farming Guild", SKILLS),
		SPIRIT_TREE("Spirit tree", "Spirit tree", "Spirit tree > Farming Guild"),
		FAIRY_RING("Fairy ring", "Fairy ring CIR", "Use a fairy ring: CIR, run south-west", FAIRY_STAFF);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		FarmingGuild(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Ortus implements Travel
	{
		OFF("Off", "Off", ""),
		QUETZAL_WHISTLE("Quetzal whistle", "Quetzal whistle: Hunter Guild", "Blow quetzal whistle > Hunter Guild, run north", ItemReq.of("Quetzal whistle", 1, "Basic quetzal whistle", "Enhanced quetzal whistle", "Perfected quetzal whistle")),
		HUNTER_CAPE("Max cape", "Max or hunter cape: Hunter Guild", "Cape teleport > Hunter Guild, run north", ItemReq.of("Max cape or hunter cape", 1, "Max cape", "Hunter cape*")),
		NEXUS("House portal", "House portal: Civitas + quetzal", "House portal or Nexus > Civitas, quetzal to Hunter Guild", HOUSE),
		CIVITAS_TABLET("Civitas tablet", "Civitas tablet + quetzal", "Break Civitas tablet, quetzal to Hunter Guild", ItemReq.supply("Civitas illa fortis teleport", 1, "Civitas illa fortis teleport")),
		FAIRY_RING("Fairy ring", "Fairy ring AJP", "Use a fairy ring: AJP, run north-west", FAIRY_STAFF);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Ortus(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum TrollStronghold implements Travel
	{
		OFF("Off", "Off", ""),
		STONY_BASALT("Stony basalt", "Stony basalt", "Break stony basalt", ItemReq.of("Stony basalt", 1, "Stony basalt")),
		NEXUS("House portal", "House portal: Troll Stronghold", "Teleport to house, then the Troll Stronghold portal or Portal Nexus", HOUSE),
		TROLLHEIM_TABLET("Trollheim tablet", "Trollheim teleport tablet", "Break Trollheim tablet, head to the stronghold roof", ItemReq.supply("Trollheim teleport", 1, "Trollheim teleport")),
		TROLLHEIM_SPELL("Trollheim spell", "Trollheim Teleport spell", "Cast Trollheim Teleport, head to the stronghold roof", LAW.times(2), ItemReq.runes("Fire rune", 2, "Fire rune"));

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		TrollStronghold(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Weiss implements Travel
	{
		OFF("Off", "Off", ""),
		ICY_BASALT("Icy basalt", "Icy basalt", "Break icy basalt", ItemReq.of("Icy basalt", 1, "Icy basalt")),
		NEXUS("House portal", "House portal: Weiss", "Teleport to house, then the Weiss portal or Portal Nexus", HOUSE),
		FAIRY_RING("Fairy ring", "Fairy ring DKS + Larry's boat", "Fairy ring DKS, then Larry's boat to Weiss", FAIRY_STAFF);

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Weiss(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}

	enum Harmony implements Travel
	{
		OFF("Off", "Off", ""),
		TABLET("Teleport tablet", "Harmony Island teleport", "Break the Harmony Island tablet", ItemReq.supply("Harmony island teleport", 1, "Harmony island teleport")),
		NEXUS("House portal", "House portal: Harmony Island", "Teleport to house, then the Harmony Island portal or Portal Nexus", HOUSE),
		MOS_LEHARMLESS("Mos le'harmless scroll", "Mos le'harmless scroll", "Read the Mos le'harmless scroll, talk to Brother Tranquility", ItemReq.supply("Mos le'harmless teleport", 1, "Mos le'harmless teleport"));

		private final String shortName;
		private final String label;
		private final String how;
		private final List<ItemReq> items;

		Harmony(String shortName, String label, String how, ItemReq... items)
		{
			this.shortName = shortName;
			this.label = label;
			this.how = how;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public String how()
		{
			return how;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		public boolean isOff()
		{
			return this == OFF;
		}

		// What the settings dropdown shows: short, so the patch name isn't cut off
		@Override
		public String toString()
		{
			return shortName;
		}
	}
}
