package com.grantbradley.ironmancompanion.farmrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel: start or stop a herb run, see what to bring (with item
 * pictures) and the route with each patch's status. It only shows what the
 * plugin hands it; the buttons call back into the plugin, which does the work
 * on the game thread.
 */
public class FarmRunPanel extends PluginPanel
{
	static final Color ORANGE = new Color(255, 152, 31);
	static final Color GREEN = new Color(0, 200, 83);
	static final Color RED = new Color(255, 90, 90);
	static final Color MUTED = new Color(160, 160, 160);
	private static final int TEXT_WIDTH = 108;

	/** One line of the bring list. */
	public static final class NeedRow
	{
		final String label;
		final String status;
		final Color color;
		final int iconId;

		public NeedRow(String label, String status, Color color, int iconId)
		{
			this.label = label;
			this.status = status;
			this.color = color;
			this.iconId = iconId;
		}
	}

	/** One stop on the route. */
	public static final class StepRow
	{
		/** The patch's id, used when you drag the route into a new order. */
		final String id;
		final String patch;
		final String travel;
		final String status;
		final boolean done;
		final boolean current;

		public StepRow(String id, String patch, String travel, String status, boolean done, boolean current)
		{
			this.id = id;
			this.patch = patch;
			this.travel = travel;
			this.status = status;
			this.done = done;
			this.current = current;
		}
	}

	/** Everything the panel shows, copied from the run on the game thread. */
	public static final class View
	{
		final boolean active;
		final int done;
		final List<NeedRow> needs;
		final List<StepRow> steps;

		public View(boolean active, int done, List<NeedRow> needs, List<StepRow> steps)
		{
			this.active = active;
			this.done = done;
			this.needs = needs;
			this.steps = steps;
		}
	}

	private final ItemManager itemManager;
	private final JButton startButton = new JButton();
	private final JButton skipButton = new JButton("Skip patch");
	private final JLabel subtitle = new JLabel();
	private final Progress progress = new Progress();
	private final JPanel needsList = column();
	private final JPanel stepsList = column();
	private final JLabel routeHint = new JLabel();
	private final Consumer<List<String>> onReorder;

	// Dragging the route into a new order
	private final List<JPanel> cards = new ArrayList<>();
	private List<String> routeIds = new ArrayList<>();
	private int dragFrom = -1;
	private int dragTo = -1;

	public FarmRunPanel(ItemManager itemManager, Runnable onStartStop, Runnable onSkip, Consumer<List<String>> onReorder)
	{
		this.itemManager = itemManager;
		this.onReorder = onReorder;
		setLayout(new BorderLayout());
		setBorder(new EmptyBorder(10, 10, 10, 10));

		JPanel top = column();

		JLabel title = new JLabel("Herb run");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(ORANGE);
		top.add(title);

		subtitle.setFont(FontManager.getRunescapeSmallFont());
		subtitle.setForeground(MUTED);
		top.add(subtitle);

		progress.setBorder(new EmptyBorder(6, 0, 8, 0));
		top.add(progress);

		JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
		buttons.setOpaque(false);
		startButton.setFocusPainted(false);
		skipButton.setFocusPainted(false);
		startButton.addActionListener(e -> onStartStop.run());
		skipButton.addActionListener(e -> onSkip.run());
		buttons.add(startButton);
		buttons.add(skipButton);
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		top.add(buttons);

		top.add(heading("Bring"));
		top.add(needsList);

		top.add(heading("Route"));
		routeHint.setFont(FontManager.getRunescapeSmallFont());
		routeHint.setForeground(MUTED);
		routeHint.setBorder(new EmptyBorder(0, 0, 5, 0));
		top.add(routeHint);
		top.add(stepsList);

		JLabel hint = new JLabel(html("Choose patches, teleports and seeds in the IronOS settings under "
			+ "Farm run: herbs. Items to take are outlined orange in your bank.", PluginPanel.PANEL_WIDTH - 20));
		hint.setFont(FontManager.getRunescapeSmallFont());
		hint.setForeground(MUTED);
		hint.setBorder(new EmptyBorder(14, 0, 0, 0));
		top.add(hint);

		add(top, BorderLayout.NORTH);
	}

