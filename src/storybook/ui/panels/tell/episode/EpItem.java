/*
 * Copyright (C) 2026 favdb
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
package storybook.ui.panels.tell.episode;

import org.w3c.dom.Node;
import storybook.tools.xml.XmlKey;
import storybook.tools.xml.XmlUtil;

/**
 *
 * @author favdb
 */
public class EpItem {

	private static final String TT = "EpItem.";

	public static EpItem load(Node item) {
		Long id = XmlUtil.getLong(item, XmlKey.XK.ID);
		String txt = XmlUtil.getText(item, "notes");
		return new EpItem(id, txt);
	}

	private Long id;//Strand id
	private String text;

	public EpItem() {
	}

	public EpItem(Long id, String text) {
		this.id = id;
		this.text = text;
	}

	public EpItem(Node node) {
		//LOG.trace(TT + "new from node=" + XmlUtil.nodeToString(node));
		this.id = XmlUtil.getLong(node, XmlKey.XK.ID);
		this.text = node.getTextContent().trim();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	public String toXml() {
		StringBuilder b = new StringBuilder();
		b.append(String.format("      <notes id=\"%d\">", id));
		b.append("<![CDATA[").append(text).append("]]>");
		b.append("</notes>\n");
		return b.toString();
	}

	public String toString() {
		return String.format("%d=\"%s\"", id, text);
	}

}
