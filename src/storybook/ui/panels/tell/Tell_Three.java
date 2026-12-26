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
import java.awt.geom.Path2D;

/**
 * Panel for the 3-Act Structure graph (7 key points).
 *
 * @author favdb
 */
public class Tell_Three extends Tell_Abstract {

	private static final Color NODE_COLOR = new Color(0, 160, 220); // Bleu des points
	private static final Color ACT_LINE_COLOR = Color.RED;

	public Tell_Three(TellingPanel frame) {
		super(frame, TellingPanel.TELLTYPE.THREE);
	}

	/**
	 * initialize
	 */
	@Override
	public void init() {
		// empty
	}

	/**
	 * paintComponent for 3acts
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
		int w = getWidth(), h = getHeight();
		if (w <= 0 || h <= 0) {
			w = 1000;
			h = 600;
		}
		//location for the 7 Step nodes
		Point p1 = new Point((int) (w * 0.04), (int) (h * 0.74));
		Point p2 = new Point((int) (w * 0.16), (int) (h * 0.56));
		Point p3 = new Point((int) (w * 0.28), (int) (h * 0.69));
		Point p4 = new Point((int) (w * 0.46), (int) (h * 0.48));
		Point p5 = new Point((int) (w * 0.62), (int) (h * 0.61));
		Point p6 = new Point((int) (w * 0.79), (int) (h * 0.34));
		Point p7 = new Point((int) (w * 0.95), (int) (h * 0.64));
		Point[] points = {p1, p2, p3, p4, p5, p6, p7};
		// --- 1. Draw vertical lines for acts ---
		g2.setColor(ACT_LINE_COLOR);
		float[] dash = {6.0f, 6.0f};
		g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f));
		int act1X = p3.x, act2X = p5.x;
		g2.drawLine(act1X, (int) (h * 0.15), act1X, (int) (h * 0.90));
		g2.drawLine(act2X, (int) (h * 0.15), act2X, (int) (h * 0.90));
		// Titles fo acts
		g2.setFont(textActFontGet());
		FontMetrics fmAct = g2.getFontMetrics();
		String t1 = I18N.getMsg("telling.act1");
		g2.drawString(t1, (act1X / 2) - (fmAct.stringWidth(t1) / 2), (int) (h * 0.17));
		String t2 = I18N.getMsg("telling.act2");
		g2.drawString(t2, act1X + ((act2X - act1X) / 2) - (fmAct.stringWidth(t2) / 2), (int) (h * 0.17));
		String t3 = I18N.getMsg("telling.act3");
		g2.drawString(t3, act2X + ((w - act2X) / 2) - (fmAct.stringWidth(t3) / 2), (int) (h * 0.17));
		// --- 2. Draw the curve ---
		g2.setColor(lineColorGet());
		g2.setStroke(lineStrokeGet());
		Path2D path = new Path2D.Double();
		path.moveTo(p1.x, p1.y);
		path.curveTo((p1.x + p2.x) / 2.0, p1.y - 40, (p1.x + p2.x) / 2.0, p2.y - 20, p2.x, p2.y);
		path.curveTo((p2.x + p3.x) / 2.0, p2.y + 20, (p2.x + p3.x) / 2.0, p3.y + 20, p3.x, p3.y);
		path.curveTo((p3.x + p4.x) / 2.0, p3.y - 30, (p3.x + p4.x) / 2.0, p4.y - 20, p4.x, p4.y);
		path.curveTo((p4.x + p5.x) / 2.0, p4.y + 20, (p4.x + p5.x) / 2.0, p5.y + 20, p5.x, p5.y);
		path.curveTo((p5.x + p6.x) / 2.0, p5.y - 40, (p5.x + p6.x) / 2.0, p6.y - 30, p6.x, p6.y);
		path.curveTo((p6.x + p7.x) / 2.0, p6.y + 40, (p6.x + p7.x) / 2.0, p7.y + 20, p7.x, p7.y);
		g2.draw(path);
		// --- 3. Draw Step nodes ---
		for (int i = 0; i < points.length; i++) {
			int stepNum = i + 1;
			String label = I18N.getMsg("telling.three.step" + stepNum);
			StepNode node = new StepNode(stepNum, label, points[i]);
			node.shape = drawNode(g2, points[i], stepNum, NODE_COLOR);
			nodes.add(node);
		}
		// --- 4. Draw labels ---
		g2.setColor(textColorGet());
		g2.setFont(textFontGet());
		FontMetrics fm = g2.getFontMetrics();
		int[] yOffsets = {-22, -25, 32, -25, 32, -25, 32};
		for (int i = 0; i < nodes.size(); i++) {
			StepNode node = nodes.get(i);
			int stringWidth = fm.stringWidth(node.label);
			int x = node.center.x - (stringWidth / 2);
			int y = node.center.y + yOffsets[i];
			if (i == 0) {
				x = node.center.x + 20;
			}
			g2.drawString(node.label, x, y);
		}
		g2.dispose();
	}

}
