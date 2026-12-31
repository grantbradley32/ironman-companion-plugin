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
	private final List<String> names;

	private ItemReq(String label, int quantity, boolean optional, String... names)
	{
		this.label = label;
		this.quantity = quantity;
		this.optional = optional;
		this.names = Arrays.asList(names);
	}

	static ItemReq of(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, false, names);
	}

	static ItemReq optional(String label, int quantity, String... names)
	{
		return new ItemReq(label, quantity, true, names);
	}

	/** Same item, different amount. */
	ItemReq times(int qty)
	{
		return new ItemReq(label, qty, optional, names.toArray(new String[0]));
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
