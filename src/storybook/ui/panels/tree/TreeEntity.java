/*
Storybook: Scene-based software for novelists and authors.
Copyright (C) 2008 - 2012 Martin Mustun

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package storybook.ui.panels.tree;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import javax.swing.JTree;
import javax.swing.tree.TreeNode;

/**
 * class for the tree
 *
 * @author jean
 *
 */
@SuppressWarnings("serial")
public class TreeEntity extends JTree {

	public TreeEntity(TreeNode arg0) {
		super(arg0);
	}

	Insets autoscrollInsets = new Insets(20, 20, 20, 20);

	/**
	 * automatic scroll to the given location
	 *
	 * @param cursorLocation
	 */
	public void autoscroll(Point cursorLocation) {
		Insets insets = getAutoscrollInsets();
		Rectangle outer = getVisibleRect();
		Rectangle inner = new Rectangle(outer.x + insets.left, outer.y + insets.top,
				outer.width - (insets.left + insets.right), outer.height - (insets.top + insets.bottom));
		if (!inner.contains(cursorLocation)) {
			Rectangle scrollRect = new Rectangle(cursorLocation.x - insets.left, cursorLocation.y - insets.top,
					insets.left + insets.right, insets.top + insets.bottom);
			scrollRectToVisible(scrollRect);
		}
	}

	/**
	 * get the scroll insets
	 *
	 * @return
	 */
	public Insets getAutoscrollInsets() {
		return autoscrollInsets;
	}

	private Rectangle lineRect;

	public void setLineRect(Rectangle rect) {
		this.lineRect = rect;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (lineRect != null) {
			g.setColor(Color.RED);
			g.fillRect(lineRect.x, lineRect.y, lineRect.width, 3);
		}
	}
}
