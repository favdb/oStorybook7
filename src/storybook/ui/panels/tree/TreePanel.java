/*
Storybook: Open Source software for novelists and authors.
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

import api.mig.swing.MigLayout;
import i18n.I18N;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.dnd.DnDConstants;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import net.infonode.docking.View;
import resources.icons.ICONS;
import resources.icons.IconButton;
import resources.icons.IconUtil;
import storybook.App;
import storybook.Pref;
import storybook.ctrl.ActKey;
import storybook.ctrl.Ctrl;
import static storybook.ctrl.Ctrl.PROPS.DELETE;
import storybook.db.EntityUtil;
import storybook.db.abs.AbstractEntity;
import storybook.db.category.Category;
import storybook.db.chapter.Chapter;
import storybook.db.gender.Gender;
import storybook.db.idea.Idea;
import storybook.db.idea.IdeaStatusModel;
import storybook.db.item.Item;
import storybook.db.item.ItemCategory;
import storybook.db.location.CityCategory;
import storybook.db.location.CountryCategory;
import storybook.db.location.Location;
import storybook.db.memo.Memo;
import storybook.db.part.Part;
import storybook.db.person.Person;
import storybook.db.plot.Plot;
import storybook.db.scene.Scene;
import storybook.db.status.AbstractStatus;
import storybook.db.status.Status;
import storybook.db.strand.Strand;
import storybook.db.tag.Tag;
import storybook.db.tag.TagCategory;
import storybook.dialog.options.OptionsDlg;
import storybook.tools.TextUtil;
import storybook.tools.html.Html;
import storybook.tools.swing.SwingUtil;
import storybook.tools.swing.TreeUtil;
import storybook.ui.MIG;
import storybook.ui.SbView;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.AbstractPanel;

/**
 * JPanel for the tree view
 *
 * @author martin
 *
 */
