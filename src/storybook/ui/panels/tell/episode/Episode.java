/*
 * Copyright (C) 2022 favdb
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package storybook.ui.panels.tell.episode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import storybook.db.abs.AbstractEntity;
import static storybook.db.abs.AbstractEntity.fromXmlBeg;
import storybook.db.book.Book;
import storybook.db.chapter.Chapter;
import storybook.db.scene.Scene;
import storybook.db.strand.Strand;
import storybook.tools.html.Html;
import storybook.tools.xml.XmlKey.XK;
import storybook.tools.xml.XmlUtil;
import storybook.ui.frames.MainFrame;

/**
 * data for one episode
 *
 * @author favdb
 */
public class Episode extends AbstractEntity {

	private static final String TT = "Episode.";

	private Integer number = -1;
	private Scene scene = null;
	private Chapter chapter = null;
	private Long chapter_id = -1L;
	private Long scene_id = -1L;
	private List<EpItem> items = new ArrayList<>();

	public Episode() {
		super(Book.TYPE.EPISODE, "000");
	}

	public Episode(int number) {
		this();
		this.number = number;
	}

	public Integer getNumber() {
		return number;
	}

	public void setNumber(Integer number) {
		this.number = (number == null ? -1 : number);
	}

	public Chapter getChapter() {
		return chapter;
	}

	public void setChapter(Chapter entity) {
		this.chapter = entity;
	}

	public Long getChapterId() {
		return chapter_id;
	}

	public void setChapterId(Long value) {
		this.chapter_id = value;
	}

	public boolean hasChapter() {
		return chapter != null;
	}

	public Scene getScene() {
		return scene;
	}

	public void setScene(Scene entity) {
		this.scene = entity;
	}

	public Long getSceneId() {
		return scene_id;
	}

	public void setSceneId(Long value) {
		this.scene_id = value;
	}

	public boolean hasScene() {
		return scene != null;
	}

	public void setLink(AbstractEntity entity) {
		if (entity instanceof Chapter) {
			chapter = (Chapter) entity;
			scene = null;
		} else if (entity instanceof Scene) {
			chapter = null;
			scene = (Scene) entity;
		} else {
			chapter = null;
			scene = null;
		}
	}

	public AbstractEntity getLink() {
		if (hasChapter()) {
			return chapter;
		}
		if (hasScene()) {
			return scene;
		}
		return null;
	}

	public boolean hasLink() {
		return hasChapter() || hasScene();
	}

	public List<EpItem> getItems() {
		return items;
	}

	public void setStrandNotes(Strand strand, String val) {
		for (EpItem it : items) {
			if (Objects.equals(it.getId(), strand.getId())) {
				it.setText(val);
				return;
			}
		}
		//not found then add an EpItem
		items.add(new EpItem(strand.getId(), val));
	}

	public void addStrandNotes(Long strandid, String text) {
		for (EpItem it : items) {
			if (Objects.equals(it.getId(), strandid)) {
				it.setText(text);
				return;
			}
		}
		//not found then add an EpItem
		items.add(new EpItem(strandid, text));
	}

	public String getStrandNotes(Long id) {
		//LOG.trace(TT + "getStrandNotes(id=" + id + ")");
		for (EpItem it : items) {
			if (it.getId().equals(id)) {
				return it.getText();
			}
		}
		return "";
	}

	/**
	 * get HTML String for the given Strands
	 *
	 * @param strands
	 * @return
	 */
	public String toHtml(List<Strand> strands) {
		StringBuilder b = new StringBuilder("<tr>\n");
		b.append(Html.intoTD("" + number));
		b.append(Html.intoTD(name));
		if (chapter != null) {
			b.append(Html.intoTD(chapter.getName()));
		} else if (scene != null) {
			b.append(Html.intoTD(scene.getName()));
		} else {
			b.append(Html.intoTD("&nbsp;"));
		}
		b.append(Html.intoTD(items.get(0).getText()));
		for (Strand st : strands) {
			b.append(Html.intoTD(getStrandNotes(st.getId())));
		}
		b.append("</tr>\n");
		return b.toString();

	}

	@Override
	public String toXml() {
		StringBuilder b = new StringBuilder("   ");
		b.append(toXmlBeg());
		b.append(XmlUtil.setAttribute(0, XK.NUMBER, number));
		b.append(XmlUtil.setAttribute(0, XK.CHAPTER, chapter));
		b.append(XmlUtil.setAttribute(0, XK.SCENE, scene));
		b.append(">\n");
		for (EpItem itm : items) {
			b.append(itm.toXml());
		}
		b.append("   </episode>\n");
		return b.toString();
	}

	/**
	 * get an Episode for new Xml structure
	 *
	 * @param node
	 * @return
	 */
	public static Episode fromXml(Node node) {
		Episode p = new Episode();
		fromXmlBeg(node, p);
		p.setNumber(XmlUtil.getInteger(node, XK.NUMBER));
		p.setChapterId(XmlUtil.getLong(node, XK.CHAPTER));
		p.setSceneId(XmlUtil.getLong(node, XK.SCENE));
		NodeList nodes = ((Element) node).getElementsByTagName("notes");
		for (int n = 0; n < nodes.getLength(); n++) {
			EpItem epitem = new EpItem(nodes.item(n));
			p.items.add(epitem);
		}
		return p;
	}

	@Override
	public AbstractEntity copyTo(MainFrame m) {
		Episode ne = new Episode();
		doCopyTo(m, ne);
		ne.setNumber(m.project.episodes.getCount() + 1);
		ne.setChapter(getChapter());
		ne.setScene(getScene());
		for (EpItem it : items) {
			EpItem nep = new EpItem(it.getId(), it.getText());
			ne.items.add(nep);
		}
		return ne;
	}

}
