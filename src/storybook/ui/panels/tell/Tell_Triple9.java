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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import resources.icons.IconUtil;

/**
 * Panel for the Triple 9 Story Structure graph (27 steps / 3 acts in a zigzag path).
 *
 * @author favdb
 */
public class Tell_Triple9 extends Tell_Abstract {

	private static final Color COLOR_ACT_1 = new Color(50, 150, 210);  // Blue
	private static final Color COLOR_ACT_2 = new Color(225, 125, 45);  // Orange
	private static final Color COLOR_ACT_3 = new Color(150, 75, 160);  // Purple

	public Tell_Triple9(TellingPanel frame) {
		super(frame, TellingPanel.TELLTYPE.TRIPLE9);
		setToolTipText("");
	}

	@Override
	public void init() {
		// empty
	}

	/**
	 * Get tooltip text
	 *
	 * @param event
	 * @return
	 */
	@Override
	public String getToolTipText(MouseEvent event) {
		Point p = event.getPoint();
		for (StepNode node : nodes) {
			if (node.shape != null && node.shape.contains(p)) {
				String key = String.format("telling.triple9.bloc%02d", node.id);
				String blocText = I18N.getMsg(key);
				java.awt.Font font = textFontGet();
				Color color = textColorGet();
				String hexColor = String.format("#%06X", (0xFFFFFF & color.getRGB()));
				String style = String.format(
						"font-family: '%s'; font-size: %dpt; color: %s;",
						font.getFamily(),
						font.getSize(),
						hexColor
				);
				return String.format(
						"<html><body style=\"%s\"><b>%s</b></body></html>",
						style,
						blocText
				);
			}
		}
		return super.getToolTipText(event);
	}

	/**
	 * Compute proximity Point from a Step node
	 */
	protected Point calculateOffsetPoint(Point nodeCenter) {
		int offset = IconUtil.getDefSize();
		return new Point(nodeCenter.x + offset, nodeCenter.y + offset);
	}

	/**
	 * Find a Step node of the given Point
	 *
	 * @param p
	 * @return
	 */
	@Override
	protected Object findNodeAt(Point p) {
		for (StepNode node : nodes) {
			if (node.shape != null && node.shape.contains(p)) {
				return node;
			}
		}
		return null;
	}

	/**
	 * paintComponent for Triple9
	 *
	 * @param g
	 */
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		nodes.clear();
		int w = getWidth(), h = getHeight();
		if (w <= 0 || h <= 0) {
			w = 1000;
			h = 600;
		}
		Point[] points = new Point[27];
		points[0] = new Point((int) (w * 0.11), (int) (h * 0.91));
		points[1] = new Point((int) (w * 0.20), (int) (h * 0.90));
		points[2] = new Point((int) (w * 0.30), (int) (h * 0.88));
		points[3] = new Point((int) (w * 0.40), (int) (h * 0.84));
		points[4] = new Point((int) (w * 0.49), (int) (h * 0.81));
		points[5] = new Point((int) (w * 0.59), (int) (h * 0.77));
		points[6] = new Point((int) (w * 0.69), (int) (h * 0.74));
		points[7] = new Point((int) (w * 0.78), (int) (h * 0.71));
		points[8] = new Point((int) (w * 0.87), (int) (h * 0.70));
		points[9] = new Point((int) (w * 0.90), (int) (h * 0.70));
		points[10] = new Point((int) (w * 0.86), (int) (h * 0.67));
		points[11] = new Point((int) (w * 0.77), (int) (h * 0.63));
		points[12] = new Point((int) (w * 0.65), (int) (h * 0.59));
		points[13] = new Point((int) (w * 0.50), (int) (h * 0.54));
		points[14] = new Point((int) (w * 0.36), (int) (h * 0.49));
		points[15] = new Point((int) (w * 0.23), (int) (h * 0.45));
		points[16] = new Point((int) (w * 0.13), (int) (h * 0.42));
		points[17] = new Point((int) (w * 0.09), (int) (h * 0.39));
		points[18] = new Point((int) (w * 0.13), (int) (h * 0.38));
		points[19] = new Point((int) (w * 0.22), (int) (h * 0.37));
		points[20] = new Point((int) (w * 0.32), (int) (h * 0.35));
		points[21] = new Point((int) (w * 0.42), (int) (h * 0.32));
		points[22] = new Point((int) (w * 0.51), (int) (h * 0.28));
		points[23] = new Point((int) (w * 0.61), (int) (h * 0.24));
		points[24] = new Point((int) (w * 0.71), (int) (h * 0.21));
		points[25] = new Point((int) (w * 0.80), (int) (h * 0.18));
		points[26] = new Point((int) (w * 0.89), (int) (h * 0.17));
		// --- 1. Doted lines for acts ---
		g2.setColor(textActColorGet());
		float[] dash = {6.0f, 6.0f};
		g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT,
				BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f));
		int line1Y = (int) (h * 0.69);
		int line2Y = (int) (h * 0.39);
		g2.drawLine((int) (w * 0.02), line1Y, (int) (w * 0.98), line1Y);
		g2.drawLine((int) (w * 0.02), line2Y, (int) (w * 0.98), line2Y);
		// --- 2. Acts titles ---
		g2.setFont(textActFontGet());
		g2.setColor(textActColorGet());
		String t1 = I18N.getMsg("telling.triple9.act1");
		String t2 = I18N.getMsg("telling.triple9.act2");
		String t3 = I18N.getMsg("telling.triple9.act3");
		g2.drawString(t1, (int) (w * 0.02), (int) (h * 0.83));
		g2.drawString(t2, (int) (w * 0.81), (int) (h * 0.54));
		g2.drawString(t3, (int) (w * 0.03), (int) (h * 0.27));
		// --- 3. Draw continus line ---
		g2.setColor(lineColorGet());
		g2.setStroke(lineStrokeGet());
		Path2D path = new Path2D.Double();
		path.moveTo(points[0].x, points[0].y);
		for (int i = 1; i < points.length; i++) {
			path.lineTo(points[i].x, points[i].y);
		}
		g2.draw(path);
		// --- 4. Draw the 27 Step node ---
		for (int i = 0; i < points.length; i++) {
			int stepNum = i + 1;
			String label = String.format(I18N.getMsg("telling.triple9.step%02d"), stepNum);
			StepNode node = new StepNode(stepNum, label, points[i]);
			Color actColor;
			if (stepNum <= 9) {
				actColor = COLOR_ACT_1;
			} else if (stepNum <= 18) {
				actColor = COLOR_ACT_2;
			} else {
				actColor = COLOR_ACT_3;
			}
			node.shape = drawNode(g2, points[i], stepNum, actColor);
			nodes.add(node);
		}
		g2.dispose();
	}

}
