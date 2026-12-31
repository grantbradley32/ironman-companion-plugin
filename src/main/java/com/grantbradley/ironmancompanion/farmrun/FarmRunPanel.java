package com.grantbradley.ironmancompanion.farmrun;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel: start or stop a herb run, see what to bring and the route
 * with each patch's status. It only shows what the plugin hands it; buttons
 * call back into the plugin, which does the work on the game thread.
 */
public class FarmRunPanel extends PluginPanel
{
	private static final Color ORANGE = new Color(255, 152, 31);
	private static final Color GREEN = new Color(0, 200, 83);
	private static final Color RED = new Color(255, 80, 80);
	private static final Color MUTED = new Color(170, 170, 170);

	/** What the panel shows, copied from the run on the game thread. */
	public static final class View
	{
		boolean active;
		int done;
		final List<String[]> needs;   // label, have text, colour key (ok/take/missing/optional)
		final List<String[]> steps;   // patch, travel, status, state key (done/current/todo)

		public View(boolean active, int done, List<String[]> needs, List<String[]> steps)
		{
			this.active = active;
			this.done = done;
			this.needs = needs;
			this.steps = steps;
		}
	}

	private final JButton startButton = new JButton("Start herb run");
	private final JButton skipButton = new JButton("Skip patch");
	private final JLabel status = new JLabel();
	private final JPanel needsList = new JPanel();
	private final JPanel stepsList = new JPanel();

	public FarmRunPanel(Runnable onStartStop, Runnable onSkip)
	{
		setLayout(new BorderLayout());
		setBorder(new EmptyBorder(10, 10, 10, 10));

		JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

		JLabel title = new JLabel("Herb run");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(ORANGE);
		top.add(title);

		status.setForeground(MUTED);
		status.setBorder(new EmptyBorder(2, 0, 8, 0));
		top.add(status);

		JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
		startButton.addActionListener(e -> onStartStop.run());
		skipButton.addActionListener(e -> onSkip.run());
		buttons.add(startButton);
		buttons.add(skipButton);
		top.add(buttons);

		top.add(heading("Bring"));
		needsList.setLayout(new BoxLayout(needsList, BoxLayout.Y_AXIS));
		top.add(needsList);

		top.add(heading("Route"));
		stepsList.setLayout(new BoxLayout(stepsList, BoxLayout.Y_AXIS));
		top.add(stepsList);

		JLabel hint = new JLabel("<html>Pick patches, seeds and teleports in the IronOS settings under \"Farm run: herbs\". "
			+ "Bank items to take are outlined in orange.</html>");
		hint.setForeground(MUTED);
		hint.setBorder(new EmptyBorder(12, 0, 0, 0));
		top.add(hint);

		add(top, BorderLayout.NORTH);
	}

	private static JLabel heading(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		l.setForeground(Color.WHITE);
		l.setBorder(new EmptyBorder(12, 0, 4, 0));
		return l;
	}

	/** Refresh everything. Call on the Swing thread. */
	public void show(View view)
	{
		startButton.setText(view.active ? "Stop run" : "Start herb run");
		skipButton.setEnabled(view.active);
		status.setText(view.active
			? view.done + " of " + view.steps.size() + " patches planted"
			: view.steps.isEmpty() ? "No patches selected in settings" : view.steps.size() + " patches in your route");

		needsList.removeAll();
		for (String[] n : view.needs)
		{
			Color c = "ok".equals(n[2]) ? GREEN : "missing".equals(n[2]) ? RED : "optional".equals(n[2]) ? MUTED : ORANGE;
			needsList.add(row(n[0], n[1], c, false));
		}

		stepsList.removeAll();
		int i = 1;
		for (String[] s : view.steps)
		{
			boolean current = "current".equals(s[3]);
			boolean done = "done".equals(s[3]);
			JPanel box = new JPanel(new BorderLayout());
			box.setBackground(current ? ColorScheme.DARKER_GRAY_HOVER_COLOR : ColorScheme.DARKER_GRAY_COLOR);
			box.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 3, 0, 0, current ? ORANGE : done ? GREEN : ColorScheme.DARKER_GRAY_COLOR),
				new EmptyBorder(5, 7, 5, 7)));
			JLabel name = new JLabel((done ? "✓ " : i + ". ") + s[0]);
			name.setForeground(done ? GREEN : Color.WHITE);
			JLabel how = new JLabel(s[1]);
			how.setForeground(MUTED);
			JLabel state = new JLabel(s[2]);
			state.setForeground(stateColor(s[2]));
			JPanel text = new JPanel(new GridLayout(2, 1));
			text.setOpaque(false);
			text.add(name);
			text.add(how);
			box.add(text, BorderLayout.CENTER);
			box.add(state, BorderLayout.EAST);
			box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
			stepsList.add(box);
			JPanel gap = new JPanel();
			gap.setPreferredSize(new Dimension(1, 4));
			gap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
			stepsList.add(gap);
			i++;
		}
		revalidate();
		repaint();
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
		return MUTED;
	}

	private static JPanel row(String left, String right, Color color, boolean bold)
	{
		JPanel p = new JPanel(new BorderLayout());
		p.setBorder(new EmptyBorder(2, 0, 2, 0));
		JLabel l = new JLabel(left);
		l.setForeground(Color.WHITE);
		JLabel r = new JLabel(right);
		r.setForeground(color);
		p.add(l, BorderLayout.CENTER);
		p.add(r, BorderLayout.EAST);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		return p;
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
