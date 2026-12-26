/*
 * 2026
 * oStorybook: Open Source software for novelists and authors.
 * Original idea 2008 - 2012 Martin Mustun
 * Copyright (C) Favdb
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
 */
package storybook.ui.panels.memoria;

import api.mig.swing.MigLayout;
import i18n.I18N;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.beans.PropertyChangeEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import resources.icons.ICONS;
import resources.icons.IconUtil;
import storybook.Pref;
import storybook.db.EntityUtil;
import storybook.db.abs.AbstractEntity;
import storybook.db.book.Book;
import storybook.tools.LOG;
import storybook.tools.html.Html;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.AbstractPanel;
import storybook.ui.panels.memoria.model.MemoriaCollector;
import storybook.ui.panels.memoria.model.MemoriaEntityType;
import storybook.ui.panels.memoria.model.MemoriaIconCache;
import storybook.ui.panels.memoria.model.MemoriaLayout;
import storybook.ui.panels.memoria.model.MemoriaNode;

/**
 * Panneau principal de la vue Memoria (rendu Swing/Graphics2D sans JUNG).
 */
public class MemoriaPanel extends AbstractPanel {

	private final MemoriaIconCache iconCache = new MemoriaIconCache();
	private final MemoriaCollector collector;
	private final MemoriaCanvas canvas;

	private JComboBox<EntityItem> cbType;
	private JComboBox<AbstractEntity> cbEntity;
	private JCheckBox ckScenes;
	private JCheckBox ckPersons;
	private JCheckBox ckLocations;
	private JCheckBox ckItems;
	private JCheckBox ckPlots;
	private JCheckBox ckStrands;
	private JCheckBox ckRelations;

	private AbstractEntity currentEntity;
	private boolean updatingCombos;

	public MemoriaPanel(MainFrame mainFrame) {
		super(mainFrame);
		this.collector = new MemoriaCollector(mainFrame);
		this.canvas = new MemoriaCanvas(iconCache);
	}

	@Override
	public void init() {
		// Rien à faire avant initUi()
	}

	@Override
	public void initUi() {
		setLayout(new BorderLayout());
		add(buildToolbar(), BorderLayout.NORTH);
		add(canvas, BorderLayout.CENTER);

		canvas.iconProvSet((node, size) -> {
			if (node == null || node.tierGet() == MemoriaNode.Tier.ANCHOR) {
				return null;
			}
			AbstractEntity entity = resolveEntity(node.entityTypeGet());
			return entity != null ? iconCache.imageGet(entity, size) : null;
		});

		canvas.tooltipProvSet(node -> {
			if (node == null || node.tierGet() == MemoriaNode.Tier.ANCHOR) {
				return null;
			}
			AbstractEntity entity = resolveEntity(node.entityTypeGet());
			if (entity != null) {
				return EntityUtil.getTooltip(entity);
			}
			return "<html><b>" + Html.escapeHtml(node.labelGet()) + "</b></html>";
		});

		canvas.nodeClickListenerSet(this::onNodeClicked);

		loadTypeCombo();
		restoreSelectionFromPref();
		refreshGraph();
	}

