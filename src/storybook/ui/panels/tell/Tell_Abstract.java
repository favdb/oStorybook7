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

import api.mig.swing.MigLayout;
import i18n.I18N;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.event.MouseInputAdapter;
import resources.icons.IconUtil;
import storybook.db.EntityUtil;
import storybook.db.abs.AbstractEntity;
import storybook.db.book.Book;
import storybook.tools.swing.ColorUtil;
import storybook.tools.swing.FontUtil;
import storybook.tools.swing.LaF;
import storybook.tools.swing.js.JSMenuScroller;
import storybook.ui.MIG;
import storybook.ui.panels.AbstractPanel;
import storybook.ui.panels.tell.TellingPanel.TELLTYPE;

/**
 * abstract for the telling graphics
 *
 * @author favdb
 */
public abstract class Tell_Abstract extends AbstractPanel {

	private static final String TT = "Tell_Abstract.";

	public final TellingPanel tellPanel;
	private Point memoPoint;
	private final TELLTYPE tellType;

	public static class StepNode {

		public final int id;
		public final String label;
		public final Point center;
		public Shape shape;

		public StepNode(int id, String label, Point center) {
			this.id = id;
			this.label = label;
			this.center = center;
		}
	}

	public final List<StepNode> nodes = new ArrayList<>();

	public List<StepNode> getNodes() {
		return nodes;
	}

	public Tell_Abstract(TellingPanel frame, TELLTYPE tellType) {
		super(frame.getMainFrame());
		this.tellPanel = frame;
		this.tellType = tellType;
		initAll();
	}