@SuppressWarnings("serial")
public class TreePanel extends AbstractPanel implements
		TreeExpansionListener, TreeSelectionListener, MouseListener, ActionListener {

	private static final String TT = "TreePanel.";

	private TreeEntity tree;
	private JScrollPane scroller;
	private DefaultMutableTreeNode topNode;
	private EntityRootNode nodeParts, nodeStrands, nodePersonsByCategory,
			nodePersonsByGenders, nodeLocations, nodeItems, nodeTags,
			nodePlots, nodeIdeas, nodeMemos;
	private JCheckBoxMenuItem mnuPart,
			//mnuChapter,
			mnuStrand, mnuPerson, mnuByGender,
			mnuLocation, mnuItem, mnuTag,
			mnuPlot, mnuIdea;
	private List<JCheckBoxMenuItem> mnuList;
	private JMenuItem mnuOptions;
	private TreeEntityTransfer treeTransferHandler;

	public TreePanel(MainFrame mainFrame) {
		super(mainFrame);
	}

	/**
	 * get the paths of the given TreeEntity
	 *
	 * @param tree
	 * @param expanded: true for expanded
	 * @return
	 */
	public TreePath[] getPaths(TreeEntity tree, boolean expanded) {
		TreeNode root = (TreeNode) tree.getModel().getRoot();
		List<Object> list = new ArrayList<>();
		getPaths(tree, new TreePath(root), expanded, list);
		return new TreePath[list.size()];
	}

	/**
	 * get the paths for the given list of object
	 *
	 * @param tree
	 * @param parent
	 * @param expanded
	 * @param list
	 */
	public void getPaths(TreeEntity tree, TreePath parent, boolean expanded, List<Object> list) {
		if (expanded && !tree.isVisible(parent)) {
			return;
		}
		list.add(parent);
		TreeNode node = (TreeNode) parent.getLastPathComponent();
		if (node.getChildCount() >= 0) {
			for (Enumeration<?> e = node.children(); e.hasMoreElements();) {
				TreeNode n = (TreeNode) e.nextElement();
				TreePath path = parent.pathByAddingChild(n);
				getPaths(tree, path, expanded, list);
			}
		}
	}

	/**
	 * initialize the class
	 */
	@Override
	public void init() {
		this.withPart = false;
	}

	/**
	 * initialize the user interface
	 */
	@Override
	public void initUi() {
		//LOG.trace(TT + "initUi()");
		setLayout(new MigLayout(MIG.get(MIG.WRAP, MIG.FILL, MIG.INS0)));
		setFont(App.fonts.defGet());
		setMinimumSize(new Dimension(280, 180));
		initToolbar();
		//if not scriber mode add the toolbar
		if (!mainFrame.isScriber) {
			add(toolbar, "growx");
		}
		treeInit();
		scroller = new JScrollPane(tree);
		SwingUtil.setMaxPreferredSize(scroller);
		add(scroller, MIG.GROW);
		refresh();
		if (mainFrame.isScriber) {
			//force expand for scriber mode
			expandAll();
		} else {
			//restore expand for normal mode
			String str = App.pref.getString(Pref.KEY.TREE_OPTIONS);
			if (!str.isEmpty()) {
				TreeUtil.expanstionStateSet(tree, 0, str);
			}
		}
		tree.addTreeSelectionListener(this);
		tree.addMouseListener(this);
		tree.addTreeExpansionListener(this);
	}

	/**
	 * initialize the popup menu to select items type
	 *
	 * @return
	 */
	private JPopupMenu initPopup() {
		String str = App.pref.getString(Pref.KEY.TREE_SHOW);
		if (mainFrame.isScriber) {
			// set popup to only allow mnuPart
			str = "100000000";
		}
		mnuList = new ArrayList<>();
		JPopupMenu pop = new JPopupMenu("Title");
		int nc = 0;
		mnuPart = initMenuItem("part", str.charAt(nc++) == '1');
		mnuList.add(mnuPart);
		mnuStrand = initMenuItem("strand", str.charAt(nc++) == '1');
		mnuList.add(mnuStrand);
		mnuPerson = initMenuItem("tree.persons.by.category", str.charAt(nc++) == '1');
		mnuPerson.setIcon(IconUtil.getIconSmall(ICONS.getIconKey("ent_person")));
		mnuList.add(mnuPerson);
		mnuByGender = initMenuItem("tree.persons.by.gender", str.charAt(nc++) == '1');
		mnuByGender.setIcon(IconUtil.getIconSmall(ICONS.getIconKey("ent_person")));
		mnuList.add(mnuByGender);
		mnuLocation = initMenuItem("location", str.charAt(nc++) == '1');
		mnuList.add(mnuLocation);
		mnuItem = initMenuItem("item", str.charAt(nc++) == '1');
		mnuList.add(mnuItem);
		mnuTag = initMenuItem("tag", str.charAt(nc++) == '1');
		mnuList.add(mnuTag);
		mnuPlot = initMenuItem("plot", str.charAt(nc++) == '1');
		mnuList.add(mnuPlot);
		mnuIdea = initMenuItem("idea", str.charAt(nc++) == '1');
		mnuList.add(mnuIdea);
		for (JCheckBoxMenuItem m : mnuList) {
			pop.add(m);
		}
		pop.add(new JSeparator());
		mnuOptions = new JMenuItem(I18N.getMsg("options"));
		mnuOptions.setName("mnuOptions");
		mnuOptions.addActionListener(this);
		pop.add(mnuOptions);
		return (pop);
	}

	/**
	 * initialize a JCheckBoxMenuItem
	 *
	 * @param title
	 * @param checked
	 * @return
	 */
	private JCheckBoxMenuItem initMenuItem(String title, boolean checked) {
		JCheckBoxMenuItem menu = new JCheckBoxMenuItem(I18N.getMsg(title));
		if (!title.startsWith("tree.")) {
			menu.setText(I18N.getMsg(title + "s"));
		}
		menu.setName("menu" + title);
		menu.setIcon(IconUtil.getIconSmall(ICONS.getIconKey("ent_" + title)));
		menu.setSelected(checked);
		menu.addActionListener(this);
		return (menu);
	}

	/**
	 * initialize the toolbar
	 *
	 * @return
	 */
	@Override
	public JToolBar initToolbar() {
		super.initToolbar();
		JPanel p = new JPanel(new MigLayout(MIG.get(MIG.FILLX, MIG.INS0, MIG.GAP0)));
		p.setPreferredSize(SwingUtil.getScreenSize());
		p.setOpaque(false);

		//popup to select items type
		JPopupMenu popup = initPopup();
		JButton bt = SwingUtil.createButton("", ICONS.K.SUMMARY, "", true);
		bt.setComponentPopupMenu(popup);
		bt.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				if (e.getButton() == 1) {
					popup.show(e.getComponent(), e.getX(), e.getY());
				}
			}
		});
		p.add(bt);
		p.add(new JLabel(" "), MIG.GROWX);

		//tools for show all, show none, expand, collapse
		JPanel p2 = new JPanel(new MigLayout(MIG.get(MIG.FILLX)));
		p2.setOpaque(false);
		IconButton btShowAll = new IconButton("btShowAll",
				ICONS.K.SHOW_ALL, "tree.show.all", getShowAllAction());
		btShowAll.setControlButton();
		p2.add(btShowAll, MIG.RIGHT);
		IconButton btShowNone = new IconButton("btShowNone",
				ICONS.K.SHOW_NONE, "tree.show.none", getShowNoneAction());
		btShowNone.setControlButton();
		p2.add(btShowNone);
		IconButton btExpand = new IconButton("btExpand",
				ICONS.K.EXPAND, "tree.expand.all", getExpandAction());
		btExpand.setControlButton();
		p2.add(btExpand);
		IconButton btCollapse = new IconButton("btCollapse",
				ICONS.K.SHOW_COLLAPSE, "tree.collapse.all", getCollapseAction());
		btCollapse.setControlButton();
		p2.add(btCollapse);
		p.add(p2, MIG.get(MIG.TOP, MIG.RIGHT));
		toolbar.add(p);
		return toolbar;
	}

	/**
	 * initialize the tree
	 */
	private void treeInit() {
		topNode = new DefaultMutableTreeNode(mainFrame.getBook().getTitle());
		tree = new TreeEntity(topNode);
		tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
		treeTransferHandler = new TreeEntityTransfer(this, DnDConstants.ACTION_MOVE);
		ToolTipManager.sharedInstance().registerComponent(tree);
		tree.setCellRenderer(new TreeEntityRenderer());
		tree.setLargeModel(true);
	}

	/**
	 * refresh the tree
	 */
	@Override
	public void refresh() {
		//LOG.trace(TT + "refresh()");
		topNode.setUserObject(mainFrame.getBook().getTitle());
		if (mainFrame.isScriber) {
			refreshAllParts();
			return;
		}
		List<String> treeState = TreeUtil.expansionSave(tree);
		topNode.removeAllChildren();
		if (mnuPart.isSelected()) {
			nodeParts = new EntityRootNode("parts", new Part());
			topNode.add(nodeParts);
			refreshAllScenes();
		}
		if (mnuStrand.isSelected()) {
			nodeStrands = new EntityRootNode("strands", new Strand());
			topNode.add(nodeStrands);
			refreshStrands();
		}
		if (mnuPerson.isSelected()) {
			nodePersonsByCategory = new EntityRootNode("tree.persons.by.category", new Person());
			topNode.add(nodePersonsByCategory);
			refreshPersonsByCategory();
		}
		if (mnuByGender.isSelected()) {
			nodePersonsByGenders = new EntityRootNode("tree.persons.by.gender", new Gender());
			topNode.add(nodePersonsByGenders);
			refreshPersonsByGender();
		}
		if (mnuLocation.isSelected()) {
			nodeLocations = new EntityRootNode("locations", new Location());
			topNode.add(nodeLocations);
			locationsRefresh();
		}
		if (mnuItem.isSelected()) {
			nodeItems = new EntityRootNode("items", new Item());
			topNode.add(nodeItems);
			refreshItems();
		}
		if (mnuTag.isSelected()) {
			nodeTags = new EntityRootNode("tags", new Tag());
			topNode.add(nodeTags);
			refreshTags();
		}
		if (mnuPlot.isSelected()) {
			nodePlots = new EntityRootNode("plots", new Plot());
			topNode.add(nodePlots);
			refreshPlots();
		}
		if (mnuIdea.isSelected()) {
			nodeIdeas = new EntityRootNode("ideas.title", new Idea());
			topNode.add(nodeIdeas);
			refreshIdeas();
			nodeMemos = new EntityRootNode("memos", new Memo());
			topNode.add(nodeMemos);
			refreshMemos();
		}
		treeReloadTreeModel();
		TreeUtil.expansionRestore(tree, treeState);
	}

	/**
	 * save the tree configuration
	 */
	private void treeSaveConfig() {
		String str = "";
		str += mnuPart.isSelected() ? "1" : "0";
		str += mnuStrand.isSelected() ? "1" : "0";
		str += mnuPerson.isSelected() ? "1" : "0";
		str += mnuByGender.isSelected() ? "1" : "0";
		str += mnuLocation.isSelected() ? "1" : "0";
		str += mnuItem.isSelected() ? "1" : "0";
		str += mnuTag.isSelected() ? "1" : "0";
		str += mnuPlot.isSelected() ? "1" : "0";
		str += mnuIdea.isSelected() ? "1" : "0";
		App.pref.treeviewSetShow(str);
	}

	/**
	 * reload the tree model
	 */
	private void treeReloadTreeModel() {
		DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
		model.reload();
	}

	/**
	 * refresh the strands
	 */
	private void refreshStrands() {
		@SuppressWarnings("unchecked")
		List<Strand> strands = mainFrame.project.strands.getList();
		for (Strand strand : strands) {
			nodeStrands.add(new DefaultMutableTreeNode(strand));
		}
	}

	/**
	 * create a node for the given Part
	 *
	 * @param partMap
	 * @param part
	 * @param root
	 * @return
	 */
	private DefaultMutableTreeNode partCreateNode(Map<Part, DefaultMutableTreeNode> partMap,
			Part part, DefaultMutableTreeNode root) {
		DefaultMutableTreeNode node = partMap.get(part);
		if (node == null) {
			DefaultMutableTreeNode supernode = root;
			if (part.hasSuperpart()) {
				Part superPart = part.getSuperpart();
				supernode = partCreateNode(partMap, superPart, root);
			}
			node = new DefaultMutableTreeNode(part);
			supernode.add(node);
			partMap.put(part, node);
		}
		return node;
	}

	/**
	 * refresh the ideas
	 */
	private void refreshIdeas() {
		IdeaStatusModel stateModel = new IdeaStatusModel();
		for (AbstractStatus state : stateModel.getStates()) {
			DefaultMutableTreeNode stateNode = new DefaultMutableTreeNode(state.getName());
			nodeIdeas.add(stateNode);
			List<Idea> ideas = mainFrame.project.ideas.findAllByStatus(state.getNumber());
			for (Idea idea : ideas) {
				stateNode.add(new DefaultMutableTreeNode(idea));
			}
		}
	}

	/**
	 * refresh the memos
	 */
	private void refreshMemos() {
		@SuppressWarnings("unchecked")
		List<Memo> memos = mainFrame.project.memos.getList();
		for (Memo memo : memos) {
			nodeMemos.add(new DefaultMutableTreeNode(memo));
		}
	}

	/**
	 * refresh the persons by category
	 */
	private void refreshPersonsByCategory() {
		Map<Category, DefaultMutableTreeNode> categoryMap = new HashMap<>();
		@SuppressWarnings("unchecked")
		List<Category> categories = (List<Category>) mainFrame.project.categorys.getList();
		for (Category category : categories) {
			personsGetByCategoryNodeOwner(categoryMap, category);
		}
		for (Category category : categories) {
			DefaultMutableTreeNode categoryNode = categoryMap.get(category);
			List<Person> persons = mainFrame.project.persons.findByCategory(category);
			for (Person person : persons) {
				categoryNode.add(new DefaultMutableTreeNode(person));
			}
		}
	}

	/**
	 * get a persons by category tree and subtree
	 *
	 * @param categoryMap
	 * @param category
	 * @return
	 */
	private DefaultMutableTreeNode personsGetByCategoryNodeOwner(
			Map<Category, DefaultMutableTreeNode> categoryMap, Category category) {
		DefaultMutableTreeNode categoryNode = categoryMap.get(category);
		if (categoryNode == null) {
			categoryNode = new DefaultMutableTreeNode(category);
			DefaultMutableTreeNode supCategoryNode = nodePersonsByCategory;
			Category supCategory = category.getSup();
			if (supCategory != null) {
				supCategoryNode = categoryMap.get(supCategory);
				if ((supCategoryNode == null) && (!supCategory.equals(category))) {
					supCategoryNode = personsGetByCategoryNodeOwner(categoryMap, supCategory);
				}
			}
			if (supCategoryNode != null) {
				supCategoryNode.add(categoryNode);
			}
			categoryMap.put(category, categoryNode);
		}
		return categoryNode;
	}

	/**
	 * refresh the persons by gender
	 */
	private void refreshPersonsByGender() {
		@SuppressWarnings("unchecked")
		List<Gender> genders = mainFrame.project.genders.getList();
		for (Gender gender : genders) {
			DefaultMutableTreeNode genderNode = new DefaultMutableTreeNode(gender);
			nodePersonsByGenders.add(genderNode);
			List<Person> persons = mainFrame.project.persons.findByGender(gender);
			for (Person person : persons) {
				genderNode.add(new DefaultMutableTreeNode(person));
			}
		}
	}

	/**
	 * refresh locations
	 */
	private void locationsRefresh() {
		Map<Location, DefaultMutableTreeNode> sites = new HashMap<>();
		Map<String, DefaultMutableTreeNode> nodes = new HashMap<>();
		List<String> countries = mainFrame.project.locations.findCountries();
		for (String country : countries) {
			DefaultMutableTreeNode countryNode = nodeLocations;
			if ((country != null && (!country.isEmpty()))) {
				if (nodes.get(country) != null) {
					countryNode = nodes.get(country);
				} else {
					CountryCategory cat1 = new CountryCategory(country);
					countryNode = new DefaultMutableTreeNode(cat1);
					nodeLocations.add(countryNode);
					nodes.put(country, countryNode);
				}
			}
			List<String> cities = mainFrame.project.locations.findCitiesByCountry(country);
			for (String city : cities) {
				DefaultMutableTreeNode cityNode = countryNode;
				if (city != null && (!city.isEmpty())) {
					if (nodes.get(city) != null) {
						cityNode = nodes.get(city);
					} else {
						CityCategory cat2 = new CityCategory(city);
						cityNode = new DefaultMutableTreeNode(cat2);
						countryNode.add(cityNode);
						nodes.put(city, cityNode);
					}
				}
				List<Location> locations = mainFrame.project.locations.findByContryCity(country, city);
				for (Location location : locations) {
					DefaultMutableTreeNode node = locationInsert(location, cityNode, sites);
					nodes.put(location.getName(), node);
				}
			}
		}
	}

	/**
	 * insert node for the given Location
	 *
	 * @param location
	 * @param cityNode
	 * @param sites
	 * @return
	 */
	private DefaultMutableTreeNode locationInsert(Location location,
			DefaultMutableTreeNode cityNode,
			Map<Location, DefaultMutableTreeNode> sites) {
		// already inserted
		if (sites.get(location) != null) {
			return sites.get(location);
		}
		DefaultMutableTreeNode locationNode = new DefaultMutableTreeNode(location);
		if (location.hasSite()) {
			DefaultMutableTreeNode siteNode = sites.get(location.getSite());
			if (siteNode == null) {
				siteNode = locationInsert(location.getSite(), cityNode, sites);
			}
			siteNode.add(locationNode);
		} else {
			cityNode.add(locationNode);
		}
		sites.put(location, locationNode);
		return locationNode;
	}

	/**
	 * refresh all part nodes
	 */
	private void refreshAllParts() {
		nodeParts = new EntityRootNode("parts", new Part());
		topNode.add(nodeParts);
		refreshAllScenes();
	}

	/**
	 * refresh all scenes nodes
	 */
	private void refreshAllScenes() {
		//LOG.trace(TT + "refreshAllScenes()");
		refreshUnassignedChapters();
		refreshUnassignedScenes();
		Map<Part, DefaultMutableTreeNode> partMap = new HashMap<>();
		@SuppressWarnings("unchecked")
		List<Part> parts = mainFrame.project.parts.getList();
		for (Part part : parts) {
			refreshPart(partMap, part);
		}
	}

	/**
	 * refresh unassigned chapters
	 */
	private void refreshUnassignedChapters() {
		//LOG.trace(TT + "refreshUnassignedChapters()");
		if (mainFrame.project.chapters.findNoPart().isEmpty()) {
			return;
		}
		DefaultMutableTreeNode unode = new DefaultMutableTreeNode(new Part());
		nodeParts.add(unode);
		List<Chapter> chapters = mainFrame.project.chapters.findNoPart();
		for (Chapter chapter : chapters) {
			DefaultMutableTreeNode chapNode = new DefaultMutableTreeNode(chapter);
			unode.add(chapNode);
			for (Scene scene : mainFrame.project.scenes.find(chapter)) {
				chapNode.add(new DefaultMutableTreeNode(scene));
			}
		}
	}

	/**
	 * refresh unassigned scenes
	 */
	private void refreshUnassignedScenes() {
		//LOG.trace(TT + "refreshUnassignedScenes()");
		DefaultMutableTreeNode unode = new DefaultMutableTreeNode(new Chapter());
		nodeParts.add(unode);
		List<Scene> scenes = mainFrame.project.scenes.findUnassigned();
		for (Scene scene : scenes) {
			unode.add(new DefaultMutableTreeNode(scene));
		}
	}

	/**
	 * refresh the given part
	 *
	 * @param partMap
	 * @param part
	 */
	private void refreshPart(Map<Part, DefaultMutableTreeNode> partMap, Part part) {
		//LOG.trace(TT + "refreshPart(partMap, part=" + LOG.trace(part) + ")");
		DefaultMutableTreeNode partNode = partCreateNode(partMap, part, nodeParts);
		List<Chapter> chapters = mainFrame.project.chapters.find(part);
		for (Chapter chapter : chapters) {
			refreshChapter(partNode, chapter);
		}
	}

	/**
	 * refresh the given chapter
	 *
	 * @param partNode
	 * @param chapter
	 */
	private void refreshChapter(DefaultMutableTreeNode partNode, Chapter chapter) {
		//LOG.trace(TT + "refreshChapter(partNode, chapter=" + LOG.trace(chapter) + ")");
		DefaultMutableTreeNode chapterNode = new DefaultMutableTreeNode(chapter);
		partNode.add(chapterNode);
		List<Scene> scenes = mainFrame.project.scenes.find(chapter);
		for (Scene scene : scenes) {
			chapterNode.add(new DefaultMutableTreeNode(scene));
		}
	}

	/**
	 * refresh items
	 */
	private void refreshItems() {
		List<String> categories = mainFrame.project.items.findCategories();
		for (String category : categories) {
			String categoryName = category;
			if (category == null || category.isEmpty()) {
				categoryName = "-";
			}
			ItemCategory cat = new ItemCategory(categoryName);
			DefaultMutableTreeNode categoryNode = new DefaultMutableTreeNode(cat);
			nodeItems.add(categoryNode);
			@SuppressWarnings("unchecked")
			List<Item> items = (List) mainFrame.project.items.findCategory(category);
			for (Item item : items) {
				categoryNode.add(new DefaultMutableTreeNode(item));
			}
		}
	}

	/**
	 * refresh plots
	 */
	private void refreshPlots() {
		@SuppressWarnings("unchecked")
		List<Plot> plots = mainFrame.project.plots.getList();
		for (Plot entity : plots) {
			nodePlots.add(new DefaultMutableTreeNode(entity));
		}
	}

	/**
	 * refresh tags
	 */
	private void refreshTags() {
		List<String> categories = mainFrame.project.tags.findCategories();
		for (String category : categories) {
			String categoryName = category;
			if (category == null || category.isEmpty()) {
				categoryName = "-";
			}
			TagCategory cat = new TagCategory(categoryName);
			DefaultMutableTreeNode categoryNode = new DefaultMutableTreeNode(cat);
			nodeTags.add(categoryNode);
			@SuppressWarnings("unchecked")
			List<Tag> tags = (List) mainFrame.project.tags.findCategory(category);
			for (Tag tag : tags) {
				categoryNode.add(new DefaultMutableTreeNode(tag));
			}
		}
	}

	/**
	 * change action to actualize the info view
	 *
	 * @param e
	 */
	@Override
	public void valueChanged(TreeSelectionEvent e) {
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
		if (node == null) {
			return;
		}
		Object value = node.getUserObject();
		if (value == null) {
			return;
		}
		if (node.isRoot()) {
			mainFrame.getBookController().infoShow(mainFrame.getProject());
		}
		if (value instanceof AbstractEntity && ((AbstractEntity) value).getId() != -1L) {
			mainFrame.getBookController().infoSetTo((AbstractEntity) value);
		}
	}

	/**
	 * action to show all nodes
	 *
	 * @return
	 */
	private AbstractAction getShowAllAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent evt) {
				for (JCheckBoxMenuItem button : mnuList) {
					button.setSelected(true);
				}
				refresh();
				treeSaveConfig();
			}
		};
	}

	/**
	 * action to hide all nodes
	 *
	 * @return
	 */
	private AbstractAction getShowNoneAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent evt) {
				for (JCheckBoxMenuItem button : mnuList) {
					button.setSelected(false);
				}
				refresh();
				treeSaveConfig();
			}
		};
	}

	/**
	 * action to set the expand option
	 *
	 * @return
	 */
	private AbstractAction getExpandAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent evt) {
				expandAll();
				treeSaveConfig();
			}
		};
	}

	/**
	 * expand all
	 */
	private void expandAll() {
		for (int i = 0; i < tree.getRowCount(); i++) {
			tree.expandRow(i);
		}
	}

	/**
	 * action to collapse option
	 *
	 * @return
	 */
	private AbstractAction getCollapseAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent evt) {
				DefaultMutableTreeNode currentNode = topNode.getNextNode();
				do {
					if (currentNode.getLevel() == 1) {
						tree.collapsePath(new TreePath(currentNode.getPath()));
					}
					currentNode = currentNode.getNextNode();
				} while (currentNode != null);
				treeSaveConfig();
			}
		};
	}

	/**
	 * show a popup menu
	 *
	 * @param evt
	 */
	private void showPopupMenu(MouseEvent evt) {
		TreePath selectedPath = tree.getPathForLocation(evt.getX(), evt.getY());
		DefaultMutableTreeNode selectedNode = null;
		try {
			selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
		} catch (Exception e) {
			return;
		}
		if (selectedNode == null) {
			return;
		}
		Object userObj = selectedNode.getUserObject();
		if (userObj instanceof AbstractEntity) {
			AbstractEntity entity = (AbstractEntity) userObj;
			if (entity.getId() != -1L) {
				JPopupMenu menu = EntityUtil.createPopupMenu(mainFrame, entity, false);
				tree.setSelectionPath(selectedPath);
				Point p = new Point(0, 0);
				JComponent comp = (JComponent) tree.getComponentAt(evt.getPoint());
				if (comp != null) {
					p = SwingUtilities.convertPoint(comp, evt.getPoint(), this);
				}
				if (menu != null) {
					menu.show(this, p.x, p.y);
				}
				evt.consume();
			}
		}
	}

	/**
	 * mouse clicked event, only right clicked or double click
	 *
	 * @param evt
	 */
	@Override
	public void mouseClicked(MouseEvent evt) {
		//LOG.trace(TT + "mouseClicked(evt=" + evt.toString() + ")");
		if (SwingUtilities.isRightMouseButton(evt)) {
			showPopupMenu(evt);
			return;
		}
		// double click: open show dialog for editing the node if it is a leaf
		if (evt.getClickCount() == 2) {
			TreePath path = tree.getPathForLocation(evt.getX(), evt.getY());
			DefaultMutableTreeNode node;
			try {
				node = (DefaultMutableTreeNode) path.getLastPathComponent();
				if (node == null) {
					return;
				}
				if (node.isLeaf()) {
					Object object = node.getUserObject();
					if (object instanceof AbstractEntity) {
						AbstractEntity entity = (AbstractEntity) object;
						//setting last used
						if (entity instanceof Chapter && entity.getId() != -1L) {
							mainFrame.lastChapterSet((Chapter) entity);
						}
						if (entity instanceof Scene) {
							mainFrame.lastSceneSet((Scene) entity);
						}
						//calling editor
						if (entity.getId() != -1L) {
							mainFrame.showEditorAsDialog((AbstractEntity) object);
						}
					}
				}
			} catch (Exception ex) {
				// empty
			}
		}
	}

	@Override
	public void mousePressed(MouseEvent e) {
		// empty
	}

	@Override
	public void mouseReleased(MouseEvent evt) {
		// empty
	}

	@Override
	public void mouseEntered(MouseEvent e) {
		// empty
	}

	@Override
	public void mouseExited(MouseEvent e) {
		// empty
	}

	public TreeEntity getTree() {
		return tree;
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//LOG.trace(TT + "actionPerformed(e=" + e.toString() + ")");
		String compName = ((Component) e.getSource()).getName();
		if (compName == null || compName.isEmpty()) {
			return;
		}
		if (compName.equals("mnuOptions")) {
			OptionsDlg dlg = new OptionsDlg(mainFrame, SbView.VIEWNAME.TREE.toString());
			dlg.setVisible(true);
		}
		if (!compName.startsWith("menu")) {
			return;
		}
		treeSaveConfig();
		refresh();
	}

	@Override
	public void modelPropertyChange(PropertyChangeEvent evt) {
		//LOG.trace(TT + "modelPropertyChange(evt=" + evt.toString() + ")");
		String propName = evt.getPropertyName();
		if (propName == null) {
			return;
		}
		ActKey act = new ActKey(evt);
		if (Ctrl.getPROPS(propName) == Ctrl.PROPS.SHOWINFO
				&& evt.getNewValue() instanceof AbstractEntity) {
			return;
		}
		Object oldValue = evt.getOldValue();
		Object newValue = evt.getNewValue();
		switch (Ctrl.getPROPS(evt)) {
			case REFRESH:
				if ((View) getParent().getParent() == (View) newValue) {
					refresh();
				}
				break;
			case NEW:
			case UPDATE:
				refresh();
				if (newValue instanceof AbstractEntity) {
					selectRow((AbstractEntity) newValue);
				}
				break;
			case DELETE:
				refresh();
				break;
			default:
				if (ActKey.testCmd(evt, Ctrl.PROPS.NEW)
						|| newValue instanceof AbstractEntity
						|| oldValue instanceof AbstractEntity) {
					refresh();
				}
		}
	}

	/**
	 * save the expand option
	 *
	 * @param event
	 */
	@Override
	public void treeExpanded(TreeExpansionEvent event) {
		//LOG.trace(TT + "treeExpanded(event=" + event.toString() + ")");
		treeSaveConfig();
	}

	/**
	 * save the collapse option
	 *
	 * @param event
	 */
	@Override
	public void treeCollapsed(TreeExpansionEvent event) {
		//LOG.trace(TT + "treeCollapsed(event=" + event.toString() + ")");
		treeExpanded(event);
	}

	public void selectRow(AbstractEntity entity) {
		if (entity == null || tree == null || topNode == null) {
			return;
		}
		DefaultMutableTreeNode targetNode = findNodeByEntity(nodeParts, entity);
		if (targetNode != null) {
			tree.removeTreeSelectionListener(this);
			TreePath path = new TreePath(targetNode.getPath());
			tree.expandPath(path.getParentPath());
			tree.setSelectionPath(path);
			tree.scrollPathToVisible(path);
			tree.addTreeSelectionListener(this);
		}
	}

	private DefaultMutableTreeNode findNodeByEntity(DefaultMutableTreeNode node, AbstractEntity entity) {
		if (node == null) {
			return null;
		}
		if (node.getUserObject() instanceof AbstractEntity
				&& ((AbstractEntity) node.getUserObject()).equals(entity)) {
			return node;
		}
		@SuppressWarnings("unchecked")
		Enumeration<TreeNode> children = node.children();
		while (children.hasMoreElements()) {
			DefaultMutableTreeNode child = (DefaultMutableTreeNode) children.nextElement();
			DefaultMutableTreeNode result = findNodeByEntity(child, entity);
			if (result != null) {
				return result;
			}
		}
		Object userObject = node.getUserObject();
		if (userObject instanceof AbstractEntity) {
			AbstractEntity nodeEntity = (AbstractEntity) userObject;
			if (entitiesMatch(entity, nodeEntity)) {
				return node;
			}
		}
		return null;
	}

	private boolean entitiesMatch(AbstractEntity entity1, AbstractEntity entity2) {
		if (entity1 == entity2) {
			return true;
		}
		if (entity1 == null || entity2 == null) {
			return false;
		}
		if (entity1.getId() != null && entity2.getId() != null) {
			return entity1.getId().equals(entity2.getId());
		}
		return entity1.equals(entity2);
	}

	/**
	 * entity renderer class
	 */
	private class TreeEntityRenderer extends DefaultTreeCellRenderer {

		private static final String SPAN_FORMAT = "<span style='color:%s;'>%s</span>";

		public TreeEntityRenderer() {
			super();
		}

		/**
		 * render itself
		 *
		 * @param tree
		 * @param value
		 * @param sel
		 * @param expanded
		 * @param leaf
		 * @param row
		 * @param hasFocus
		 * @return
		 */
		@Override
		public Component getTreeCellRendererComponent(JTree tree, Object value,
				boolean sel, boolean expanded, boolean leaf, int row,
				boolean hasFocus) {
			super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
			Object object = node.getUserObject();
			if (object instanceof AbstractEntity) {
				JLabel lb = new JLabel();
				AbstractEntity entity = ((AbstractEntity) object);
				Icon icon = entity.getIcon();
				String txt = setNodeText(entity);
				if (entity instanceof Chapter && entity.getId() == -1L) {
					txt = I18N.getMsg("scenes.unassigned");
				} else if (entity instanceof Part && entity.getId() == -1L) {
					txt = I18N.getMsg("chapters.no_part");
				} else if (object instanceof Scene) {
					icon = Status.getStatusIcon(((Scene) object).getStatus());
				} else if (object instanceof Person && ((Person) object).getGender() != null) {
					icon = ((Person) object).getGender().getIcon();
				}
				lb.setIcon(icon);
				lb.setText(txt);
				setNotes(lb, object);
				return lb;
			}
			return this;
		}

		/**
		 * set the node text for the given entity
		 *
		 * @param entity
		 * @return
		 */
		private String setNodeText(AbstractEntity entity) {
			String txt = (entity.hasNotes() ? "*" : "") + entity.getName();
			if (App.pref.treeviewGetTrunc()) {
				txt = TextUtil.ellipsize(txt, App.pref.treeviewGetChar());
			}
			StringBuilder text = new StringBuilder();
			String aspect = entity.getAspect();
			if (!aspect.isEmpty()) {
				switch (aspect.charAt(0)) {
					case 'B':
						text.append("<b>")
								.append(String.format(SPAN_FORMAT, entity.getAspect().substring(1), txt))
								.append("</b>");
						break;
					case 'I':
						text.append("<i>")
								.append(String.format(SPAN_FORMAT, entity.getAspect().substring(1), txt))
								.append("</i>");
						break;
					default:
						text.append(String.format(SPAN_FORMAT, entity.getAspect().substring(1), txt));
						break;
				}
			} else {
				text.append(txt);
			}
			return text.toString();
		}

		/**
		 * set the notes information for the given object
		 *
		 * @param comp
		 * @param object
		 */
		private void setNotes(JComponent comp, Object object) {
			String texte = null;
			if (object instanceof AbstractEntity) {
				AbstractEntity entity = (AbstractEntity) object;
				texte = entity.getNotes();
			}
			if (!Html.htmlToText(texte).equals("")) {
				comp.setToolTipText(Html.intoHTML(Html.intoI(texte)));
			} else {
				comp.setToolTipText(null);
			}
		}
	}

}