	private JPanel buildToolbar() {
		JPanel panel = new JPanel(new MigLayout("flowx, insets 4 6 4 6, fillx"));

		cbType = new JComboBox<>();
		cbType.setRenderer(new EntityTypeCellRenderer());
		cbEntity = new JComboBox<>();
		cbEntity.setRenderer(new EntityCellRenderer());
		cbEntity.setPrototypeDisplayValue(new DummyEntity("MMMMMMMMMMMMMMMMMMMM"));

		ckScenes = new JCheckBox(Book.TYPE.SCENE.toString(), true);
		ckPersons = new JCheckBox(Book.TYPE.PERSON.toString(), true);
		ckLocations = new JCheckBox(Book.TYPE.LOCATION.toString(), true);
		ckItems = new JCheckBox(Book.TYPE.ITEM.toString(), true);
		ckPlots = new JCheckBox(Book.TYPE.PLOT.toString(), true);
		ckStrands = new JCheckBox(Book.TYPE.STRAND.toString(), true);
		ckRelations = new JCheckBox(Book.TYPE.RELATION.toString(), true);

		JButton btReset = new JButton(IconUtil.getIconSmall(ICONS.K.REFRESH));
		btReset.setToolTipText("memoria.reset_view");
		btReset.addActionListener(e -> canvas.resetView());

		JButton btExport = new JButton(IconUtil.getIconSmall(ICONS.K.F_EXPORT));
		btExport.setToolTipText("PNG");
		btExport.addActionListener(this::onExportPng);

		panel.add(new JLabel(I18N.getMsg("type")));
		panel.add(cbType);
		panel.add(cbEntity, "w 220!");
		panel.add(ckScenes);
		panel.add(ckPersons);
		panel.add(ckLocations);
		panel.add(ckItems);
		panel.add(ckPlots);
		panel.add(ckStrands);
		panel.add(ckRelations);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
		actions.add(btReset);
		actions.add(btExport);
		panel.add(actions, "dock east");

		cbType.addActionListener(e -> {
			if (!updatingCombos) {
				loadEntityCombo(null);
				refreshGraph();
			}
		});
		cbEntity.addActionListener(e -> {
			if (!updatingCombos) {
				currentEntity = (AbstractEntity) cbEntity.getSelectedItem();
				saveSelectionToPref();
				refreshGraph();
			}
		});

		for (JCheckBox ck : List.of(ckScenes,
				ckPersons,
				ckLocations,
				ckItems,
				ckPlots,
				ckStrands,
				ckRelations)) {
			ck.addActionListener(e -> refreshGraph());
		}

		return panel;
	}

	private void loadTypeCombo() {
		updatingCombos = true;
		try {
			cbType.removeAllItems();
			for (Book.TYPE type : List.of(
					Book.TYPE.SCENE,
					Book.TYPE.PERSON,
					Book.TYPE.LOCATION,
					Book.TYPE.ITEM,
					/*Book.TYPE.PLOT,
					Book.TYPE.STRAND,
					Book.TYPE.RELATION,*/
					Book.TYPE.TAG)) {
				cbType.addItem(new EntityItem(type));
			}
		} finally {
			updatingCombos = false;
		}
	}

	private void loadEntityCombo(AbstractEntity preselect) {
		updatingCombos = true;
		try {
			cbEntity.removeAllItems();
			EntityItem selectedType = (EntityItem) cbType.getSelectedItem();
			if (selectedType == null || mainFrame.project == null) {
				currentEntity = null;
				return;
			}
			@SuppressWarnings("unchecked")
			List<? extends AbstractEntity> entities = switch (selectedType.type()) {
				case SCENE ->
					mainFrame.project.scenes.getList();
				case PERSON ->
					mainFrame.project.persons.getList();
				case LOCATION ->
					mainFrame.project.locations.getList();
				case ITEM ->
					mainFrame.project.items.getList();
				case PLOT ->
					mainFrame.project.plots.getList();
				case STRAND ->
					mainFrame.project.strands.getList();
				case RELATION ->
					mainFrame.project.relations.getList();
				case TAG ->
					mainFrame.project.tags.getList();
				default ->
					List.of();
			};
			for (AbstractEntity entity : entities) {
				cbEntity.addItem(entity);
			}
			if (preselect != null) {
				for (int i = 0; i < cbEntity.getItemCount(); i++) {
					AbstractEntity item = cbEntity.getItemAt(i);
					if (item.getObjType() == preselect.getObjType()
							&& Objects.equals(item.getId(), preselect.getId())) {
						cbEntity.setSelectedIndex(i);
						currentEntity = item;
						return;
					}
				}
			}
			currentEntity = (AbstractEntity) cbEntity.getSelectedItem();
		} finally {
			updatingCombos = false;
		}
	}

