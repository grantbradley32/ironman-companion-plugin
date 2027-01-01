package com.grantbradley.ironmancompanion;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.io.IOException;
import java.io.Writer;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.util.Filepath;
import net.runelite.client.util.Text;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.task.Schedule;
import com.grantbradley.ironmancompanion.farming.FarmingReader;
import com.grantbradley.ironmancompanion.farmrun.FarmRun;
import com.grantbradley.ironmancompanion.farmrun.FarmRunGuide;
import com.grantbradley.ironmancompanion.farmrun.FarmRunItemOverlay;
import com.grantbradley.ironmancompanion.farmrun.FarmRunSceneOverlay;
import com.grantbradley.ironmancompanion.farmrun.FarmRunWidgetOverlay;
import net.runelite.api.GameObject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import com.grantbradley.ironmancompanion.farmrun.FarmRunOverlay;
import com.grantbradley.ironmancompanion.farmrun.FarmRunPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.Image;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import net.runelite.client.ui.DrawManager;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import okhttp3.OkHttpClient;

@Slf4j
@PluginDescriptor(
	name = "IronOS",
	internalName = "ironos",
	// Move files saved by earlier versions into the plugin's own data folder
	legacyDataDirectory = "ironman-companion",
	description = "Syncs your bank, farm runs and Miscellania to the IronOS phone app, and shares level-ups and drops with friends",
	tags = {"ironman", "bank", "farming", "timers", "herblore", "friends", "phone"}
)
public class IronmanCompanionPlugin extends Plugin
{
	// The game's id for the bank's item container
	private static final int BANK_CONTAINER_ID = 95;

	// Snapshots are saved in RuneLite's data folder for this plugin:
	// ~/.runelite/plugin-data/ironos/ (bank.json, timers.json)
	private Filepath dataDir;

	@Inject
	private Client client;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private FarmRunOverlay farmRunOverlay;

	@Inject
	private FarmRunItemOverlay farmRunItemOverlay;

	@Inject
	private FarmRunSceneOverlay farmRunSceneOverlay;

	@Inject
	private FarmRunWidgetOverlay farmRunWidgetOverlay;

	private FarmRun farmRun;
	private FarmRunGuide farmRunGuide;
	// Where we pointed the yellow hint arrow, so we only clear our own
	private WorldPoint hintArrowAt;
	private FarmRunPanel farmRunPanel;
	private NavigationButton farmRunButton;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ConfigManager configManager;

	// Kingdom of Miscellania: approval (0-127) and coffer, from the game's varbits
	private static final int MISC_APPROVAL = 72;
	private static final int MISC_COFFERS = 74;
	private static final int THRONE_OF_MISCELLANIA = 359; // quest progress varp
	private static final String GROUP = "ironmancompanion";

	@Inject
	private IronmanCompanionConfig config;

	@Inject
	private OkHttpClient httpClient;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private DrawManager drawManager;

	// Events waiting for a screenshot of the next frame, taken a tick later so popups are on screen
	private final List<Map<String, Object>> awaitingShot = new ArrayList<>();
	private int shotAtTick = -1;
	// Keep screenshots at their real size up to this width, so chat text stays sharp
	private static final int SHOT_WIDTH = 1280;
	// Firestore documents max out at 1 MB; stay well under that
	private static final int SHOT_MAX_BASE64 = 700_000;

	private FirebaseSync firebase;
	private String lastUploadedTimers;

	// Last known state of each timer, so we only announce "ready" once
	private final Map<String, String> lastStates = new HashMap<>();

	@Inject
	private Gson injectedGson;

	private Gson gson;
	private FarmingReader farming;

	@Override
	protected void startUp() throws Exception
	{
		log.info("IronOS started");
		gson = injectedGson.newBuilder().setPrettyPrinting().create();
		try
		{
			dataDir = getPluginDirectory();
		}
		catch (IOException e)
		{
			log.warn("Could not open the plugin data folder; snapshots won't be saved locally", e);
		}
		farming = new FarmingReader(configManager, client);
		firebase = new FirebaseSync(httpClient, gson, this::chatLater);
		lastUploadedTimers = null;

		migrateHerbSettings();

		// Farm run helper: side panel, on-screen guide and bank highlights
		farmRun = new FarmRun(config);
		farmRun.plan();
		farmRunGuide = new FarmRunGuide(client, config, farming);
		farmRunOverlay.setRun(farmRun);
		farmRunOverlay.setGuide(farmRunGuide);
		farmRunItemOverlay.setRun(farmRun);
		farmRunItemOverlay.setGuide(farmRunGuide);
		farmRunSceneOverlay.setGuide(farmRunGuide);
		farmRunWidgetOverlay.setGuide(farmRunGuide);
		overlayManager.add(farmRunOverlay);
		overlayManager.add(farmRunItemOverlay);
		overlayManager.add(farmRunSceneOverlay);
		overlayManager.add(farmRunWidgetOverlay);
		farmRunPanel = new FarmRunPanel(itemManager,
			() -> clientThread.invoke(this::toggleFarmRun),
			() -> clientThread.invoke(() ->
			{
				farmRun.skip();
				refreshFarmRun();
			}),
			order -> saveRouteOrder(order));
		farmRunButton = NavigationButton.builder()
			.tooltip("IronOS farm run")
			.icon(farmRunIcon())
			.priority(7)
			.panel(farmRunPanel)
			.build();
		clientToolbar.addNavigation(farmRunButton);
		clientThread.invokeLater(this::refreshFarmRun);
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.info("IronOS stopped");
		overlayManager.remove(farmRunOverlay);
		overlayManager.remove(farmRunItemOverlay);
		overlayManager.remove(farmRunSceneOverlay);
		overlayManager.remove(farmRunWidgetOverlay);
		clientToolbar.removeNavigation(farmRunButton);
		clientThread.invoke(this::clearHintArrow);
	}

