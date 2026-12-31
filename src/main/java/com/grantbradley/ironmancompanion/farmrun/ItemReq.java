package com.grantbradley.ironmancompanion.farmrun;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * One thing to bring on a farm run: any item whose name matches one of the
 * given names (an entry ending in "*" matches by prefix, so "Explorer's ring *"
 * covers every tier), and how many you need.
 */
public final class ItemReq
{
	public final String label;
	public final int quantity;
	public final boolean optional;
	/** Used up as you go (seeds, tablets, runes), so amounts add up across patches. */
	final boolean consumable;
	private final List<String> names;

	// A picture for each item even when you don't own one yet (item IDs from the OSRS Wiki)
	private static final Map<String, Integer> ICONS = new HashMap<>();

	static
	{
		ICONS.put("seed dibber", 5343);
		ICONS.put("farmer's strawhat", 13646);
		ICONS.put("farmer's jacket", 13642);
		ICONS.put("farmer's shirt", 13643);
		ICONS.put("farmer's boro trousers", 13640);
		ICONS.put("farmer's boots", 13644);
		ICONS.put("spade", 952);
		ICONS.put("rake", 5341);
		ICONS.put("magic secateurs", 7409);
		ICONS.put("bottomless compost bucket", 22994);
		ICONS.put("ultracompost", 21483);
		ICONS.put("supercompost", 6034);
		ICONS.put("compost", 6032);
		ICONS.put("law rune", 563);
		ICONS.put("water rune", 555);
		ICONS.put("air rune", 556);
		ICONS.put("fire rune", 554);
		ICONS.put("astral rune", 9075);
		ICONS.put("dramen staff", 772);
		ICONS.put("lunar staff", 9084);
		ICONS.put("explorer's ring 2", 13126);
		ICONS.put("ardougne cloak 2", 13122);
		ICONS.put("skills necklace(*", 11105);
		ICONS.put("amulet of glory(*", 1712);
		ICONS.put("ring of wealth (*", 11980);
		ICONS.put("ectophial", 4251);
		ICONS.put("xeric's talisman", 13393);
		ICONS.put("kharedst's memoirs", 21760);
		ICONS.put("stony basalt", 22601);
		ICONS.put("icy basalt", 22599);
		ICONS.put("basic quetzal whistle", 29271);
		ICONS.put("max cape", 13280);
		ICONS.put("fishing cape*", 9798);
		ICONS.put("farming cape*", 9810);
		ICONS.put("hunter cape*", 9948);
		ICONS.put("construction cape*", 9789);
		ICONS.put("quest point cape*", 9813);
		ICONS.put("teleport to house", 8013);
		ICONS.put("falador teleport", 8009);
		ICONS.put("camelot teleport", 8010);
		ICONS.put("ardougne teleport", 8011);
		ICONS.put("trollheim teleport", 11747);
		ICONS.put("kharyrll teleport", 12779);
		ICONS.put("fenkenstrain's castle teleport", 19621);
		ICONS.put("harmony island teleport", 19625);
		ICONS.put("civitas illa fortis teleport", 28824);
		ICONS.put("mos le'harmless teleport", 12411);
		ICONS.put("guam seed", 5291);
		ICONS.put("marrentill seed", 5292);
		ICONS.put("tarromin seed", 5293);
		ICONS.put("harralander seed", 5294);
		ICONS.put("ranarr seed", 5295);
		ICONS.put("toadflax seed", 5296);
		ICONS.put("irit seed", 5297);
		ICONS.put("avantoe seed", 5298);
		ICONS.put("kwuarm seed", 5299);
		ICONS.put("huasca seed", 30088);
		ICONS.put("snapdragon seed", 5300);
		ICONS.put("cadantine seed", 5301);
		ICONS.put("lantadyme seed", 5302);
		ICONS.put("dwarf weed seed", 5303);
		ICONS.put("torstol seed", 5304);
	}

	private ItemReq(String label, int quantity, boolean optional, boolean consumable, String... names)
	{
		this.label = label;
		this.quantity = quantity;
		this.optional = optional;
		this.consumable = consumable;
		this.names = Arrays.asList(names);
	}

	/** Something you keep: a tool, cape, ring or necklace. */
	static ItemReq of(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, false, false, names);
	}

	/** Something used up: seeds, compost, teleport tablets. */
	static ItemReq supply(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, false, true, names);
	}

	/** Nice to have, not required. */
	static ItemReq optional(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, true, false, names);
	}

	/** Runes for a spell: used up, and optional because a staff or rune pouch may cover them. */
	static ItemReq runes(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, true, true, names);
	}

	/** Same item, different amount. */
	ItemReq times(int qty)
	{
		return new ItemReq(label, qty, optional, consumable, names.toArray(new String[0]));
	}

	boolean matches(String itemName)
	{
		if (itemName == null)
		{
			return false;
		}
		String n = itemName.toLowerCase(Locale.ROOT);
		for (String want : names)
		{
			String w = want.toLowerCase(Locale.ROOT);
			if (w.endsWith("*") ? n.startsWith(w.substring(0, w.length() - 1)) : n.equals(w))
			{
				return true;
			}
		}
		return false;
	}

	/** An item ID to show this requirement's picture, or 0 if there isn't one. */
	public int defaultIcon()
	{
		for (String n : names)
		{
			Integer id = ICONS.get(n.toLowerCase(Locale.ROOT));
			if (id != null)
			{
				return id;
			}
		}
		return 0;
	}

	/** True when two requirements describe the same item, so they can be merged. */
	boolean sameItem(ItemReq other)
	{
		return names.equals(other.names);
	}
}