	private MemoriaCollector.FilterOptions currentFilters() {
		return new MemoriaCollector.FilterOptions(
				ckScenes.isSelected(),
				ckPersons.isSelected(),
				ckLocations.isSelected(),
				ckItems.isSelected(),
				ckPlots.isSelected(),
				ckStrands.isSelected(),
				ckRelations.isSelected());
	}
	private final MemoriaLayout layout = new MemoriaLayout();

	public void refreshGraph() {
		if (currentEntity == null) {
			canvas.graphSet(List.of(), List.of());
			return;
		}
		List<MemoriaLayout.CategoryBucket> buckets = collector.collect(currentEntity, currentFilters());
		MemoriaEntityType centerType = toEntityType(currentEntity);
		MemoriaLayout.LayoutResult data = layout.compute(
				centerType,
				currentEntity.getName(),
				MemoriaNode.defaultIconKeyGet(centerType),
				currentEntity.getIcon(),
				buckets);
		canvas.graphSet(data.nodes(), data.links());
	}

	private void onNodeClicked(MemoriaNode node) {
		if (node == null || node.tierGet() == MemoriaNode.Tier.ANCHOR) {
			return;
		}
		AbstractEntity clicked = resolveEntity(node.entityTypeGet());
		if (clicked == null || clicked.getObjType() == null) {
			return;
		}
		selectType(clicked.getObjType());
		loadEntityCombo(clicked);
		saveSelectionToPref();
		refreshGraph();
	}

	private void selectType(Book.TYPE type) {
		updatingCombos = true;
		try {
			for (int i = 0; i < cbType.getItemCount(); i++) {
				EntityItem item = cbType.getItemAt(i);
				if (item.type() == type) {
					cbType.setSelectedIndex(i);
					return;
				}
			}
		} finally {
			updatingCombos = false;
		}
	}

	private AbstractEntity resolveEntity(MemoriaEntityType type) {
		if (type == null || mainFrame.project == null) {
			return null;
		}
		long id = type.id();
		return switch (type) {
			case MemoriaEntityType.Scene s ->
				mainFrame.project.scenes.get(id);
			case MemoriaEntityType.Person p ->
				mainFrame.project.persons.get(id);
			case MemoriaEntityType.Item it ->
				mainFrame.project.items.get(id);
			case MemoriaEntityType.Location loc ->
				mainFrame.project.locations.get(id);
			case MemoriaEntityType.Plot pl ->
				mainFrame.project.plots.get(id);
			case MemoriaEntityType.Tag t ->
				mainFrame.project.tags.get(id);
			default ->
				null;
		};
	}

	private MemoriaEntityType toEntityType(AbstractEntity entity) {
		if (entity == null || entity.getId() == null) {
			return null;
		}
		long id = entity.getId();
		return switch (entity.getObjType()) {
			case SCENE ->
				new MemoriaEntityType.Scene(id);
			case PERSON ->
				new MemoriaEntityType.Person(id);
			case ITEM ->
				new MemoriaEntityType.Item(id);
			case LOCATION ->
				new MemoriaEntityType.Location(id);
			case PLOT ->
				new MemoriaEntityType.Plot(id);
			case TAG ->
				new MemoriaEntityType.Tag(id);
			default ->
				null;
		};
	}

	private void restoreSelectionFromPref() {
		String raw = mainFrame.getPref().getString(Pref.KEY.MEMORIA_SEL);
		if (raw == null || raw.isBlank() || !raw.contains(":")) {
			loadEntityCombo(null);
			return;
		}
		String[] parts = raw.split(":", 2);
		try {
			Book.TYPE type = Book.TYPE.valueOf(parts[0]);
			long id = Long.parseLong(parts[1]);
			selectType(type);
			AbstractEntity target = switch (type) {
				case SCENE ->
					mainFrame.project.scenes.get(id);
				case PERSON ->
					mainFrame.project.persons.get(id);
				case LOCATION ->
					mainFrame.project.locations.get(id);
				case ITEM ->
					mainFrame.project.items.get(id);
				case PLOT ->
					mainFrame.project.plots.get(id);
				case STRAND ->
					mainFrame.project.strands.get(id);
				case RELATION ->
					mainFrame.project.relations.get(id);
				case TAG ->
					mainFrame.project.tags.get(id);
				default ->
					null;
			};
			loadEntityCombo(target);
		} catch (Exception ex) {
			loadEntityCombo(null);
		}
	}