	// ---------- Farm run helper ----------

	private void toggleFarmRun()
	{
		if (farmRun.isActive())
		{
			farmRun.stop();
			farmRunGuide.update(farmRun, java.util.Collections.emptyMap());
			clearHintArrow();
		}
		else
		{
			farmRun.start();
			if (farmRun.isActive())
			{
				chat("Herb run started: " + farmRun.steps().size() + " patches. Items to take are outlined in your bank.");
			}
		}
		refreshFarmRun();
	}

	/**
	 * Earlier versions had an on/off box per herb patch plus a travel setting.
	 * Now the travel setting has an Off choice; carry over what people picked.
	 */
	private void migrateHerbSettings()
	{
		String group = IronmanCompanionConfig.GROUP;
		String[][] patches = {
			{"Ardougne", null}, {"Catherby", null}, {"Falador", null}, {"Morytania", null}, {"Hosidius", null},
			{"FarmingGuild", "SKILLS_NECKLACE"}, {"Ortus", "QUETZAL_WHISTLE"}, {"TrollStronghold", "STONY_BASALT"},
			{"Weiss", "ICY_BASALT"}, {"Harmony", "TABLET"}};
		for (String[] p : patches)
		{
			String oldKey = "herb" + p[0];
			String travelKey = "travel" + p[0];
			String wasOn = configManager.getConfiguration(group, oldKey);
			if (wasOn == null)
			{
				continue;
			}
			if ("false".equals(wasOn))
			{
				configManager.setConfiguration(group, travelKey, "OFF");
			}
			else if (p[1] != null && configManager.getConfiguration(group, travelKey) == null)
			{
				// It was on with the old default teleport, which is now Off by default
				configManager.setConfiguration(group, travelKey, p[1]);
			}
			configManager.unsetConfiguration(group, oldKey);
		}
	}

	// The panel's dragged order covers the patches in your run; patches that are
	// Off keep their old place after them, so turning one back on is predictable
	private void saveRouteOrder(List<String> dragged)
	{
		List<String> order = new ArrayList<>(dragged);
		for (com.grantbradley.ironmancompanion.farmrun.HerbPatch p : FarmRun.routeOrder(config.herbRouteOrder()))
		{
			if (!order.contains(p.name()))
			{
				order.add(p.name());
			}
		}
		configManager.setConfiguration(IronmanCompanionConfig.GROUP, "herbRouteOrder", String.join(",", order));
	}

