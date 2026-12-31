package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.runelite.api.Item;

/**
 * A herb run: the patches in your route, what to bring, and how far along you
 * are. Everything here runs on the game's client thread; the side panel gets
 * read-only copies.
 */
public class FarmRun
{
	/** One stop on the route. */
	public static final class Step
	{
		public final HerbPatch patch;
		public final Travel travel;
		public boolean done;
		/** Compost (or Fertile Soil) has been used on this patch during the run. */
		public boolean composted;

		Step(HerbPatch patch, Travel travel)
		{
			this.patch = patch;
			this.travel = travel;
		}
	}

	/** One line of the bring list, with what you're carrying and what's in the bank. */
	public static final class Need
	{
		public final ItemReq req;
		public int carried;
		public int inBank;
		/** An item you own that matches, for the panel's picture (0 if none). */
		public int iconId;

		Need(ItemReq req)
		{
			this.req = req;
		}

		public boolean satisfied()
		{
			return carried >= req.quantity;
		}

		public boolean available()
		{
			return carried + inBank >= req.quantity;
		}
	}

	private final IronmanCompanionConfig config;
	private boolean active;
	private List<Step> steps = Collections.emptyList();
	private List<Need> needs = Collections.emptyList();

	public FarmRun(IronmanCompanionConfig config)
	{
		this.config = config;
	}

	public boolean isActive()
	{
		return active;
	}

	public List<Step> steps()
	{
		return steps;
	}

	public List<Need> needs()
	{
		return needs;
	}

	/** The first stop not yet planted, or null when the run is finished. */
	public Step current()
	{
		for (Step s : steps)
		{
			if (!s.done)
			{
				return s;
			}
		}
		return null;
	}

	public int doneCount()
	{
		int n = 0;
		for (Step s : steps)
		{
			if (s.done)
			{
				n++;
			}
		}
		return n;
	}

	/** Build the route and bring list from the current settings. */
	public void plan()
	{
		List<Step> route = new ArrayList<>();
		for (HerbPatch patch : routeOrder(config.herbRouteOrder()))
		{
			if (patch.enabled(config))
			{
				route.add(new Step(patch, patch.travel(config)));
			}
		}
		steps = route;

		List<ItemReq> reqs = new ArrayList<>();
		int patches = route.size();
		reqs.add(ItemReq.supply(config.herbSeed().itemName, patches, config.herbSeed().itemName));
		ItemReq compost = config.herbCompost().req(patches);
		if (compost != null)
		{
			reqs.add(compost);
		}
		reqs.add(ItemReq.of("Seed dibber", 1, "Seed dibber"));
		reqs.add(ItemReq.of("Spade", 1, "Spade"));
		if (config.herbBringRake())
		{
			reqs.add(ItemReq.of("Rake", 1, "Rake"));
		}
		if (config.herbBringSecateurs())
		{
			reqs.add(ItemReq.of("Magic secateurs", 1, "Magic secateurs"));
		}
		if (config.herbFarmerOutfit())
		{
			reqs.add(ItemReq.of("Farmer's strawhat", 1, "Farmer's strawhat"));
			reqs.add(ItemReq.of("Farmer's jacket or shirt", 1, "Farmer's jacket", "Farmer's shirt"));
			reqs.add(ItemReq.of("Farmer's boro trousers", 1, "Farmer's boro trousers"));
			reqs.add(ItemReq.of("Farmer's boots", 1, "Farmer's boots"));
		}
		for (Step s : route)
		{
			reqs.addAll(s.travel.items());
		}
		needs = merge(reqs);
	}

	/**
	 * The patches in the order you dragged them into ("ARDOUGNE,FALADOR,..."),
	 * with any not mentioned added in the default order after them.
	 */
	public static List<HerbPatch> routeOrder(String saved)
	{
		List<HerbPatch> order = new ArrayList<>();
		if (saved != null)
		{
			for (String name : saved.split(","))
			{
				try
				{
					HerbPatch p = HerbPatch.valueOf(name.trim());
					if (!order.contains(p))
					{
						order.add(p);
					}
				}
				catch (IllegalArgumentException ignored)
				{
					// an old or empty entry
				}
			}
		}
		for (HerbPatch p : HerbPatch.values())
		{
			if (!order.contains(p))
			{
				order.add(p);
			}
		}
		return order;
	}

