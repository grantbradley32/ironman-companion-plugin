package com.grantbradley.ironmancompanion.farmrun;

import com.grantbradley.ironmancompanion.IronmanCompanionConfig;
import com.grantbradley.ironmancompanion.farming.FarmingReader;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.WidgetNode;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

/**
 * Works out what to do right now, the way Quest Helper does: which item to
 * click, which patch to go to, and a one-line instruction. It also keeps track
 * of the herb patch objects in the loaded area so the plugin can outline the
 * right one and point a hint arrow at it. Runs on the client thread.
 */
public class FarmRunGuide
{
	/** What the current stop needs from you. */
	public enum Phase
	{
		NONE, TRAVEL, WALK, NEXUS_HOUSE, HOUSE_PORTAL, NEXUS_PORTAL, NEXUS_MENU, RAKE, CLEAR, CURE, HARVEST, PLANT, COMPOST
	}

	// Herb patch objects (base ids). Others are recognised by their farming
	// game variable, the same way RuneLite's farming code tells patches apart.
	private static final Set<Integer> HERB_PATCH_IDS = new HashSet<>(Arrays.asList(8150, 8151, 8152, 8153, 9372, 18816, 27115));

	// Where each patch's Portal Nexus teleport goes, as the nexus menu names it
	private static final Map<HerbPatch, String> NEXUS_DESTINATION = new EnumMap<>(HerbPatch.class);

	static
	{
		NEXUS_DESTINATION.put(HerbPatch.ARDOUGNE, "Fishing Guild");
		NEXUS_DESTINATION.put(HerbPatch.CATHERBY, "Catherby");
		NEXUS_DESTINATION.put(HerbPatch.FALADOR, "Falador");
		NEXUS_DESTINATION.put(HerbPatch.MORYTANIA, "Kharyrll");
		NEXUS_DESTINATION.put(HerbPatch.ORTUS, "Civitas illa Fortis");
		NEXUS_DESTINATION.put(HerbPatch.TROLL_STRONGHOLD, "Troll Stronghold");
		NEXUS_DESTINATION.put(HerbPatch.WEISS, "Weiss");
		NEXUS_DESTINATION.put(HerbPatch.HARMONY, "Harmony Island");
	}

	private final Client client;
	private final IronmanCompanionConfig config;
	private final FarmingReader farming;
	private final Set<Integer> herbVarbits;
	private final Set<GameObject> patchesInScene = new HashSet<>();
	private final Set<GameObject> nexusInScene = new HashSet<>();
	// Single-destination portals in your house, e.g. "Weiss Portal"
	private final Set<GameObject> housePortals = new HashSet<>();
	private Widget nexusEntry;
	private GameObject housePortal;
	private WorldPoint walkTo;

	// Within this many tiles of a patch after teleporting, walk there instead of teleporting again
	private static final int NEARBY_TILES = 90;

	private Phase phase = Phase.NONE;
	private String instruction;
	private List<ItemReq> clickItems = Collections.emptyList();

	public FarmRunGuide(Client client, IronmanCompanionConfig config, FarmingReader farming)
	{
		this.client = client;
		this.config = config;
		this.farming = farming;
		this.herbVarbits = farming.allHerbVarbits();
	}

	// ---- herb patch objects in the loaded area ----

	public void objectSpawned(GameObject object)
	{
		ObjectComposition def = client.getObjectDefinition(object.getId());
		if (HERB_PATCH_IDS.contains(object.getId())
			|| (def != null && def.getImpostorIds() != null && herbVarbits.contains(def.getVarbitId())))
		{
			patchesInScene.add(object);
		}
		else if (def != null && def.getName() != null)
		{
			String name = def.getName().toLowerCase();
			if (name.contains("portal nexus"))
			{
				nexusInScene.add(object);
			}
			else if (name.endsWith(" portal"))
			{
				housePortals.add(object);
			}
		}
	}

	public void objectDespawned(GameObject object)
	{
		patchesInScene.remove(object);
		nexusInScene.remove(object);
		housePortals.remove(object);
	}

	public void sceneCleared()
	{
		patchesInScene.clear();
		nexusInScene.clear();
		housePortals.clear();
		nexusEntry = null;
		housePortal = null;
	}

	/** The object to walk to right now: the herb patch, a house portal or your Portal Nexus. */
	public GameObject target()
	{
		switch (phase)
		{
			case NEXUS_PORTAL:
				return nearest(nexusInScene, null);
			case HOUSE_PORTAL:
				return housePortal;
			case NONE:
			case TRAVEL:
			case WALK:
			case NEXUS_HOUSE:
			case NEXUS_MENU:
				return null;
			default:
				return nearest(patchesInScene, farming.herbVarbitsHere());
		}
	}