	/** Recount items and send the panel a fresh view. Call on the client thread. */
	private void refreshFarmRun()
	{
		if (farmRun == null)
		{
			return;
		}
		if (!farmRun.isActive())
		{
			farmRun.plan();
		}
		ItemContainer inv = client.getItemContainer(93);
		ItemContainer worn = client.getItemContainer(94);
		ItemContainer bank = client.getItemContainer(BANK_CONTAINER_ID);
		List<Item> carried = new ArrayList<>();
		if (inv != null)
		{
			carried.addAll(java.util.Arrays.asList(inv.getItems()));
		}
		if (worn != null)
		{
			carried.addAll(java.util.Arrays.asList(worn.getItems()));
		}
		farmRun.count(carried.toArray(new Item[0]), bank == null ? null : bank.getItems(),
			id -> itemManager.getItemComposition(itemManager.canonicalize(id)).getName());

		List<FarmRunPanel.NeedRow> needs = new ArrayList<>();
		for (FarmRun.Need n : farmRun.needs())
		{
			String status;
			Color color;
			if (n.satisfied())
			{
				status = "Packed";
				color = new Color(0, 200, 83);
			}
			else if (n.req.optional)
			{
				status = n.available() ? "In bank" : "Optional";
				color = new Color(160, 160, 160);
			}
			else if (n.available())
			{
				status = "Take " + (n.req.quantity - n.carried);
				color = new Color(255, 152, 31);
			}
			else
			{
				status = "Need " + (n.req.quantity - n.carried - n.inBank);
				color = new Color(255, 90, 90);
			}
			String label = (n.req.quantity > 1 ? n.req.quantity + " x " : "") + n.req.label;
			needs.add(new FarmRunPanel.NeedRow(label, status, color, n.iconId > 0 ? n.iconId : n.req.defaultIcon()));
		}

		Map<String, Map<String, Object>> herbPatches = new HashMap<>();
		for (Map<String, Object> p : farming.patches())
		{
			if ("Herb Patches".equals(p.get("tab")))
			{
				herbPatches.put((String) p.get("location"), p);
			}
		}
		long now = Instant.now().getEpochSecond();
		FarmRun.Step current = farmRun.isActive() ? farmRun.current() : null;
		List<FarmRunPanel.StepRow> steps = new ArrayList<>();
		for (FarmRun.Step st : farmRun.steps())
		{
			String status = st == current && farmRunGuide != null && farmRunGuide.phase() == FarmRunGuide.Phase.COMPOST
				? "Compost it"
				: FarmRunPanel.statusText(herbPatches.get(st.patch.regionName), now);
			steps.add(new FarmRunPanel.StepRow(st.patch.name(), st.patch.label, st.travel.label(), status, st.done, st == current));
		}
		FarmRunPanel.View view = new FarmRunPanel.View(farmRun.isActive(), farmRun.doneCount(), needs, steps);
		SwingUtilities.invokeLater(() -> farmRunPanel.show(view));
	}

	// Yellow arrow over the patch to use, like Quest Helper
	private void pointHintArrow(WorldPoint at)
	{
		if (at == null)
		{
			clearHintArrow();
			return;
		}
		if (!at.equals(hintArrowAt))
		{
			client.setHintArrow(at);
			hintArrowAt = at;
		}
	}

	private void clearHintArrow()
	{
		if (hintArrowAt != null)
		{
			client.clearHintArrow();
			hintArrowAt = null;
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (farmRunGuide != null)
		{
			farmRunGuide.objectSpawned(event.getGameObject());
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		if (farmRunGuide != null)
		{
			farmRunGuide.objectDespawned(event.getGameObject());
		}
	}

	// A small green herb leaf for the sidebar button
	private static BufferedImage farmRunIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(76, 175, 80));
		g.fillOval(3, 1, 10, 13);
		g.setColor(new Color(27, 94, 32));
		g.drawLine(8, 3, 8, 15);
		g.dispose();
		return img;
	}

	// ---------- Sharing with friends ----------

	private static final Pattern COLLECTION_LOG = Pattern.compile("New item added to your collection log: (.+)");
	// The same compost messages RuneLite's Time Tracking plugin reads
	private static final Pattern COMPOST_USED = Pattern.compile(
		"You treat the .+ with (ultra|super|)compost\\."
			+ "|^The .+ has been treated with (ultra|super|)compost"
			+ "|This .+ has already been (treated|fertilised) with (ultra|super|)compost"
			+ "|The soil has been treated with (ultra|super|)compost");
	private static final Pattern DIARY_DONE = Pattern.compile(
		"[Cc]ongratulations! You have completed all of the (easy|medium|hard|elite) tasks in the (.+?) area");
	private static final Pattern CLUE_DONE = Pattern.compile(
		"You have completed ([\\d,]+) (beginner|easy|medium|hard|elite|master) Treasure Trails?");
	private static final Pattern SLAYER_DONE = Pattern.compile(
		"You have completed your task! You killed ([\\d,]+) ([^.]+)");
	private static final Pattern KILL_COUNT = Pattern.compile(
		"Your (?:completed )?(.+?) (?:kill |chest |success )?count is: ?([\\d,]+)");
	private static final Pattern PERSONAL_BEST = Pattern.compile(
		"(?i)duration: ?([0-9:.]+)[^(]*\\(new personal best\\)");
	// The boss from the last kill count message, for the personal best that follows it
	private String lastBoss;
	private int lastBossTick = -100;

	private static final Pattern QUEST_DONE = Pattern.compile("[Cc]ongratulations, you've completed a quest: (.+?)\\.?$");
	private static final Pattern COMBAT_TASK = Pattern.compile("[Cc]ongratulations, you've completed an? (\\w+) combat task: (.+?)\\.?( \\(.*)?$");

