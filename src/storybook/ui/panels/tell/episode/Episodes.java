/*
 * Copyright (C) 2023 favdb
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
import java.util.Collections;
import java.util.List;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import storybook.db.abs.AbsEntitys;
import storybook.db.abs.AbstractEntity;
import storybook.db.strand.Strand;
import storybook.project.Project;
import storybook.tools.LOG;
import storybook.tools.xml.XmlKey.XK;
import storybook.tools.xml.XmlUtil;
import static storybook.tools.xml.XmlUtil.getString;

/**
 * all episodes datas
 *
 * @author favdb
 */
public class Episodes extends AbsEntitys {

	private static final String TT = "Episodes.";

	/**
	 * load datas from new Episodes structure
	 *
	 * @param item
	 * @param episodes
	 */
	public static void load(Node node, Episodes episodes) {
		/*LOG.trace(TT + "load(node=" + XmlUtil.nodeToString(node)
				+ ",episodes nb=" + episodes.episodes.size() + ")");*/
		NodeList nodes = ((Element) node).getElementsByTagName("episode");
		for (int i = 0; i < nodes.getLength(); i++) {
			episodes.episodesGet().add(Episode.fromXml(nodes.item(i)));
		}
	}

	/**
	 * load datas from old Episode structure
	 *
	 * @param item
	 * @param episodes
	 */
	public static void loadOld(Node node, Episodes episodes) {
		LOG.trace(TT + "loadOld(node=" + XmlUtil.nodeToString(node)
				+ ", episodes nb=" + episodes.episodes.size());
		if (episodes.episodes.isEmpty()) {
			Long id = XmlUtil.getLong(node, "number");
			Long strandid = XmlUtil.getLong(node, "strand");
			for (Episode ep : episodes.episodes) {
				if (ep.getId().equals(id)) {
					ep.addStrandNotes(strandid, XmlUtil.getText(node, "notes"));
					return;
				}
			}
			//not found then create Episode
			Episode p = new Episode();
			//common entity header
			p.setId(id);
			p.setCreation(getString(node, XK.CREATION));
			p.setMaj(getString(node, XK.MAJ));
			p.setName(getString(node, XK.NAME));
			p.setAspect(getString(node, XK.ASPECT));
			//specific episode data
			p.setNumber(id.intValue());
			p.setChapterId(XmlUtil.getLong(node, XK.CHAPTER));
			p.setSceneId(XmlUtil.getLong(node, XK.SCENE));
			//initial notes
			p.addStrandNotes(0L, XmlUtil.getText(node, XK.NOTES));
			episodes.add(p);
		}
	}

	private List<Episode> episodes = new ArrayList<>();

	@SuppressWarnings("unchecked")
	public Episodes(Project project) {
		super(project);
	}

	public List<Episode> episodesGet() {
		return episodes;
	}

	@Override
	public Long getLast() {
		Long n = 0L;
		for (Episode p : episodes) {
			if (n < p.getId()) {
				n = p.getId();
			}
		}
		return n;
	}

	@Override
	public void save(AbstractEntity entity) {
		if (entity.getId() < 0) {
			entity.setId(getLast() + 1);
			episodes.add((Episode) entity);
		} else {
			episodes.set(getIdx(entity.getId()), (Episode) entity);
		}
	}

	/**
	 * sort by Id
	 */
	@Override
	public void sortById() {
		Collections.sort(episodes, (Episode r1, Episode r2) -> r1.getId().compareTo(r2.getId()));
	}

	/**
	 * get index of the given episode ID
	 *
	 * @param id
	 * @return
	 */
	@Override
	public int getIdx(Long id) {
		for (Episode p : episodes) {
			if (p.getId().equals(id)) {
				return episodes.indexOf(p);
			}
		}
		return -1;
	}

	/**
	 * get the Episode of the given ID
	 *
	 * @param id
	 * @return
	 */
	@Override
	public Episode get(Long id) {
		for (Episode p : episodes) {
			if (p.getId().equals(id)) {
				return p;
			}
		}
		return null;
	}

	/**
	 * add an Episode
	 *
	 * @param p
	 */
	@Override
	public void add(AbstractEntity p) {
		if (p.getId() == -1L) {
			p.setId(getLast() + 1L);
		}
		episodes.add((Episode) p);
	}

	/**
	 * delete the given Episode
	 *
	 * @param p
	 */
	@Override
	public void delete(AbstractEntity p) {
		int n = getIdx(p.getId());
		if (n != -1) {
			episodes.remove((Episode) p);
		}
	}

	/**
	 * get first Episode
	 *
	 * @return
	 */
	@Override
	public AbstractEntity getFirst() {
		if (episodes.isEmpty()) {
			return null;
		}
		return episodes.get(0);
	}

	/**
	 * get list of Episode
	 *
	 * @return
	 */
	@Override
	public List getList() {
		return episodes;
	}

	/**
	 * get count of Episode
	 *
	 * @return
	 */
	@Override
	public int getCount() {
		return episodes.size();
	}

	/**
	 * get list of Episode sorted by name
	 *
	 * @return
	 */
	public List findByName() {
		List<Episode> ls = new ArrayList<>();
		for (Episode p : episodes) {
			ls.add(p);
		}
		Collections.sort(ls, (Episode r1, Episode r2)
				-> r1.getName().compareTo(r2.getName()));
		return ls;
	}

	/**
	 * get Episode for the given name
	 *
	 * @param name
	 * @return
	 */
	public Episode findName(String name) {
		for (Episode p : episodes) {
			if (p.getName().equals(name)) {
				return p;
			}
		}
		return null;
	}

	/**
	 * find all strands for the given Strand
	 *
	 * @param strand
	 * @return
	 */
	public List<Episode> find(Strand strand) {
		List<Episode> ls = new ArrayList<>();
		if (strand != null) {
			for (Episode p : episodes) {
				if (!p.getStrandNotes(strand.getId()).isEmpty()) {
					ls.add(p);
				}
			}
		}
		return ls;
	}

	/**
	 * set links to Strand, Chapter and Scene
	 */
	@Override
	public void setLinks() {
		for (Episode p : episodes) {
			if (p.getChapterId() != -1L) {
				p.setChapter(project.chapters.get(p.getChapterId()));
			}
			if (p.getSceneId() != -1L) {
				p.setScene(project.scenes.get(p.getSceneId()));
			}
		}
	}

	/**
	 * get XML String of the episodes
	 *
	 * @return
	 */
	@Override
	public String toXml() {
		StringBuilder b = new StringBuilder("<episodes>\n");
		for (Episode p : episodes) {
			b.append(p.toXml());
		}
		b.append("</episodes>\n");
		return b.toString();
	}

	/**
	 * change Html links
	 *
	 * @param path
	 */
	@Override
	public void changeHtmlLinks(String path) {
		for (Episode p : episodes) {
			p.changeHtmlLinks(path);
		}
	}

}