	/** Where the hint arrow should point: the target object, or the patch you're walking to. */
	public WorldPoint arrowPoint()
	{
		GameObject t = target();
		if (t != null)
		{
			return t.getWorldLocation();
		}
		return phase == Phase.WALK ? walkTo : null;
	}

	/** What to call the target object on screen. */
	public String targetName()
	{
		if (phase == Phase.NEXUS_PORTAL)
		{
			return "Portal Nexus";
		}
		if (phase == Phase.HOUSE_PORTAL && housePortal != null)
		{
			ObjectComposition def = client.getObjectDefinition(housePortal.getId());
			return def != null ? def.getName() : "Portal";
		}
		return "Herb patch";
	}

	/** The destination to click in the Portal Nexus menu, when it's open. */
	public Widget nexusEntry()
	{
		return phase == Phase.NEXUS_MENU ? nexusEntry : null;
	}

	private GameObject nearest(Set<GameObject> objects, Set<Integer> onlyVarbits)
	{
		Player me = client.getLocalPlayer();
		GameObject best = null;
		int bestDist = Integer.MAX_VALUE;
		for (GameObject o : objects)
		{
			if (o.getPlane() != client.getPlane())
			{
				continue;
			}
			if (onlyVarbits != null && !HERB_PATCH_IDS.contains(o.getId()))
			{
				ObjectComposition def = client.getObjectDefinition(o.getId());
				if (def == null || !onlyVarbits.contains(def.getVarbitId()))
				{
					continue;
				}
			}
			int d = me == null ? 0 : o.getWorldLocation().distanceTo(me.getWorldLocation());
			if (d < bestDist)
			{
				bestDist = d;
				best = o;
			}
		}
		return best;
	}

	// ---- what to do now ----

	public Phase phase()
	{
		return phase;
	}

	public String instruction()
	{
		return instruction;
	}

	/** Items to click right now (shown filled in your inventory or equipment). */
	public boolean shouldClick(String itemName)
	{
		for (ItemReq r : clickItems)
		{
			if (r.matches(itemName))
			{
				return true;
			}
		}
		return false;
	}

	/** Recalculate from the run and the herb patches around you. */
	public void update(FarmRun run, Map<String, String> herbStatesHere)
	{
		FarmRun.Step step = run.isActive() ? run.current() : null;
		if (step == null)
		{
			set(Phase.NONE, null);
			return;
		}
		String state = herbStatesHere.get(step.patch.regionName);
		if (state == null && nearPatch(step.patch))
		{
			// Teleported nearby (e.g. the Ectophial drops you at the Ectofuntus): walk the rest
			walkTo = step.patch.location;
			set(Phase.WALK, "Walk to the " + step.patch.label + " herb patch (follow the arrow)");
			return;
		}
		String nexusTo = NEXUS_DESTINATION.get(step.patch);
		if (state == null && nexusTo != null && step.travel.label().startsWith("House portal"))
		{
			// House portal or Portal Nexus: house teleport, then the portal, then the destination
			nexusEntry = findNexusEntry(nexusTo);
			housePortal = findHousePortal(nexusTo);
			if (nexusEntry != null)
			{
				String key = hotkey(nexusEntry);
				set(Phase.NEXUS_MENU, "Click " + nexusTo + (key != null ? " (or press " + key + ")" : ""));
			}
			else if (housePortal != null)
			{
				set(Phase.HOUSE_PORTAL, "Enter the " + nexusTo + " portal");
			}
			else if (!nexusInScene.isEmpty())
			{
				set(Phase.NEXUS_PORTAL, "Use the Portal Nexus > " + nexusTo);
			}
			else
			{
				set(Phase.NEXUS_HOUSE, "Teleport to your house", Travel.HOUSE);
			}
			return;
		}
		if (state == null)
		{
			List<ItemReq> items = new ArrayList<>();
			for (ItemReq r : step.travel.items())
			{
				if (!r.optional || r.label.contains("staff"))
				{
					items.add(r);
				}
			}
			set(Phase.TRAVEL, step.travel.how(), items);
			return;
		}
		ItemReq seed = ItemReq.supply(config.herbSeed().itemName, 1, config.herbSeed().itemName);
		ItemReq compost = config.herbCompost().req(1);
		switch (state)
		{
			case "WEEDS":
				set(Phase.RAKE, "Rake the weeds off the patch", ItemReq.of("Rake", 1, "Rake"));
				break;
			case "DEAD":
				set(Phase.CLEAR, "Clear the dead herbs with a spade", ItemReq.of("Spade", 1, "Spade"));
				break;
			case "DISEASED":
				set(Phase.CURE, "Cure the patch with plant cure, or dig it up", ItemReq.of("Plant cure", 1, "Plant cure"));
				break;
			case "HARVESTABLE":
				set(Phase.HARVEST, "Pick the herbs");
				break;
			case "EMPTY":
				if (compost != null && !step.composted)
				{
					set(Phase.PLANT, "Use your " + compostName() + ", then plant a " + seedName(), compost, seed);
				}
				else
				{
					set(Phase.PLANT, "Plant a " + seedName(), seed);
				}
				break;
			case "GROWING":
				if (compost != null && !step.composted)
				{
					// Planted but not composted yet: don't move on until it is
					set(Phase.COMPOST, "Use your " + compostName() + " on the herbs before moving on", compost);
					break;
				}
				set(Phase.NONE, null);
				break;
			default:
				set(Phase.NONE, null);
		}
	}