	/**
	 * initialize the UI
	 */
	@Override
	public void initUi() {
		setLayout(new MigLayout(MIG.get(MIG.FILL)));
		if (!LaF.isDark()) {
			setBackground(Color.white);
		}
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
					// Mémorisation exacte du point du double-clic
					memoPoint = e.getPoint();
					showContextMenu(e.getX(), e.getY());
				}
			}
		});
		refresh();
	}

	/**
	 * Show contextual menu for creation at the given coordinates
	 */
	private void showContextMenu(int x, int y) {
		//LOG.trace(TT + "showContextMenu(x=" + x + ", y=" + y + ")");
		JPopupMenu popup = new JPopupMenu();
		popup.add(entityMenuBuild(Book.TYPE.IDEA));
		popup.add(entityMenuBuild(Book.TYPE.CHAPTER));
		popup.add(entityMenuBuild(Book.TYPE.SCENE));
		popup.show(this, x, y);
	}

	/**
	 * Build sub-menu for each entity type (menu items for create and for existing
	 * entities)
	 */
	private JMenu entityMenuBuild(Book.TYPE type) {
		JMenu menu = new JMenu(I18N.getMsg(type.toString()));
		JSMenuScroller.setScrollerFor(menu, 15, 200, 0, 0);
		JMenuItem itemNew = new JMenuItem(I18N.getMsg(type.toString().toLowerCase() + ".new"));
		itemNew.addActionListener(e -> entityTellingNew(type));
		menu.add(itemNew);
		menu.addSeparator();
		List<AbstractEntity> entities = mainFrame.project.getList(type);
		if (entities != null && !entities.isEmpty()) {
			for (AbstractEntity entity : entities) {
				if (!tellingCheckFor(entity)) {
					JMenuItem itemEntity = new JMenuItem(entity.getName());
					itemEntity.addActionListener(e -> entityExistingAdd(entity));
					menu.add(itemEntity);
				}
			}
		} else {
			JMenuItem emptyItem = new JMenuItem(I18N.getMsg("none"));
			emptyItem.setEnabled(false);
			menu.add(emptyItem);
		}

		return menu;
	}

	/**
	 * Check if the given entity has an existing Telling
	 *
	 * @param entity
	 * @return
	 */
	private boolean tellingCheckFor(AbstractEntity entity) {
		for (Telling t : tellPanel.tellings.getList()) {
			if (t.entityGet(mainFrame).equals(entity)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Associate an existing entity to the memorized point in a Telling
	 */
	private void entityExistingAdd(AbstractEntity entity) {
		//LOG.trace(TT + "addExistingEntityTelling(entity=" + entity.toString() + ")");
		if (memoPoint != null) {
			Telling newTelling = new Telling(tellType, entity, memoPoint);
			act_create(newTelling);
			mainFrame.setUpdated();
			refresh();
		}
	}

	/**
	 * Create a new entity then associate the Telling with the memo point
	 */
	private void entityTellingNew(Book.TYPE type) {
		//LOG.trace(TT + "createNewEntityAndTelling(type=" + type.toString() + ")");
		AbstractEntity entity = EntityUtil.createNewEntity(type);
		boolean zz = mainFrame.showEditorAsDialog(entity);
		if (zz == true) {
			if (memoPoint != null) {
				Telling newTelling = new Telling(tellType, entity, memoPoint);
				act_create(newTelling);
				mainFrame.setUpdated();
				refresh();
			}
		}
	}

	/**
	 * refresh the panel
	 */
	@Override
	public void refresh() {
		//LOG.trace(TT + "refresh()");
		removeAll();
		drawTellings();
		add(new JLabel(" "), MIG.posToString(1024, 768));
		revalidate();
		repaint();
	}

	/**
	 * Get Font for act text
	 *
	 * @return
	 */
	public Font textActFontGet() {
		return FontUtil.getBold().deriveFont(22.0f);
	}

	/**
	 * Get Color for act text
	 *
	 * @return
	 */
	public Color textActColorGet() {
		return new Color(225, 0, 0);//Color.RED
	}

	/**
	 * Get Color to draw lines
	 *
	 * @return
	 */
	public Color lineColorGet() {
		return new Color(225, 75, 35);
	}

	/**
	 * Get stroke to draw lines
	 *
	 * @return
	 */
	public BasicStroke lineStrokeGet() {
		return new BasicStroke(20.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	}

	/**
	 * Get Color to draw text
	 *
	 * @return
	 */
	public Color textColorGet() {
		return ColorUtil.darker(Color.green, 0.25);
	}

	/**
	 * Get Font to draw text
	 *
	 * @return
	 */
	public Font textFontGet() {
		return FontUtil.getBold().deriveFont(22.0f);
	}

	/**
	 * Draw all Tellings for the current TELLTYPE.
	 */
	public void drawTellings() {
		for (Telling v : tellPanel.tellings.getList()) {
			if (v.typeGet() == tellType) {
				drawTelling(v);
			}
		}
	}

	/**
	 * Draw a TellingCell to the Telling coordinates.
	 *
	 * @param fr : the Telling to show
	 */
	public void drawTelling(Telling fr) {
		if (fr == null || fr.pointGet() == null) {
			return;
		}
		TellingCell cell = new TellingCell(tellPanel, fr);
		makeDraggable(cell, fr);
		Point pt = fr.pointGet();
		int x = pt.x;
		int y = pt.y;
		add(cell, MIG.posToString(x, y));
	}

	/**
	 * Draw a standard marker for a step node.
	 *
	 * @param g2 graphic context
	 * @param pt central point of the marker
	 * @param num step number to draw
	 * @param fillColor background color of the marker
	 * @return the created Shape (Ellipse2D)
	 */
	protected Shape drawNode(Graphics2D g2, Point pt, int num, Color fillColor) {
		int nodeSize = (int) (IconUtil.getDefSize() * 1.25);
		int radius = nodeSize / 2;
		Shape shape = new Ellipse2D.Double(
				pt.x - radius,
				pt.y - radius,
				nodeSize,
				nodeSize
		);
		// 1. background of the marker
		g2.setColor(fillColor);
		g2.fill(shape);
		// 2. Border of the marker
		g2.setColor(Color.WHITE);
		g2.setStroke(new BasicStroke(1.5f));
		g2.draw(shape);
		// 3. Centered number
		g2.setColor(Color.WHITE);
		g2.setFont(FontUtil.getBold().deriveFont(16.0f));
		FontMetrics fm = g2.getFontMetrics();
		String text = String.valueOf(num);
		int textX = pt.x - (fm.stringWidth(text) / 2);
		int textY = pt.y + (fm.getAscent() / 2) - 2;
		g2.drawString(text, textX, textY);
		return shape;
	}

	/**
	 * Search if the given Point is around a node in sub-class (Tell_Vogler, Tell_Triple9,
	 * etc.).
	 *
	 * @param p
	 * @return the StepNode object or null if empty zone
	 */
	protected Object findNodeAt(Point p) {
		return null;
	}

	@Override
	public void modelPropertyChange(PropertyChangeEvent evt) {
		// not used
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		// not used
	}

	/**
	 * Make a cell draggable with mouse and manage contextual menu.
	 *
	 * @param cell : the TellingCell to drag
	 * @param telling : the Telling model to update
	 */
	protected void makeDraggable(final TellingCell cell, final Telling telling) {
		MouseInputAdapter adapter = new MouseInputAdapter() {
			private Point dragOffset;
			private Point pressPoint;
			private boolean isDragging;

			@Override
			public void mousePressed(MouseEvent e) {
				if (SwingUtilities.isLeftMouseButton(e)) {
					dragOffset = e.getPoint();
					pressPoint = e.getPoint();
					isDragging = false;
				} else if (e.isPopupTrigger()) {
					showCellContextMenu(e, cell, telling);
				}
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (dragOffset == null || !SwingUtilities.isLeftMouseButton(e)) {
					return;
				}
				if (!isDragging && pressPoint != null) {
					if (pressPoint.distance(e.getPoint()) > 5) {
						isDragging = true;
					}
				}
				if (isDragging) {
					Point parentPt = SwingUtilities.convertPoint(cell, e.getPoint(), Tell_Abstract.this);
					int newX = Math.max(0, parentPt.x - dragOffset.x);
					int newY = Math.max(0, parentPt.y - dragOffset.y);
					telling.pointSet(new Point(newX, newY));
					mainFrame.setUpdated();
					MigLayout layout = (MigLayout) getLayout();
					layout.setComponentConstraints(cell, MIG.posToString(newX, newY));
					revalidate();
					repaint();
				}
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (e.isPopupTrigger()) {
					showCellContextMenu(e, cell, telling);
					return;
				}

				if (SwingUtilities.isLeftMouseButton(e)) {
					if (isDragging) {
						e.consume();
					} else {
						if (cell.getEntity() != null) {
							mainFrame.showEditorAsDialog(cell.getEntity());
						}
					}
				}
				dragOffset = null;
				pressPoint = null;
				isDragging = false;
			}
		};
		cell.addMouseListener(adapter);
		cell.addMouseMotionListener(adapter);
	}

	/**
	 * Show contextual menu to delete a Telling
	 */
	private void showCellContextMenu(MouseEvent e, TellingCell cell, Telling telling) {
		JPopupMenu popup = new JPopupMenu();
		JMenuItem itemDelete = new JMenuItem(I18N.getMsg("delete"));
		itemDelete.addActionListener(evt -> {
			act_delete(telling);
			refresh();
		});
		popup.add(itemDelete);
		popup.show(cell, e.getX(), e.getY());
	}

	// *****************************************
	// **** actions (create, update, delete)  **
	// *****************************************
	public void act_create(Telling newTelling) {
		//LOG.trace(TT + "act_create(newTelling=" + newTelling.toString() + ")");
		newTelling.idSet(mainFrame.project.tellings.getLast() + 1);
		mainFrame.project.tellings.add(newTelling);
		mainFrame.setUpdated();
	}

	public void act_update(Telling newTelling) {
		//nothing act_update is direct
	}

	public synchronized void act_delete(Telling entity) {
		//LOG.trace(TT + "act_delete(entity=" + entity.toString() + ")");
		mainFrame.project.tellings.getList().remove(entity);
		mainFrame.setUpdated();
	}

}
