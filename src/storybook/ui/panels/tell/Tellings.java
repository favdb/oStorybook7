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
package storybook.ui.panels.tell;

import java.util.ArrayList;
import java.util.List;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import storybook.project.Project;

/**
 * class to manage the list of Telling
 *
 * @author favdb
 */
public class Tellings {

	private final String TT = "Tellings.";

	private final List<Telling> list = new ArrayList<>();
	private final Project project;

	public Tellings(Project project) {
		this.project = project;
	}

	/**
	 * add the given Telling to the list
	 *
	 * @param p
	 */
	public void add(Telling p) {
		//LOG.trace(TT + "add(p=" + p.toString() + ")");
		if (p.idGet() == -1L) {
			p.idSet(getLast() + 1L);
		}
		list.add((Telling) p);
	}

	/**
	 * get last used Id
	 *
	 * @return
	 */
	public Long getLast() {
		Long n = 0L;
		for (Telling p : list) {
			if (n < p.idGet()) {
				n = p.idGet();
			}
		}
		return n;
	}

	/**
	 * get the list of Telling
	 *
	 * @return
	 */
	public List<Telling> getList() {
		return list;
	}

	/**
	 * Load Tellings from project XML
	 */
	public void load() {
		list.clear();
		NodeList nodes = project.getRootNode().getElementsByTagName("tellings");
		if (nodes.getLength() > 0) {
			NodeList nn = ((Element) nodes.item(0)).getElementsByTagName("telling");
			if (nn.getLength() > 0) {
				for (int i = 0; i < nn.getLength(); i++) {
					list.add(Telling.fromXml(nn.item(i)));
				}
			}
		}
	}

	/**
	 * Get Telling list as a XML String
	 *
	 * @return
	 */
	public String toXml() {
		if (list.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder();
		b.append("<tellings>\n");
		for (Telling p : list) {
			b.append(p.toXml());
		}
		b.append("</tellings>\n");
		return b.toString();
	}

}
