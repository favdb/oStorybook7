/*
 * Copyright (C) 2023 favdb
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */
package storybook.ui.panels.tell;

import i18n.I18N;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/**
 * Panel for Vogler's Hero's Journey graph (12 steps / 3 acts in a circular path).
 *
 * @author favdb
 */
public class Tell_Vogler extends Tell_Abstract {

	private static final Color NODE_COLOR = new Color(0, 160, 220);

	public Tell_Vogler(TellingPanel frame) {
		super(frame, TellingPanel.TELLTYPE.VOGLER);
	}

	@Override
	public void init() {
		// empty
	}

	/**
	 * Compute a proximity Point from a Step, not recovered
	 */
	protected Point calculateOffsetPoint(Point nodeCenter) {
		int offset = 25; // Décalage en pixels
		return new Point(nodeCenter.x + offset, nodeCenter.y + offset);
	}

	/**
	 * Search if a Point is in a Step node.
	 *
	 * @param p the Point
	 * @return StepNode object or null if the zone is empty
	 */
	protected Object findNodeAt(Point p) {
		return null;
	}

	/**
	 * paintComponent for Vogler
	 *
	 * @param g
	 */
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		nodes.clear();
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			w = 1000;
			h = 600;
		}
		int centerX = w / 2;
		int centerY = h / 2;
		int radius = Math.min(w, h) / 2 - 80;
		if (radius < 100) {
			radius = 100;
		}
		// --- 1. Draw main circle ---
		g2.setColor(lineColorGet());
		g2.setStroke(lineStrokeGet());
		g2.draw(new Ellipse2D.Double(centerX - radius, centerY - radius, radius * 2, radius * 2));

		// --- 2. Draw the 3 doted lines (acts limits) ---
		g2.setColor(textActColorGet());
		float[] dash = {6.0f, 6.0f};
		g2.setStroke(new BasicStroke(1.5f,
				BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f));
		double angleTop = Math.toRadians(-90);
		g2.drawLine(centerX, centerY,
				(int) (centerX + radius * Math.cos(angleTop)),
				(int) (centerY + radius * Math.sin(angleTop)));
		double angleRight = Math.toRadians(30);
		g2.drawLine(centerX, centerY,
				(int) (centerX + radius * Math.cos(angleRight)),
				(int) (centerY + radius * Math.sin(angleRight)));
		double angleLeft = Math.toRadians(150);
		g2.drawLine(centerX, centerY,
				(int) (centerX + radius * Math.cos(angleLeft)),
				(int) (centerY + radius * Math.sin(angleLeft)));
		// --- 3. Acts title ---
		g2.setFont(textActFontGet());
		g2.setColor(textActColorGet());
		String act1 = I18N.getMsg("telling.act1");
		String act2 = I18N.getMsg("telling.act2");
		String act3 = I18N.getMsg("telling.act3");
		int actOffset = radius / 3;
		g2.drawString(act1, centerX + (actOffset / 2), centerY - (actOffset / 2));
		g2.drawString(act2, centerX - (actOffset / 2), centerY + actOffset);
		g2.drawString(act3, centerX - actOffset, centerY - (actOffset / 2));
		// --- 4. Location, marker and labels ---
		for (int i = 0; i < 12; i++) {
			int stepNum = i + 1;
			double angleDeg = -75 + (i * 30.0);
			double angleRad = Math.toRadians(angleDeg);
			int x = (int) (centerX + radius * Math.cos(angleRad));
			int y = (int) (centerY + radius * Math.sin(angleRad));
			Point p = new Point(x, y);
			String label = I18N.getMsg(String.format("telling.vogler.step%02d", stepNum));
			StepNode node = new StepNode(stepNum, label, p);
			node.shape = drawNode(g2, p, stepNum, NODE_COLOR);
			nodes.add(node);
			g2.setFont(textFontGet());
			g2.setColor(textColorGet());
			FontMetrics fm = g2.getFontMetrics();
			int lineHeight = fm.getHeight();
			if (label != null && !label.isEmpty()) {
				String[] lines = label.split("\n");
				int margin = 32;
				for (int lineIdx = 0; lineIdx < lines.length; lineIdx++) {
					String line = lines[lineIdx];
					int stringWidth = fm.stringWidth(line), textX, textY;

					if (stepNum == 12) {
						textX = x - (stringWidth / 2);
						textY = y - margin - ((lines.length - 1 - lineIdx) * lineHeight);
					} else if (stepNum == 6) {
						textX = x - (stringWidth / 2);
						textY = y + margin + (lineIdx * lineHeight) + fm.getAscent();
					} else if (stepNum < 6) {
						textX = x + margin;
						int totalHeight = lines.length * lineHeight;
						int startY = y - (totalHeight / 2) + fm.getAscent();
						textY = startY + (lineIdx * lineHeight);
					} else {
						textX = x - margin - stringWidth;
						int totalHeight = lines.length * lineHeight;
						int startY = y - (totalHeight / 2) + fm.getAscent();
						textY = startY + (lineIdx * lineHeight);
					}
					g2.drawString(line, textX, textY);
				}
			}
		}
		g2.dispose();
	}

}
