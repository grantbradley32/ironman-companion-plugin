package com.grantbradley.ironmancompanion.farmrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Outlines the destination to click in the Portal Nexus menu. */
public class FarmRunWidgetOverlay extends Overlay
{
	private static final Color OUTLINE = new Color(255, 152, 31);
	private static final Color FILL = new Color(255, 152, 31, 50);

	private FarmRunGuide guide;

	@Inject
	FarmRunWidgetOverlay()
	{
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	public void setGuide(FarmRunGuide guide)
	{
		this.guide = guide;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Widget entry = guide == null ? null : guide.nexusEntry();
		if (entry == null || entry.isHidden())
		{
			return null;
		}
		Rectangle b = FarmRunGuide.rowBounds(entry);
		if (b == null || b.width <= 0)
		{
			return null;
		}
		graphics.setColor(FILL);
		graphics.fill(b);
		graphics.setColor(OUTLINE);
		graphics.setStroke(new BasicStroke(2));
		graphics.draw(b);
		return null;
	}
}