	/** Refresh everything. Call on the Swing thread. */
	public void show(View view)
	{
		int total = view.steps.size();
		startButton.setText(view.active ? "Stop run" : "Start run");
		startButton.setEnabled(total > 0);
		skipButton.setEnabled(view.active);
		if (total == 0)
		{
			subtitle.setText("No patches chosen in settings");
		}
		else if (view.active)
		{
			subtitle.setText(view.done + " of " + total + " planted");
		}
		else
		{
			subtitle.setText(total + " patches in your route");
		}
		progress.set(view.active ? view.done : 0, Math.max(total, 1));

		needsList.removeAll();
		for (NeedRow n : view.needs)
		{
			needsList.add(needRow(n));
		}

		stepsList.removeAll();
		cards.clear();
		routeIds = new ArrayList<>();
		boolean canDrag = !view.active && view.steps.size() > 1;
		routeHint.setText(canDrag ? "Drag patches to change the order" : view.active ? "Stop the run to change the order" : "");
		int i = 1;
		for (StepRow s : view.steps)
		{
			JPanel card = stepCard(i++, s);
			if (canDrag)
			{
				makeDraggable(card, cards.size());
			}
			cards.add(card);
			routeIds.add(s.id);
			stepsList.add(card);
			stepsList.add(gap(4));
		}
		revalidate();
		repaint();
	}