	// Levels seen since logging in; the first value for each skill is only a baseline
	private final Map<Skill, Integer> knownLevels = new HashMap<>();

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Skill skill = event.getSkill();
		int level = client.getRealSkillLevel(skill);
		Integer before = knownLevels.put(skill, level);
		if (before == null || level <= before || level < config.shareMinLevel())
		{
			return;
		}
		Map<String, Object> e = newEvent("level", "Reached " + level + " " + skill.getName());
		e.put("skill", skill.getName());
		e.put("level", level);
		shareLater(e);
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		String msg = Text.removeTags(event.getMessage());

		if (farmRun != null && farmRun.isActive() && COMPOST_USED.matcher(msg).find())
		{
			farmRun.markComposted(farming.herbStatesHere());
			refreshFarmRun();
		}

		Matcher m = COLLECTION_LOG.matcher(msg);
		if (m.find() && config.shareCollectionLog())
		{
			Map<String, Object> e = newEvent("collection", "New collection log slot: " + m.group(1).trim());
			e.put("item", m.group(1).trim());
			shareLater(e);
			return;
		}
		m = DIARY_DONE.matcher(msg);
		if (m.find())
		{
			if (config.shareDiaries())
			{
				String tier = m.group(1).substring(0, 1).toUpperCase() + m.group(1).substring(1);
				Map<String, Object> e = newEvent("diary", "Completed the " + tier + " " + m.group(2).trim() + " Diary");
				e.put("tier", m.group(1));
				e.put("area", m.group(2).trim());
				shareLater(e);
			}
			return;
		}
		m = CLUE_DONE.matcher(msg);
		if (m.find())
		{
			if (config.shareClues())
			{
				String count = m.group(1);
				Map<String, Object> e = newEvent("clue", "Finished a " + m.group(2) + " clue scroll (" + count + " total)");
				e.put("tier", m.group(2));
				e.put("count", Integer.parseInt(count.replace(",", "")));
				shareLater(e);
			}
			return;
		}
		m = SLAYER_DONE.matcher(msg);
		if (m.find())
		{
			if (config.shareSlayer())
			{
				shareLater(newEvent("slayer", "Finished a Slayer task: " + m.group(1) + " " + m.group(2).trim()));
			}
			return;
		}
		m = KILL_COUNT.matcher(msg);
		if (m.find())
		{
			String boss = m.group(1).trim();
			int kc = Integer.parseInt(m.group(2).replace(",", ""));
			lastBoss = boss;
			lastBossTick = client.getTickCount();
			int every = config.shareKillCountEvery();
			if (every > 0 && (kc == 1 || kc % every == 0))
			{
				Map<String, Object> e = newEvent("kc", kc == 1 ? "First " + boss + " kill!" : kc + " " + boss + " kills");
				e.put("boss", boss);
				e.put("count", kc);
				shareLater(e);
			}
			return;
		}
		m = PERSONAL_BEST.matcher(msg);
		if (m.find())
		{
			if (config.sharePersonalBests())
			{
				boolean known = lastBoss != null && client.getTickCount() - lastBossTick <= 5;
				Map<String, Object> e = newEvent("pb", "New personal best" + (known ? " at " + lastBoss : "") + ": " + m.group(1));
				if (known)
				{
					e.put("boss", lastBoss);
				}
				e.put("time", m.group(1));
				shareLater(e);
			}
			return;
		}
		m = QUEST_DONE.matcher(msg);
		if (m.find() && config.shareQuests())
		{
			shareLater(newEvent("quest", "Completed " + m.group(1).trim()));
			return;
		}
		m = COMBAT_TASK.matcher(msg);
		if (m.find() && config.shareCombatTasks())
		{
			Map<String, Object> e = newEvent("combat", "Finished the " + m.group(1) + " combat task " + m.group(2).trim());
			shareLater(e);
			return;
		}
		if (!config.sharePets())
		{
			return;
		}
		if (msg.startsWith("You have a funny feeling like you're being followed")
			|| msg.startsWith("You feel something weird sneaking into your backpack"))
		{
			shareLater(newEvent("pet", "Got a new pet!"));
		}
		else if (msg.startsWith("You have a funny feeling like you would have been followed"))
		{
			shareLater(newEvent("pet", "Got a duplicate pet"));
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() != client.getLocalPlayer() || !config.shareDeaths())
		{
			return;
		}
		String where = client.isInInstancedRegion() ? null : describeArea();
		shareLater(newEvent("death", where != null ? "Died " + where : "Died"));
	}

	// A rough place name from the map, for death posts
	private String describeArea()
	{
		if (client.getLocalPlayer() == null)
		{
			return null;
		}
		WorldPoint p = client.getLocalPlayer().getWorldLocation();
		if (p.getY() >= 3520 && p.getY() < 4000 && p.getX() >= 2944 && p.getX() < 3392)
		{
			return "in the Wilderness";
		}
		return null;
	}

	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		for (ItemStack stack : event.getItems())
		{
			long value = (long) itemManager.getItemPrice(stack.getId()) * stack.getQuantity();
			if (value < config.shareMinValue())
			{
				continue;
			}
			String name = itemManager.getItemComposition(stack.getId()).getName();
			String title = (stack.getQuantity() > 1 ? stack.getQuantity() + " x " : "") + name;
			Map<String, Object> e = newEvent("drop", title + " from " + event.getName());
			e.put("itemId", stack.getId());
			e.put("item", name);
			e.put("value", value);
			shareLater(e);
		}
	}

	private Map<String, Object> newEvent(String type, String title)
	{
		Map<String, Object> e = new LinkedHashMap<>();
		e.put("type", type);
		e.put("title", title);
		e.put("rsn", client.getLocalPlayer() != null ? client.getLocalPlayer().getName() : null);
		e.put("at", Instant.now().toString());
		return e;
	}

	private void shareLater(Map<String, Object> event)
	{
		saveJson("last-event.json", event);
		if (!config.shareEvents() || !config.syncEnabled() || firebase == null)
		{
			return;
		}
		if (config.shareScreenshots())
		{
			awaitingShot.add(event);
			if (shotAtTick < 0)
			{
				shotAtTick = client.getTickCount() + 1;
			}
			return;
		}
		send(event);
	}

	private void send(Map<String, Object> event)
	{
		String email = config.firebaseEmail().trim();
		String password = config.firebasePassword();
		executor.execute(() -> firebase.addEvent(email, password, event));
	}

	// Called each tick: once it's time, grab the next drawn frame and attach it
	private void takeWaitingScreenshot()
	{
		if (shotAtTick < 0 || client.getTickCount() < shotAtTick)
		{
			return;
		}
		shotAtTick = -1;
		List<Map<String, Object>> events = new ArrayList<>(awaitingShot);
		awaitingShot.clear();
		drawManager.requestNextFrameListener(frame -> executor.execute(() ->
		{
			String jpeg = toSmallJpeg(frame);
			for (Map<String, Object> e : events)
			{
				if (jpeg != null)
				{
					e.put("image", jpeg);
					e.put("hasImage", true);
				}
				send(e);
			}
		}));
	}

	private static String jpegBase64(BufferedImage image, float quality) throws IOException
	{
		Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
		if (!writers.hasNext())
		{
			return null;
		}
		ImageWriter writer = writers.next();
		ImageWriteParam param = writer.getDefaultWriteParam();
		param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		param.setCompressionQuality(quality);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes))
		{
			writer.setOutput(out);
			writer.write(null, new IIOImage(image, null, null), param);
		}
		finally
		{
			writer.dispose();
		}
		return Base64.getEncoder().encodeToString(bytes.toByteArray());
	}

	/** Turns the frame into a sharp JPEG that fits in one Firestore event, as base64. */
	private static String toSmallJpeg(Image frame)
	{
		try
		{
			int w = frame.getWidth(null);
			int h = frame.getHeight(null);
			if (w <= 0 || h <= 0)
			{
				return null;
			}
			int outW = Math.min(SHOT_WIDTH, w);
			int outH = Math.max(1, h * outW / w);
			BufferedImage small = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = small.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.drawImage(frame, 0, 0, outW, outH, null);
			g.dispose();

			// Best quality that still fits
			for (float quality : new float[]{0.92f, 0.85f, 0.75f, 0.6f})
			{
				String b64 = jpegBase64(small, quality);
				if (b64 == null)
				{
					return null;
				}
				if (b64.length() <= SHOT_MAX_BASE64)
				{
					return b64;
				}
			}
			return null;
		}
		catch (Exception ex)
		{
			log.warn("Couldn't make the event screenshot", ex);
			return null;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		if (gameStateChanged.getGameState() == GameState.LOGGING_IN || gameStateChanged.getGameState() == GameState.HOPPING)
		{
			knownLevels.clear();
		}
		if (gameStateChanged.getGameState() == GameState.LOADING && farmRunGuide != null)
		{
			// The area is reloading; patch objects will spawn again
			farmRunGuide.sceneCleared();
			hintArrowAt = null;
		}
		if (gameStateChanged.getGameState() == GameState.LOGIN_SCREEN)
		{
			announced = false;
			lastBankSignature = null;
		}
		// LOGGED_IN also fires after every loading screen, so only greet once per login
		if (gameStateChanged.getGameState() == GameState.LOGGED_IN && !announced)
		{
			announced = true;
			chat("IronOS is running. Open your bank to take a snapshot.");
		}
	}

	// The bank fires a change for every deposit and withdrawal. Wait until it
	// has been quiet for a few game ticks, then take one snapshot.
	private static final int BANK_QUIET_TICKS = 3;
	private boolean announced = false;
	private int bankChangedAtTick = -1;
	private String lastBankSignature;

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		takeWaitingScreenshot();
		if (farmRun != null && farmRun.isActive())
		{
			Map<String, String> herbsHere = farming.herbStatesHere();
			FarmRun.Step before = farmRun.current();
			if (farmRun.update(herbsHere))
			{
				FarmRun.Step next = farmRun.current();
				chat(next == null ? "Herb run complete!" : before.patch.label + " planted. Next: " + next.patch.label + ": " + next.travel.how() + ".");
				refreshFarmRun();
			}
			FarmRunGuide.Phase was = farmRunGuide.phase();
			farmRunGuide.update(farmRun, herbsHere);
			pointHintArrow(farmRunGuide.arrowPoint());
			if (farmRunGuide.phase() == FarmRunGuide.Phase.COMPOST && was != FarmRunGuide.Phase.COMPOST)
			{
				chat("Use your compost on the herbs before moving on.");
				refreshFarmRun();
			}
		}
		else if (hintArrowAt != null)
		{
			clearHintArrow();
		}
		// Patch timers in the panel: refresh about once a minute
		if (farmRunPanel != null && client.getTickCount() % 100 == 0)
		{
			refreshFarmRun();
		}

		if (bankChangedAtTick >= 0 && client.getTickCount() - bankChangedAtTick >= BANK_QUIET_TICKS)
		{
			bankChangedAtTick = -1;
			ItemContainer bank = client.getItemContainer(BANK_CONTAINER_ID);
			if (bank != null)
			{
				takeBankSnapshot(bank);
			}
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int id = event.getContainerId();
		if (farmRun != null && (id == 93 || id == 94 || id == BANK_CONTAINER_ID))
		{
			refreshFarmRun();
		}
		if (event.getContainerId() != BANK_CONTAINER_ID)
		{
			return;
		}

		bankChangedAtTick = client.getTickCount();
	}

	private void takeBankSnapshot(ItemContainer bank)
	{
		// Skip it entirely if nothing in the bank changed since the last snapshot
		StringBuilder sig = new StringBuilder();
		for (Item item : bank.getItems())
		{
			sig.append(item.getId()).append(':').append(item.getQuantity()).append(',');
		}
		for (int t = 0; t < 9; t++)
		{
			sig.append(client.getVarbitValue(4171 + t)).append(';');
		}
		String signature = sig.toString();
		if (signature.equals(lastBankSignature))
		{
			return;
		}
		boolean first = lastBankSignature == null;
		lastBankSignature = signature;

		List<Map<String, Object>> items = new ArrayList<>();
		int realItems = 0;

		// Bank items are stored tab by tab: tab 1, tab 2 ... tab 9, then untabbed items.
		// These varbits hold how many slots each tab uses.
		int[] tabSizes = new int[9];
		for (int t = 0; t < 9; t++)
		{
			tabSizes[t] = client.getVarbitValue(4171 + t);
		}

		Item[] slots = bank.getItems();
		int tab = 1;
		int usedInTab = 0;
		for (int slot = 0; slot < slots.length; slot++)
		{
			// Work out which tab this slot belongs to (0 = untabbed)
			while (tab <= 9 && usedInTab >= tabSizes[tab - 1])
			{
				tab++;
				usedInTab = 0;
			}
			int slotTab = tab <= 9 ? tab : 0;
			usedInTab++;

			Item item = slots[slot];
			if (item.getId() <= 0)
			{
				continue;
			}

			ItemComposition comp = itemManager.getItemComposition(item.getId());
			boolean placeholder = comp.getPlaceholderTemplateId() != -1;
			boolean filler = "Bank filler".equals(comp.getName());

			Map<String, Object> entry = new LinkedHashMap<>();
			entry.put("id", item.getId());
			entry.put("name", comp.getName());
			entry.put("quantity", placeholder || filler ? 0 : item.getQuantity());
			entry.put("tab", slotTab);
			if (placeholder)
			{
				entry.put("placeholder", true);
				// Placeholders have their own ID with no picture; send the real item's too
				entry.put("realId", comp.getPlaceholderId());
			}
			if (filler)
			{
				entry.put("filler", true);
			}
			items.add(entry);

			if (!placeholder && !filler && item.getQuantity() > 0)
			{
				realItems++;
			}
		}

		Map<String, Object> snapshot = new LinkedHashMap<>();
		snapshot.put("player", client.getLocalPlayer() != null ? client.getLocalPlayer().getName() : null);
		snapshot.put("takenAt", Instant.now().toString());
		snapshot.put("itemCount", realItems);
		snapshot.put("items", items);
		// What you are wearing and carrying counts as owned too
		snapshot.put("worn", containerItems(94));
		snapshot.put("inventory", containerItems(93));
		// Real (unboosted) levels, for the phone's DPS calculator
		Map<String, Object> stats = new LinkedHashMap<>();
		for (Skill skill : new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC, Skill.PRAYER, Skill.HITPOINTS, Skill.HERBLORE})
		{
			stats.put(skill.getName().toLowerCase(), client.getRealSkillLevel(skill));
		}
		snapshot.put("stats", stats);
		// Every skill's level and experience, for the Home screen
		Map<String, Object> skills = new LinkedHashMap<>();
		for (Skill skill : Skill.values())
		{
			if (skill == Skill.OVERALL)
			{
				continue;
			}
			Map<String, Object> sk = new LinkedHashMap<>();
			sk.put("level", client.getRealSkillLevel(skill));
			sk.put("xp", client.getSkillExperience(skill));
			skills.put(skill.getName(), sk);
		}
		snapshot.put("skills", skills);
		snapshot.put("totalLevel", client.getTotalLevel());

		// The bank's potion storage keeps potions as doses, outside the normal
		// bank items. Read it on the next client tick, the same way RuneLite's
		// Bank Tags plugin does, then save and upload the snapshot.
		final int itemTotal = realItems;
		clientThread.invokeLater(() ->
		{
			try
			{
				snapshot.put("potionStorage", readPotionStorage());
			}
			catch (Exception e)
			{
				log.warn("Could not read potion storage", e);
			}
			saveSnapshot(snapshot);
			uploadLater("bank", snapshot);
			log.info("Bank snapshot: {} different items", itemTotal);
			if (first)
			{
				chat("Bank snapshot saved: " + itemTotal + " different items.");
			}
		});
	}

	/** Potions in the bank's potion storage: item ID, name and doses stored. */
	private List<Map<String, Object>> readPotionStorage()
	{
		List<Map<String, Object>> potions = new ArrayList<>();
		for (int listEnum : new int[]{4826, 4829})
		{
			EnumComposition list = client.getEnum(listEnum);
			for (int potionEnumId : list.getIntVals())
			{
				EnumComposition potionEnum = client.getEnum(potionEnumId);
				client.runScript(3750, potionEnumId);
				int doses = client.getIntStack()[0];
				client.runScript(4818, potionEnumId);
				int withdrawDoses = client.getIntStack()[0];
				if (doses <= 0 || withdrawDoses <= 0)
				{
					continue;
				}
				int itemId = potionEnum.getIntValue(withdrawDoses);
				Map<String, Object> potion = new LinkedHashMap<>();
				potion.put("id", itemId);
				potion.put("name", client.getItemDefinition(itemId).getName());
				potion.put("doses", doses);
				potion.put("dosesPerItem", withdrawDoses);
				potions.add(potion);
			}
		}
		return potions;
	}


	/**
	 * Every 30 seconds, read farming and bird house timers saved by RuneLite's
	 * Time Tracking plugin and save them to timers.json.
	 */
	@Schedule(period = 30, unit = ChronoUnit.SECONDS, asynchronous = true)
	public void updateTimers()
	{
		try
		{
			// Read what RuneLite's Time Tracking plugin has saved for this account
			List<Map<String, Object>> timers = new ArrayList<>();
			for (Map<String, Object> timer : farming.timers())
			{
				addTimer(timers, timer);
			}
			List<Map<String, Object>> patches = farming.patches();

			Map<String, Object> file = new LinkedHashMap<>();
			file.put("updatedAt", Instant.now().toString());
			file.put("timers", timers);
			file.put("patches", patches);
			Map<String, Object> misc = miscellania();
			if (misc != null)
			{
				file.put("miscellania", misc);
			}
			saveJson("timers.json", file);

			// Only upload when a state or ready time actually changed
			List<Map<String, Object>> forUpload = new ArrayList<>();
			for (Map<String, Object> timer : timers)
			{
				Map<String, Object> copy = new LinkedHashMap<>(timer);
				copy.remove("minutesLeft");
				forUpload.add(copy);
			}
			String signature = gson.toJson(forUpload) + gson.toJson(patches) + gson.toJson(misc);
			if (config.syncEnabled() && !signature.equals(lastUploadedTimers))
			{
				lastUploadedTimers = signature;
				Map<String, Object> doc = new LinkedHashMap<>();
				doc.put("updatedAt", Instant.now().toString());
				doc.put("timers", forUpload);
				doc.put("patches", patches);
				if (misc != null)
				{
					doc.put("miscellania", misc);
				}
				uploadLater("timers", doc);
			}
		}
		catch (Exception e)
		{
			log.warn("Could not read farming timers", e);
		}
	}

	private void addTimer(List<Map<String, Object>> timers, Map<String, Object> timer)
	{
		String name = (String) timer.get("name");
		String stateName = (String) timer.get("state");
		Object readyAt = timer.get("readyAt");
		if (readyAt != null)
		{
			long minutesLeft = Math.max(0, (Instant.parse((String) readyAt).getEpochSecond() - Instant.now().getEpochSecond()) / 60);
			timer.put("minutesLeft", minutesLeft);
		}
		timers.add(timer);

		// Announce in chat when something finishes growing
		String previous = lastStates.put(name, stateName);
		if ("IN_PROGRESS".equals(previous) && "COMPLETED".equals(stateName))
		{
			chatLater(name + " are ready!");
		}
	}

	private List<Map<String, Object>> containerItems(int containerId)
	{
		List<Map<String, Object>> list = new ArrayList<>();
		ItemContainer container = client.getItemContainer(containerId);
		if (container == null)
		{
			return list;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() <= 0 || item.getQuantity() <= 0)
			{
				continue;
			}
			Map<String, Object> entry = new LinkedHashMap<>();
			entry.put("id", item.getId());
			entry.put("name", itemManager.getItemComposition(item.getId()).getName());
			entry.put("quantity", item.getQuantity());
			list.add(entry);
		}
		return list;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() != MISC_APPROVAL && event.getVarbitId() != MISC_COFFERS)
		{
			return;
		}
		if (client.getVarpValue(THRONE_OF_MISCELLANIA) <= 0)
		{
			return; // kingdom not unlocked yet
		}
		int approval = client.getVarbitValue(MISC_APPROVAL);
		int coffer = client.getVarbitValue(MISC_COFFERS);
		String savedApproval = configManager.getRSProfileConfiguration(GROUP, "miscApproval");
		String savedCoffer = configManager.getRSProfileConfiguration(GROUP, "miscCoffer");
		if (String.valueOf(approval).equals(savedApproval) && String.valueOf(coffer).equals(savedCoffer))
		{
			return; // same values after logging in: not a real change
		}
		configManager.setRSProfileConfiguration(GROUP, "miscApproval", approval);
		configManager.setRSProfileConfiguration(GROUP, "miscCoffer", coffer);
		configManager.setRSProfileConfiguration(GROUP, "miscChangedAt", Instant.now().toString());
		// Checking a quest runs a game script, which can't happen inside this event
		clientThread.invokeLater(() ->
		{
			boolean royalTrouble = Quest.ROYAL_TROUBLE.getState(client) == QuestState.FINISHED;
			configManager.setRSProfileConfiguration(GROUP, "miscRoyalTrouble", royalTrouble);
		});
		lastUploadedTimers = null; // upload the new values on the next check
	}

	private Map<String, Object> miscellania()
	{
		String approval = configManager.getRSProfileConfiguration(GROUP, "miscApproval");
		String coffer = configManager.getRSProfileConfiguration(GROUP, "miscCoffer");
		String changedAt = configManager.getRSProfileConfiguration(GROUP, "miscChangedAt");
		if (approval == null || coffer == null || changedAt == null)
		{
			return null;
		}
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("approval", Integer.parseInt(approval));
		m.put("coffer", Integer.parseInt(coffer));
		m.put("changedAt", changedAt);
		m.put("royalTrouble", Boolean.parseBoolean(configManager.getRSProfileConfiguration(GROUP, "miscRoyalTrouble")));
		return m;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (IronmanCompanionConfig.GROUP.equals(event.getGroup()))
		{
			// Settings changed: upload timers again on the next check
			lastUploadedTimers = null;
			clientThread.invokeLater(this::refreshFarmRun);
		}
	}

	private void uploadLater(String docName, Map<String, Object> data)
	{
		if (!config.syncEnabled() || firebase == null)
		{
			return;
		}
		String email = config.firebaseEmail().trim();
		String password = config.firebasePassword();
		executor.execute(() -> firebase.upload(email, password, docName, data));
	}

	private void saveSnapshot(Map<String, Object> snapshot)
	{
		saveJson("bank.json", snapshot);
	}

	private void saveJson(String fileName, Object data)
	{
		// Writing to disk can stall the game, so do it in the background
		executor.execute(() -> writeJson(fileName, data));
	}

	private void writeJson(String fileName, Object data)
	{
		if (dataDir == null)
		{
			return;
		}
		try (Writer writer = dataDir.joinSegment(fileName).openWriter())
		{
			gson.toJson(data, writer);
		}
		catch (IOException e)
		{
			log.warn("Could not save " + fileName, e);
		}
	}

	// Chat messages must be sent on the game's own thread, and only when logged in
	private void chatLater(String message)
	{
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				chat(message);
			}
		});
	}

	private void chat(String message)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
	}

	@Provides
	IronmanCompanionConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(IronmanCompanionConfig.class);
	}
}
