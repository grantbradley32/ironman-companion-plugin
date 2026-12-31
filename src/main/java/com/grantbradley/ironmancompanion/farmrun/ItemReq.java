package com.grantbradley.ironmancompanion.farmrun;

import java.util.Arrays;
import java.util.List;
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

	/** True when two requirements describe the same item, so they can be merged. */
	boolean sameItem(ItemReq other)
	{
		return names.equals(other.names);
	}
}
