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

	List<ItemReq> items();

	// ---- shared pieces ----
	ItemReq FAIRY_STAFF = ItemReq.optional("Dramen or Lunar staff", 1, "Dramen staff", "Lunar staff");
	ItemReq LAW = ItemReq.runes("Law rune", 1, "Law rune");
	ItemReq SKILLS = ItemReq.of("Skills necklace", 1, "Skills necklace(*");
	/** Getting to your house for the Portal Nexus: a tab, construction cape or max cape. */
	ItemReq HOUSE = ItemReq.of("House teleport (tab or cape)", 1, "Teleport to house", "Construction cape*", "Max cape");

	static List<ItemReq> list(ItemReq... reqs)
	{
		return Arrays.asList(reqs);
	}

	enum Falador implements Travel
	{
		EXPLORERS_RING("Explorer's ring (2+)", ItemReq.of("Explorer's ring 2+", 1, "Explorer's ring 2", "Explorer's ring 3", "Explorer's ring 4")),
		NEXUS("Portal Nexus: Falador", HOUSE),
		TABLET("Falador teleport tablet", ItemReq.supply("Falador teleport", 1, "Falador teleport")),
		SPELL("Falador Teleport spell", LAW, ItemReq.runes("Air rune", 3, "Air rune"), ItemReq.runes("Water rune", 1, "Water rune")),
		GLORY("Amulet of glory: Draynor", ItemReq.of("Amulet of glory", 1, "Amulet of glory(*", "Amulet of eternal glory")),
		RING_OF_WEALTH("Ring of wealth: Falador Park", ItemReq.of("Ring of wealth", 1, "Ring of wealth (*")),
		SKILLS_NECKLACE("Skills necklace: Mining Guild", SKILLS);

		private final String label;
		private final List<ItemReq> items;

		Falador(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Morytania implements Travel
	{
		ECTOPHIAL("Ectophial", ItemReq.of("Ectophial", 1, "Ectophial")),
		NEXUS("Portal Nexus: Kharyrll", HOUSE),
		FAIRY_RING("Fairy ring ALQ", FAIRY_STAFF),
		FENKENSTRAIN("Fenkenstrain's Castle tablet", ItemReq.supply("Fenkenstrain's castle teleport", 1, "Fenkenstrain's castle teleport")),
		KHARYRLL("Kharyrll tablet", ItemReq.supply("Kharyrll teleport", 1, "Kharyrll teleport"));

		private final String label;
		private final List<ItemReq> items;

		Morytania(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Catherby implements Travel
	{
		CATHERBY_SPELL("Catherby Teleport (Lunar)", LAW, ItemReq.runes("Astral rune", 3, "Astral rune"), ItemReq.runes("Water rune", 10, "Water rune")),
		NEXUS("Portal Nexus: Catherby", HOUSE),
		CAMELOT_TABLET("Camelot teleport tablet", ItemReq.supply("Camelot teleport", 1, "Camelot teleport")),
		CAMELOT_SPELL("Camelot Teleport spell", LAW, ItemReq.runes("Air rune", 5, "Air rune"));

		private final String label;
		private final List<ItemReq> items;

		Catherby(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Ardougne implements Travel
	{
		ARDOUGNE_CLOAK("Ardougne cloak (2+)", ItemReq.of("Ardougne cloak 2+", 1, "Ardougne cloak 2", "Ardougne cloak 3", "Ardougne cloak 4", "Ardougne max cape")),
		MAX_CAPE("Max or fishing cape: Fishing Guild", ItemReq.of("Max cape or fishing cape", 1, "Max cape", "Fishing cape*", "Ardougne max cape")),
		NEXUS("Portal Nexus: Fishing Guild", HOUSE),
		SKILLS_NECKLACE("Skills necklace: Fishing Guild", SKILLS),
		TABLET("Ardougne teleport tablet", ItemReq.supply("Ardougne teleport", 1, "Ardougne teleport")),
		SPELL("Ardougne Teleport spell", LAW.times(2), ItemReq.runes("Water rune", 2, "Water rune")),
		QUEST_CAPE("Quest point cape", ItemReq.of("Quest point cape", 1, "Quest point cape*")),
		FAIRY_RING("Fairy ring BLR", FAIRY_STAFF);

		private final String label;
		private final List<ItemReq> items;

		Ardougne(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Hosidius implements Travel
	{
		XERICS_TALISMAN("Xeric's talisman: Xeric's Glade", ItemReq.of("Xeric's talisman", 1, "Xeric's talisman")),
		MAX_CAPE("Max or construction cape: Hosidius", ItemReq.of("Max cape or construction cape", 1, "Max cape", "Construction cape*")),
		HOUSE_TAB("House tab (house in Hosidius)", ItemReq.supply("Teleport to house", 1, "Teleport to house")),
		MEMOIRS("Kharedst's memoirs: Lancalliums", ItemReq.of("Kharedst's memoirs", 1, "Kharedst's memoirs", "Book of the dead")),
		FAIRY_RING("Fairy ring AKR", FAIRY_STAFF);

		private final String label;
		private final List<ItemReq> items;

		Hosidius(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum FarmingGuild implements Travel
	{
		FARMING_CAPE("Max or farming cape", ItemReq.of("Max cape or farming cape", 1, "Max cape", "Farming cape*")),
		SKILLS_NECKLACE("Skills necklace: Farming Guild", SKILLS),
		SPIRIT_TREE("Spirit tree"),
		FAIRY_RING("Fairy ring CIR", FAIRY_STAFF);

		private final String label;
		private final List<ItemReq> items;

		FarmingGuild(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Ortus implements Travel
	{
		QUETZAL_WHISTLE("Quetzal whistle: Hunter Guild", ItemReq.of("Quetzal whistle", 1, "Basic quetzal whistle", "Enhanced quetzal whistle", "Perfected quetzal whistle")),
		HUNTER_CAPE("Max or hunter cape: Hunter Guild", ItemReq.of("Max cape or hunter cape", 1, "Max cape", "Hunter cape*")),
		NEXUS("Portal Nexus: Civitas + quetzal", HOUSE),
		CIVITAS_TABLET("Civitas tablet + quetzal", ItemReq.supply("Civitas illa fortis teleport", 1, "Civitas illa fortis teleport")),
		FAIRY_RING("Fairy ring AJP", FAIRY_STAFF);

		private final String label;
		private final List<ItemReq> items;

		Ortus(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum TrollStronghold implements Travel
	{
		STONY_BASALT("Stony basalt", ItemReq.of("Stony basalt", 1, "Stony basalt")),
		NEXUS("Portal Nexus: Troll Stronghold", HOUSE),
		TROLLHEIM_TABLET("Trollheim teleport tablet", ItemReq.supply("Trollheim teleport", 1, "Trollheim teleport")),
		TROLLHEIM_SPELL("Trollheim Teleport spell", LAW.times(2), ItemReq.runes("Fire rune", 2, "Fire rune"));

		private final String label;
		private final List<ItemReq> items;

		TrollStronghold(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Weiss implements Travel
	{
		ICY_BASALT("Icy basalt", ItemReq.of("Icy basalt", 1, "Icy basalt")),
		NEXUS("Portal Nexus: Weiss", HOUSE),
		FAIRY_RING("Fairy ring DKS + Larry's boat", FAIRY_STAFF);

		private final String label;
		private final List<ItemReq> items;

		Weiss(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Harmony implements Travel
	{
		TABLET("Harmony Island teleport", ItemReq.supply("Harmony island teleport", 1, "Harmony island teleport")),
		NEXUS("Portal Nexus: Harmony Island", HOUSE),
		MOS_LEHARMLESS("Mos le'harmless scroll", ItemReq.supply("Mos le'harmless teleport", 1, "Mos le'harmless teleport"));

		private final String label;
		private final List<ItemReq> items;

		Harmony(String label, ItemReq... items)
		{
			this.label = label;
			this.items = list(items);
		}

		public String label()
		{
			return label;
		}

		public List<ItemReq> items()
		{
			return items;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}
}
