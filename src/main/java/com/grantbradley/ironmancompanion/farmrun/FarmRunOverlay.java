package com.grantbradley.ironmancompanion.farmrun;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/** The on-screen box: which patch is next and how to get there, plus what's missing while banking. */
public class FarmRunOverlay extends OverlayPanel
{
	private static final Color ORANGE = new Color(255, 152, 31);
	private static final Color GREEN = new Color(0, 200, 83);
	private static final Color RED = new Color(255, 80, 80);
	// The bank interface's group id
	static final int BANK_GROUP = 12;

	private final Client client;
	private FarmRun run;
	private FarmRunGuide guide;

	@Inject
	FarmRunOverlay(Client client)
	{
		this.client = client;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	public void setRun(FarmRun run)
	{
		this.run = run;
	}

	public void setGuide(FarmRunGuide guide)
	{
		this.guide = guide;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (run == null || !run.isActive())
		{
			return null;
		}
		FarmRun.Step step = run.current();
		if (step == null)
		{
			return null;
		}
		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Herb run " + (run.doneCount() + 1) + " of " + run.steps().size())
			.color(ORANGE)
			.build());
		panelComponent.getChildren().add(LineComponent.builder().left("Patch:").right(step.patch.label).build());
		String doNow = guide != null && guide.instruction() != null ? guide.instruction() : step.travel.how();
		panelComponent.getChildren().add(LineComponent.builder().left(doNow).leftColor(Color.YELLOW).build());

		// While the bank is open, list what's still missing from your inventory
		boolean bankOpen = client.getWidget(BANK_GROUP, 0) != null && !client.getWidget(BANK_GROUP, 0).isHidden();
		if (bankOpen)
		{
			boolean any = false;
			for (FarmRun.Need n : run.needs())
			{
				if (n.satisfied() || n.req.optional)
				{
					continue;
				}
				if (!any)
				{
					panelComponent.getChildren().add(LineComponent.builder().left("Take from bank:").leftColor(ORANGE).build());
					any = true;
				}
				int short_ = n.req.quantity - n.carried;
				panelComponent.getChildren().add(LineComponent.builder()
					.left(n.req.label)
					.right(n.available() ? "x" + short_ : "missing")
					.rightColor(n.available() ? Color.WHITE : RED)
					.build());
			}
			if (!any)
			{
				panelComponent.getChildren().add(LineComponent.builder().left("Everything packed").leftColor(GREEN).build());
			}
		}
		return super.render(graphics);
	}
}