	public void start()
	{
		plan();
		active = !steps.isEmpty();
	}

	public void stop()
	{
		active = false;
	}

	/** Mark the current stop as done without planting, e.g. a patch you can't reach today. */
	public void skip()
	{
		Step s = current();
		if (s != null)
		{
			s.done = true;
		}
		if (current() == null)
		{
			active = false;
		}
	}

	/** True when the run expects compost on every patch. */
	public boolean needsCompost()
	{
		return config.herbCompost() != Compost.NONE;
	}

	/** Note that compost went on the herb patch in the area you're standing in. */
	public void markComposted(Map<String, String> herbStatesHere)
	{
		for (Step s : steps)
		{
			if (!s.done && herbStatesHere.containsKey(s.patch.regionName))
			{
				s.composted = true;
			}
		}
	}

	/**
	 * Called each game tick with the herb patches around you. A stop counts as
	 * done once its patch has something growing in it and, if the run uses
	 * compost, the patch has been composted.
	 *
	 * @return true when this tick finished a stop
	 */
	public boolean update(Map<String, String> herbStatesHere)
	{
		if (!active)
		{
			return false;
		}
		boolean changed = false;
		for (Step s : steps)
		{
			if (!s.done && "GROWING".equals(herbStatesHere.get(s.patch.regionName)) && (s.composted || !needsCompost()))
			{
				s.done = true;
				changed = true;
			}
		}
		if (current() == null)
		{
			active = false;
		}
		return changed;
	}

	/** Count what you're carrying (inventory and worn) and what's in the bank. */
	public void count(Item[] carried, Item[] bank, IntFunction<String> nameOf)
	{
		for (Need n : needs)
		{
			n.carried = 0;
			n.inBank = 0;
			n.iconId = 0;
		}
		tally(carried, nameOf, true);
		tally(bank, nameOf, false);
	}

	private void tally(Item[] items, IntFunction<String> nameOf, boolean carried)
	{
		if (items == null)
		{
			return;
		}
		Map<Integer, String> names = new LinkedHashMap<>();
		for (Item item : items)
		{
			if (item.getId() <= 0 || item.getQuantity() <= 0)
			{
				continue;
			}
			String name = names.computeIfAbsent(item.getId(), nameOf::apply);
			for (Need n : needs)
			{
				if (n.req.matches(name))
				{
					if (n.iconId == 0)
					{
						n.iconId = item.getId();
					}
					if (carried)
					{
						n.carried += item.getQuantity();
					}
					else
					{
						n.inBank += item.getQuantity();
					}
				}
			}
		}
	}

	/** True when this item is something on the bring list that you still need more of. */
	public boolean stillNeeded(String itemName)
	{
		for (Need n : needs)
		{
			if (!n.satisfied() && n.req.matches(itemName))
			{
				return true;
			}
		}
		return false;
	}

	/** True when this item is on the bring list at all. */
	public boolean onList(String itemName)
	{
		for (Need n : needs)
		{
			if (n.req.matches(itemName))
			{
				return true;
			}
		}
		return false;
	}

	// Teleports shared by several patches (a skills necklace, law runes) are listed once
	private static List<Need> merge(List<ItemReq> reqs)
	{
		List<ItemReq> merged = new ArrayList<>();
		for (ItemReq r : reqs)
		{
			int found = -1;
			for (int i = 0; i < merged.size(); i++)
			{
				if (merged.get(i).sameItem(r))
				{
					found = i;
				}
			}
			if (found < 0)
			{
				merged.add(r);
			}
			else
			{
				ItemReq old = merged.get(found);
				// Charged jewellery and staffs only need one; runes and tablets add up
				merged.set(found, old.consumable ? old.times(old.quantity + r.quantity) : old);
			}
		}
		List<Need> needs = new ArrayList<>();
		for (ItemReq r : merged)
		{
			needs.add(new Need(r));
		}
		return needs;
	}
}