	private String seedName()
	{
		return config.herbSeed().itemName.toLowerCase();
	}

	private String compostName()
	{
		return config.herbCompost() == Compost.BOTTOMLESS ? "bottomless compost bucket" : config.herbCompost().toString().toLowerCase();
	}

	private boolean nearPatch(HerbPatch patch)
	{
		Player me = client.getLocalPlayer();
		if (me == null || client.isInInstancedRegion())
		{
			return false; // your house is an instance, never "near" a patch
		}
		WorldPoint here = me.getWorldLocation();
		return here.getPlane() == patch.location.getPlane() && here.distanceTo(patch.location) <= NEARBY_TILES;
	}

	private GameObject findHousePortal(String destination)
	{
		String want = destination.toLowerCase();
		for (GameObject o : housePortals)
		{
			ObjectComposition def = client.getObjectDefinition(o.getId());
			if (def != null && def.getName() != null && def.getName().toLowerCase().contains(want))
			{
				return o;
			}
		}
		return null;
	}

	// "6 : Civitas illa Fortis" -> "6"
	private static String hotkey(Widget entry)
	{
		String t = Text.removeTags(entry.getText() == null ? "" : entry.getText()).trim();
		int colon = t.indexOf(':');
		if (colon > 0 && colon <= 3)
		{
			return t.substring(0, colon).trim();
		}
		return null;
	}

	/**
	 * The screen area to outline for a Portal Nexus line: the full row of the
	 * list, cut to the visible part of the scrolling list so it never hangs off.
	 * Null if the line is scrolled out of view.
	 */
	public static java.awt.Rectangle rowBounds(Widget entry)
	{
		java.awt.Rectangle b = entry.getBounds();
		if (b == null)
		{
			return null;
		}
		Widget list = entry.getParent();
		while (list != null && list.getScrollHeight() <= 0)
		{
			list = list.getParent();
		}
		if (list == null)
		{
			return b;
		}
		java.awt.Rectangle view = list.getBounds();
		java.awt.Rectangle row = new java.awt.Rectangle(view.x, b.y, view.width, b.height);
		java.awt.Rectangle visible = row.intersection(view);
		return visible.isEmpty() ? null : visible;
	}

	// Look through the open interfaces for the nexus menu line naming this destination
	private Widget findNexusEntry(String destination)
	{
		if (nexusInScene.isEmpty())
		{
			return null;
		}
		String want = destination.toLowerCase();
		for (WidgetNode node : client.getComponentTable())
		{
			if (node.getId() == 162)
			{
				continue; // the chatbox, where a message could mention the place
			}
			Widget root = client.getWidget(node.getId(), 0);
			Widget found = search(root, want, 0);
			if (found != null)
			{
				return found;
			}
		}
		return null;
	}

	private static Widget search(Widget w, String want, int depth)
	{
		if (w == null || w.isHidden() || depth > 12)
		{
			return null;
		}
		String text = w.getText();
		if (text != null && !text.isEmpty())
		{
			String t = Text.removeTags(text).toLowerCase();
			// Menu lines are short, e.g. "3 : Falador"; skip longer descriptions
			if (t.length() <= 40 && t.contains(want))
			{
				return w;
			}
		}
		for (Widget[] kids : new Widget[][]{w.getDynamicChildren(), w.getStaticChildren(), w.getNestedChildren()})
		{
			if (kids == null)
			{
				continue;
			}
			for (Widget k : kids)
			{
				Widget found = search(k, want, depth + 1);
				if (found != null)
				{
					return found;
				}
			}
		}
		return null;
	}

	private void set(Phase phase, String instruction, ItemReq... items)
	{
		set(phase, instruction, Arrays.asList(items));
	}

	private void set(Phase phase, String instruction, List<ItemReq> items)
	{
		this.phase = phase;
		this.instruction = instruction;
		this.clickItems = items;
	}
}
