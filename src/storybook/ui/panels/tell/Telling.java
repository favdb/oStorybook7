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

import java.awt.Point;
import org.w3c.dom.Node;
import storybook.db.abs.AbstractEntity;
import storybook.db.book.Book;
import storybook.tools.xml.XmlKey.XK;
import storybook.tools.xml.XmlUtil;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.tell.TellingPanel.TELLTYPE;

/**
 * datas for the telling entity
 *
 * @author favdb
 */
public class Telling implements Comparable {

	private TELLTYPE tellType;
	private Book.TYPE entityType;
	private Long id = -1L, entityId = -1L;

	private String name;
	private Point point = new Point(0, 0);

	public Telling(TELLTYPE type, AbstractEntity entity, Point point) {
		this.id = -1L;//todo find an ID to set
		this.tellType = type;
		this.entityType = entity.getObjType();
		this.entityId = entity.getId();
		this.name = entity.getName();
		this.point = point;
	}

	private Telling() {
		//empty object
	}

	/**
	 * get the ID
	 *
	 * @return
	 */
	public Long idGet() {
		return this.id;
	}

	/**
	 * Set the ID
	 *
	 * @param id
	 */
	public void idSet(Long id) {
		this.id = id;
	}

	/**
	 * Get the name
	 *
	 * @return
	 */
	public String nameGet() {
		return this.name;
	}

	/**
	 * Set the name
	 *
	 * @param name
	 */
	public void nameSet(String name) {
		this.name = name;
	}

	/**
	 * get the TELLTYPE
	 *
	 * @return
	 */
	public TELLTYPE typeGet() {
		return this.tellType;
	}

	/**
	 * Set the TELLTYPE
	 *
	 * @param tellType
	 */
	public void tellTypeSet(TELLTYPE tellType) {
		this.tellType = tellType;
	}

	public void tellTypeSet(String value) {
		for (TELLTYPE t : TELLTYPE.values()) {
			if (t.toString().equals(value)) {
				this.tellType = t;
				break;
			}
		}
	}

	/**
	 * Get the entity type
	 *
	 * @return
	 */
	public Book.TYPE entityTypeGet() {
		return entityType;
	}

	/**
	 * Set the entity type
	 *
	 * @param value
	 */
	public void entityTypeSet(Book.TYPE value) {
		this.entityType = value;
	}

	public void entityTypeSet(String value) {
		for (Book.TYPE t : Book.TYPE.values()) {
			if (t.toString().equals(value)) {
				entityType = t;
			}
		}
	}

	/**
	 * Get the entity ID
	 *
	 * @return
	 */
	public Long entityIdGet() {
		return entityId;
	}

	/**
	 * Set the entity ID
	 *
	 * @param value
	 */
	public void entityIdSet(Long value) {
		this.entityId = value;
	}

	/**
	 * Set the Point location
	 *
	 * @param value
	 */
	public void pointSet(Point value) {
		this.point = value;
	}

	public void pointSet(String value) {
		if (value == null || value.trim().isEmpty()) {
			this.point = new Point(0, 0);
			return;
		}
		// format "x,y" or "java.awt.Point[x=...,y=...]"
		String cleaned = value.replaceAll("[^0-9,-]", "");
		String[] parts = cleaned.split(",");
		if (parts.length == 2) {
			try {
				int x = Integer.parseInt(parts[0].trim());
				int y = Integer.parseInt(parts[1].trim());
				this.point = new Point(x, y);
			} catch (NumberFormatException e) {
				this.point = new Point(0, 0);
			}
		}
	}

	/**
	 * Get the Point location
	 *
	 * @return
	 */
	public Point pointGet() {
		return this.point;
	}

	/**
	 * Get the Point location as a String
	 *
	 * @return
	 */
	public String pointToString() {
		return point.x + "," + point.y;
	}

	/**
	 * Get the AbstractEntity
	 *
	 * @param mainFrame
	 *
	 * @return
	 */
	public AbstractEntity entityGet(MainFrame mainFrame) {
		return mainFrame.project.get(entityType, entityId);
	}

	/**
	 * Set the AbstractEntity
	 *
	 * @param mainFrame
	 *
	 * @return
	 */
	public void entitySet(AbstractEntity entity) {
		entityTypeSet(entity.getObjType());
		entityIdSet(entity.getId());
	}

	/**
	 * compare two Telling
	 *
	 * @param o
	 * @return
	 */
	@Override
	public int compareTo(Object o) {
		if (!(o instanceof Telling)) {
			return 0;
		}
		Telling fo = (Telling) o;
		if (this.point.y != fo.point.y) {
			return Integer.compare(this.point.y, fo.point.y);
		}
		if (this.point.x != fo.point.x) {
			return Integer.compare(this.point.x, fo.point.x);
		}
		return Integer.compare(this.entityType.ordinal(), fo.entityType.ordinal());
	}

	/**
	 * Get a String from Telling data
	 *
	 * @return
	 */
	@Override
	public String toString() {
		return "id=" + id.toString()
				+ ", name='" + name + "'"
				+ ", tellType=" + tellType.toString()
				+ ", entityType=" + entityType.toString()
				+ ", entityId=" + entityId.toString()
				+ ", point=" + point.toString();
	}

	/**
	 * get the XML node String
	 *
	 * @return
	 */
	public String toXml() {
		StringBuilder b = new StringBuilder("   <telling ");
		b.append(XmlUtil.setAttribute(0, XK.ID, id));
		b.append(XmlUtil.setAttribute(0, XK.NAME, name));
		b.append(XmlUtil.setAttribute(0, XK.TYPE, tellType.toString()));
		b.append(XmlUtil.setAttribute(0, XK.CATEGORY, entityType.toString()));
		b.append(XmlUtil.setAttribute(0, XK.KEY, entityId));
		b.append(XmlUtil.setAttribute(0, XK.POINT, pointToString()));
		b.append(" />\n");
		return b.toString();
	}

	/**
	 * get a Telling object from the given XML node
	 *
	 * @param node
	 * @return
	 */
	public static Telling fromXml(Node node) {
		Telling p = new Telling();
		p.idSet(XmlUtil.getLong(node, XK.ID));
		p.nameSet(XmlUtil.getString(node, XK.NAME));
		p.tellTypeSet(XmlUtil.getString(node, XK.TYPE));
		p.entityTypeSet(XmlUtil.getString(node, XK.CATEGORY));
		p.entityIdSet(XmlUtil.getLong(node, XK.KEY));
		p.pointSet(XmlUtil.getString(node, XK.POINT));
		return p;
	}

}