	private void saveSelectionToPref() {
		if (currentEntity == null || currentEntity.getId() == null) {
			return;
		}
		mainFrame.getPref().setString(Pref.KEY.MEMORIA_SEL,
				currentEntity.getObjType() + ":" + currentEntity.getId());
	}

	private void onExportPng(ActionEvent e) {
		JFileChooser chooser = new JFileChooser();
		chooser.setFileFilter(new FileNameExtensionFilter("PNG", "png"));
		if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File file = chooser.getSelectedFile();
		if (!file.getName().toLowerCase().endsWith(".png")) {
			file = new File(file.getParentFile(), file.getName() + ".png");
		}
		try {
			canvas.exportPng(file);
		} catch (IOException ex) {
			LOG.err("MemoriaPanel.onExportPng", ex);
			JOptionPane.showMessageDialog(this, ex.getMessage(), "PNG", JOptionPane.ERROR_MESSAGE);
		}
	}

	@Override
	public void modelPropertyChange(PropertyChangeEvent evt) {
		String prop = evt.getPropertyName();
		if (prop == null) {
			return;
		}
		if (prop.startsWith("Scene")
				|| prop.startsWith("Person")
				|| prop.startsWith("Location")
				|| prop.startsWith("Item")
				|| prop.startsWith("Plot")
				|| prop.startsWith("Strand")
				|| prop.startsWith("Relation")
				|| prop.startsWith("Tag")) {
			iconCache.clear();
			loadEntityCombo(currentEntity);
			refreshGraph();
		}
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//empty
	}

	private record EntityItem(Book.TYPE type) {

		@Override
		public String toString() {
			return type.toString();
		}
	}

	private static final class DummyEntity extends AbstractEntity {

		DummyEntity(String name) {
			super(Book.TYPE.NONE, "000");
			setName(name);
		}

		@Override
		public Book.TYPE getObjType() {
			return Book.TYPE.NONE;
		}

		@Override
		public javax.swing.Icon getIcon() {
			return null;
		}

		@Override
		public AbstractEntity copyTo(MainFrame m) {
			return this;
		}
	}

	private static final class EntityCellRenderer extends DefaultListCellRenderer {

		@Override
		public Component getListCellRendererComponent(
				JList<?> list,
				Object value,
				int index,
				boolean isSelected,
				boolean cellHasFocus) {
			super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
			if (value instanceof AbstractEntity entity) {
				String fullName = entity.getFullName();
				setText(fullName != null && !fullName.isBlank() ? fullName : entity.getName());
				setIcon(entity.getIcon());
			} else if (value == null) {
				setText("");
				setIcon(null);
			}
			return this;
		}
	}

	private static final class EntityTypeCellRenderer extends DefaultListCellRenderer {

		@Override
		public Component getListCellRendererComponent(
				JList<?> list,
				Object value,
				int index,
				boolean isSelected,
				boolean cellHasFocus) {
			super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
			Book.TYPE type = switch (value) {
				case EntityItem item ->
					item.type();
				case Book.TYPE t ->
					t;
				default ->
					null;
			};
			if (type != null) {
				String key = type.toString();
				String label = I18N.getMsg(key);
				setText(label != null && !label.isBlank() ? label : key);
				setIcon(Book.getIcon(type));
			} else {
				setText("");
				setIcon(null);
			}
			return this;
		}
	}

}
