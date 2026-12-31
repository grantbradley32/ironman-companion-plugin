package com.grantbradley.ironmancompanion.farmrun;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/**
 * Outlines bank items you still need to take (orange), fills the item to use
 * right now (orange), and outlines the rest of your run kit (green).
 */
public class FarmRunItemOverlay extends WidgetItemOverlay
{
	private static final Color TAKE = new Color(255, 152, 31);
	private static final Color PACKED = new Color(0, 200, 83, 160);
	private static final Color CLICK_FILL = new Color(255, 152, 31, 70);

	private final ItemManager itemManager;
	private FarmRun run;
	private FarmRunGuide guide;

	@Inject
	FarmRunItemOverlay(ItemManager itemManager)
	{
		this.itemManager = itemManager;
		showOnBank();
		showOnInventory();
		showOnEquipment();
	}

	public void setGuide(FarmRunGuide guide)
	{
		this.guide = guide;
	}

	public void setRun(FarmRun run)
	{
		this.run = run;
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		if (run == null || !run.isActive())
		{
			return;
		}
		String name = itemManager.getItemComposition(itemManager.canonicalize(itemId)).getName();
		boolean inBank = widgetItem.getWidget().getId() >>> 16 == FarmRunOverlay.BANK_GROUP;
		Color color;
		if (inBank)
		{
			if (!run.stillNeeded(name))
			{
				return;
			}
			color = TAKE;
		}
		else if (guide != null && guide.shouldClick(name))
		{
			// The item to use right now: filled and outlined, like Quest Helper
			Rectangle b = widgetItem.getCanvasBounds();
			graphics.setColor(CLICK_FILL);
			graphics.fillRect(b.x, b.y, b.width, b.height);
			graphics.setColor(TAKE);
			graphics.drawRect(b.x, b.y, b.width - 1, b.height - 1);
			graphics.drawRect(b.x + 1, b.y + 1, b.width - 3, b.height - 3);
			return;
		}
		else
		{
			if (!run.onList(name))
			{
				return;
			}
			color = PACKED;
		}
		Rectangle b = widgetItem.getCanvasBounds();
		graphics.setColor(color);
		graphics.drawRect(b.x, b.y, b.width - 1, b.height - 1);
		graphics.drawRect(b.x + 1, b.y + 1, b.width - 3, b.height - 3);
	}
}