	private JPanel needRow(NeedRow n)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(3, 4, 3, 6));

		JLabel icon = new JLabel();
		icon.setPreferredSize(new Dimension(36, 32));
		icon.setHorizontalAlignment(SwingConstants.CENTER);
		if (n.iconId > 0)
		{
			itemManager.getImage(n.iconId).addTo(icon);
		}
		row.add(icon, BorderLayout.WEST);

		JLabel name = new JLabel(html(n.label, TEXT_WIDTH));
		name.setForeground(Color.WHITE);
		row.add(name, BorderLayout.CENTER);

		JLabel status = new JLabel(n.status, SwingConstants.RIGHT);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(n.color);
		row.add(status, BorderLayout.EAST);

		JPanel wrap = column();
		wrap.add(row);
		wrap.add(gap(2));
		return wrap;
	}

	private JPanel stepCard(int number, StepRow s)
	{
		Color accent = s.done ? GREEN : s.current ? ORANGE : ColorScheme.MEDIUM_GRAY_COLOR;
		JPanel card = new JPanel(new BorderLayout(6, 0));
		card.setBackground(s.current ? ColorScheme.DARKER_GRAY_HOVER_COLOR : ColorScheme.DARKER_GRAY_COLOR);
		javax.swing.border.Border base = BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
			new EmptyBorder(6, 7, 6, 7));
		card.putClientProperty("baseBorder", base);
		card.setBorder(base);

		JLabel num = new JLabel(s.done ? "Done" : String.valueOf(number), SwingConstants.CENTER);
		num.setFont(FontManager.getRunescapeSmallFont());
		num.setForeground(accent);
		num.setPreferredSize(new Dimension(26, 20));
		card.add(num, BorderLayout.WEST);

		JPanel text = column();
		text.setOpaque(false);
		JLabel name = new JLabel(s.patch);
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(s.done ? MUTED : Color.WHITE);
		JLabel how = new JLabel(html(s.travel, TEXT_WIDTH - 10));
		how.setFont(FontManager.getRunescapeSmallFont());
		how.setForeground(MUTED);
		text.add(name);
		text.add(how);
		card.add(text, BorderLayout.CENTER);

		JLabel status = new JLabel(s.done ? "" : s.status, SwingConstants.RIGHT);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(stateColor(s.status));
		card.add(status, BorderLayout.EAST);
		return card;
	}

	private void makeDraggable(JPanel card, int index)
	{
		card.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
		MouseAdapter drag = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				dragFrom = index;
				dragTo = index;
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				if (dragFrom < 0)
				{
					return;
				}
				int y = SwingUtilities.convertPoint(card, e.getPoint(), stepsList).y;
				int to = cards.size() - 1;
				for (int i = 0; i < cards.size(); i++)
				{
					JPanel c = cards.get(i);
					if (y < c.getY() + c.getHeight() / 2)
					{
						to = i;
						break;
					}
				}
				if (to != dragTo)
				{
					dragTo = to;
					markDropTarget();
				}
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				int from = dragFrom;
				int to = dragTo;
				dragFrom = -1;
				dragTo = -1;
				markDropTarget();
				if (from >= 0 && to >= 0 && from != to)
				{
					List<String> order = new ArrayList<>(routeIds);
					String moved = order.remove(from);
					order.add(to, moved);
					onReorder.accept(order);
				}
			}
		};
		// The card's labels sit on top of it, so they need the listener too
		addDragListener(card, drag);
	}

	private static void addDragListener(java.awt.Component c, MouseAdapter drag)
	{
		c.addMouseListener(drag);
		c.addMouseMotionListener(drag);
		if (c instanceof java.awt.Container)
		{
			for (java.awt.Component child : ((java.awt.Container) c).getComponents())
			{
				addDragListener(child, drag);
			}
		}
	}

	// Show where the dragged patch will land with an orange line above that card
	private void markDropTarget()
	{
		for (int i = 0; i < cards.size(); i++)
		{
			JPanel c = cards.get(i);
			boolean target = dragFrom >= 0 && i == dragTo && dragTo != dragFrom;
			c.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(target ? 2 : 0, 0, 0, 0, ORANGE),
				(javax.swing.border.Border) c.getClientProperty("baseBorder")));
		}
		stepsList.repaint();
	}

	private static Color stateColor(String state)
	{
		if (state.startsWith("Ready"))
		{
			return GREEN;
		}
		if (state.startsWith("Dead") || state.startsWith("Diseased"))
		{
			return RED;
		}
		if (state.startsWith("Weeds") || state.startsWith("Empty") || state.startsWith("Compost"))
		{
			return ORANGE;
		}
		return MUTED;
	}

	private static JLabel heading(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		l.setForeground(Color.WHITE);
		l.setBorder(new EmptyBorder(14, 0, 5, 0));
		return l;
	}

	private static JPanel column()
	{
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);
		return p;
	}

	private static JPanel gap(int h)
	{
		JPanel g = new JPanel();
		g.setOpaque(false);
		g.setPreferredSize(new Dimension(1, h));
		g.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
		return g;
	}

	// Wraps long text inside a fixed width instead of pushing things off the panel
	private static String html(String text, int width)
	{
		String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
		return "<html><div style='width:" + width + "px'>" + safe + "</div></html>";
	}

	/** A thin progress bar in the run's colours. */
	private static final class Progress extends JPanel
	{
		private int done;
		private int total = 1;

		Progress()
		{
			setOpaque(false);
			setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 20));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		}

		void set(int done, int total)
		{
			this.done = done;
			this.total = total;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			super.paintComponent(g);
			int y = getHeight() / 2 - 3;
			int w = getWidth();
			g.setColor(ColorScheme.DARKER_GRAY_COLOR);
			g.fillRect(0, y, w, 6);
			g.setColor(done >= total ? GREEN : ORANGE);
			g.fillRect(0, y, w * done / total, 6);
		}
	}

	/** Turn a patch's saved farming state into a short status. */
	public static String statusText(Map<String, Object> patch, long nowSeconds)
	{
		if (patch == null)
		{
			return "Unknown";
		}
		if ("Weeds".equals(patch.get("crop")))
		{
			return "Weeds";
		}
		String state = String.valueOf(patch.get("state"));
		switch (state)
		{
			case "HARVESTABLE":
				return "Ready";
			case "DISEASED":
				return "Diseased";
			case "DEAD":
				return "Dead";
			case "EMPTY":
				return "Empty";
			case "GROWING":
				Object readyAt = patch.get("readyAt");
				if (readyAt != null)
				{
					long left = java.time.Instant.parse((String) readyAt).getEpochSecond() - nowSeconds;
					if (left <= 0)
					{
						return "Ready";
					}
					long mins = (left + 59) / 60;
					return mins >= 60 ? (mins / 60) + "h " + (mins % 60) + "m" : mins + "m";
				}
				return "Growing";
			default:
				return "Unknown";
		}
	}
}
