package com.grantbradley.ironmancompanion.farmrun;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Shape;
import javax.inject.Inject;
import net.runelite.api.GameObject;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/** Outlines the herb patch or Portal Nexus you should use, like Quest Helper's object highlight. */
public class FarmRunSceneOverlay extends Overlay
{
	private static final Color OUTLINE = new Color(255, 152, 31);
	private static final Color FILL = new Color(255, 152, 31, 45);

	private FarmRunGuide guide;

	@Inject
	FarmRunSceneOverlay()
	{
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	public void setGuide(FarmRunGuide guide)
	{
		this.guide = guide;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (guide == null)
		{
			return null;
		}
		GameObject patch = guide.target();
		if (patch == null)
		{
			return null;
		}
		Shape box = patch.getClickbox();
		if (box != null)
		{
			graphics.setColor(FILL);
			graphics.fill(box);
			graphics.setColor(OUTLINE);
			graphics.setStroke(new BasicStroke(2));
			graphics.draw(box);
		}
		String name = guide.targetName();
		Point text = patch.getCanvasTextLocation(graphics, name, 120);
		if (text != null)
		{
			OverlayUtil.renderTextLocation(graphics, text, name, OUTLINE);
		}
		return null;
	}
}
