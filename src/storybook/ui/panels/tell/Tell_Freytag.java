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
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * Panel for Freytag's Pyramid graph (5 steps).
 *
 * @author favdb
 */
public class Tell_Freytag extends Tell_Abstract {

	private static final Color NODE_COLOR = new Color(0, 160, 220);

	public Tell_Freytag(TellingPanel frame) {
		super(frame, TellingPanel.TELLTYPE.FREYTAG);
	}

	/**
	 * initialize
	 */
	@Override
	public void init() {
		// empty
	}

	/**
	 * paintComponent fo Freytag's pyramid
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
		Point p1 = new Point((int) (w * 0.25), (int) (h * 0.83));
		Point p2 = new Point((int) (w * 0.38), (int) (h * 0.55));
		Point p3 = new Point((int) (w * 0.50), (int) (h * 0.28));
		Point p4 = new Point((int) (w * 0.62), (int) (h * 0.55));
		Point p5 = new Point((int) (w * 0.75), (int) (h * 0.83));
		Point[] points = {p1, p2, p3, p4, p5};
		// --- 1. Draw pyramid lines ---
		g2.setColor(lineColorGet());
		g2.setStroke(lineStrokeGet());
		Path2D path = new Path2D.Double();
		path.moveTo(p1.x, p1.y);
		for (int i = 1; i < points.length; i++) {
			path.lineTo(points[i].x, points[i].y);
		}
		g2.draw(path);
		// --- 2. Draw Step nodes ---
		for (int i = 0; i < points.length; i++) {
			int stepNum = i + 1;
			String label = I18N.getMsg("telling.freytag.step" + stepNum);
			StepNode node = new StepNode(stepNum, label, points[i]);
			node.shape = drawNode(g2, points[i], stepNum, NODE_COLOR);
			nodes.add(node);
		}
		// --- 3. Draw labels arround pyramide ---
		g2.setColor(textColorGet());
		g2.setFont(textFontGet());
		FontMetrics fm = g2.getFontMetrics();
		for (int i = 0; i < nodes.size(); i++) {
			StepNode node = nodes.get(i);
			int stringWidth = fm.stringWidth(node.label),
					x = node.center.x, y = node.center.y;
			switch (i) {
				case 0:
					x = node.center.x - stringWidth - 12;
					y = node.center.y - 8;
					break;
				case 1:
					x = node.center.x - stringWidth - 12;
					y = node.center.y - 8;
					break;
				case 2:
					x = node.center.x - (stringWidth / 2);
					y = node.center.y - 22;
					break;
				case 3:
					x = node.center.x + 20;
					y = node.center.y - 8;
					break;
				case 4:
					x = node.center.x + 20;
					y = node.center.y - 8;
					break;
			}
			g2.drawString(node.label, x, y);
		}
		g2.dispose();
	}

}
