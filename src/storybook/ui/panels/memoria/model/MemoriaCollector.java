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
package storybook.ui.panels.memoria.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import storybook.db.abs.AbstractEntity;
import storybook.db.book.Book;
import storybook.db.item.Item;
import storybook.db.location.Location;
import storybook.db.person.Person;
import storybook.db.plot.Plot;
import storybook.db.relation.Relation;
import storybook.db.scene.Scene;
import storybook.db.scene.Scenes;
import storybook.db.strand.Strand;
import storybook.db.tag.Tag;
import storybook.ui.frames.MainFrame;

/**
 * Collecte les entités liées à une entité centrale pour alimenter {@link MemoriaLayout}, sans
 * dépendance à JUNG.
 */
public final class MemoriaCollector {

	public record FilterOptions(
			boolean scenes,
			boolean persons,
			boolean locations,
			boolean items,
			boolean plots,
			boolean strands,
			boolean relations) {

		public static FilterOptions all() {
			return new FilterOptions(true, true, true, true, true, true, true);
		}
	}

	private final MainFrame mainFrame;

	public MemoriaCollector(MainFrame mainFrame) {
		this.mainFrame = Objects.requireNonNull(mainFrame, "mainFrame");
	}

	public List<MemoriaLayout.CategoryBucket> collect(AbstractEntity center, FilterOptions filters) {
		if (center == null || mainFrame.project == null) {
			return List.of();
		}
		FilterOptions active = filters != null ? filters : FilterOptions.all();
		Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets = initBuckets();

		switch (center.getObjType()) {
			case ITEM ->
				collectFromScenes(center, mainFrame.project.scenes.findBy((Item) center), active, buckets, true);
			case LOCATION ->
				collectFromScenes(center, mainFrame.project.scenes.findBy((Location) center), active, buckets, true);
			case PERSON ->
				collectFromScenes(center, mainFrame.project.scenes.findBy((Person) center), active, buckets, true);
			case PLOT ->
				collectFromScenes(center, mainFrame.project.scenes.findBy((Plot) center), active, buckets, false);
			case STRAND ->
				collectFromScenes(center, mainFrame.project.scenes.findBy((Strand) center), active, buckets, false);
			case TAG ->
				collectSceneBucket(center, mainFrame.project.scenes.findBy((Tag) center), active, buckets);
			case RELATION ->
				collectFromRelation(center, (Relation) center, active, buckets);
			case SCENE ->
				collectFromScene(center, (Scene) center, active, buckets);
			default -> {
				// Type non géré
			}
		}

		List<MemoriaLayout.CategoryBucket> result = new ArrayList<>();
		for (Map.Entry<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> entry : buckets.entrySet()) {
			if (!entry.getValue().isEmpty()) {
				result.add(new MemoriaLayout.CategoryBucket(
						entry.getKey(),
						null,
						List.copyOf(entry.getValue().values())));
			}
		}
		return List.copyOf(result);
	}

	private Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> initBuckets() {
		Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> map = new EnumMap<>(MemoriaEntityType.Category.class);
		for (MemoriaEntityType.Category category : MemoriaEntityType.Category.values()) {
			map.put(category, new LinkedHashMap<>());
		}
		return map;
	}

	private void collectSceneBucket(
			AbstractEntity center,
			List<Scene> scenes,
			FilterOptions filters,
			Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets) {
		if (!filters.scenes() || scenes == null) {
			return;
		}
		for (Scene scene : scenes) {
			addEntity(center, scene, MemoriaEntityType.Category.SCENE, buckets);
		}
	}

	private void collectFromScenes(
			AbstractEntity center,
			List<Scene> scenes,
			FilterOptions filters,
			Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets,
			boolean includeRelations) {
		List<Scene> safeScenes = scenes != null ? scenes : List.of();
		collectSceneBucket(center, safeScenes, filters, buckets);

		if (filters.items()) {
			for (Scene scene : safeScenes) {
				for (Item item : scene.getItems()) {
					addEntity(center, item, MemoriaEntityType.Category.ITEM, buckets);
				}
			}
		}
		if (filters.locations()) {
			for (Scene scene : safeScenes) {
				for (Location location : scene.getLocations()) {
					addEntity(center, location, MemoriaEntityType.Category.LOCATION, buckets);
				}
			}
		}
		if (filters.persons()) {
			for (Scene scene : safeScenes) {
				for (Person person : scene.getPersons()) {
					addEntity(center, person, MemoriaEntityType.Category.PERSON, buckets);
				}
			}
		}
		if (filters.plots()) {
			for (Scene scene : safeScenes) {
				for (Plot plot : scene.getPlots()) {
					addEntity(center, plot, MemoriaEntityType.Category.PLOT, buckets);
				}
			}
		}
		if (filters.strands()) {
			for (Scene scene : safeScenes) {
				if (scene.getStrand() != null) {
					addEntity(center, scene.getStrand(), MemoriaEntityType.Category.STRAND, buckets);
				}
				for (Strand strand : scene.getStrands()) {
					addEntity(center, strand, MemoriaEntityType.Category.STRAND, buckets);
				}
			}
		}
		if (includeRelations && filters.relations()) {
			for (Relation relation : mainFrame.project.relations.find(center)) {
				addEntity(center, relation, MemoriaEntityType.Category.RELATION, buckets);
			}
		}
	}

	private void collectFromRelation(
			AbstractEntity center,
			Relation relation,
			FilterOptions filters,
			Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets) {
		collectSceneBucket(center, mainFrame.project.scenes.findBy(relation), filters, buckets);
		if (filters.items()) {
			for (Item item : relation.getItems()) {
				addEntity(center, item, MemoriaEntityType.Category.ITEM, buckets);
			}
		}
		if (filters.locations()) {
			for (Location location : relation.getLocations()) {
				addEntity(center, location, MemoriaEntityType.Category.LOCATION, buckets);
			}
		}
		if (filters.persons()) {
			for (Person person : relation.getPersons()) {
				addEntity(center, person, MemoriaEntityType.Category.PERSON, buckets);
			}
		}
	}

	private void collectFromScene(
			AbstractEntity center,
			Scene scene,
			FilterOptions filters,
			Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets) {
		List<Scene> neighborScenes = new ArrayList<>();
		List<Scene> allScenes = Scenes.find(mainFrame);
		int idx = allScenes.indexOf(scene);
		if (idx > 0) {
			neighborScenes.add(allScenes.get(idx - 1));
		}
		if (idx >= 0 && idx < allScenes.size() - 1) {
			neighborScenes.add(allScenes.get(idx + 1));
		}
		collectSceneBucket(center, neighborScenes, filters, buckets);

		if (filters.items()) {
			for (Item item : scene.getItems()) {
				addEntity(center, item, MemoriaEntityType.Category.ITEM, buckets);
			}
		}
		if (filters.locations()) {
			for (Location location : scene.getLocations()) {
				addEntity(center, location, MemoriaEntityType.Category.LOCATION, buckets);
			}
		}
		if (filters.persons()) {
			for (Person person : scene.getPersons()) {
				addEntity(center, person, MemoriaEntityType.Category.PERSON, buckets);
			}
		}
		if (filters.plots()) {
			for (Plot plot : scene.getPlots()) {
				addEntity(center, plot, MemoriaEntityType.Category.PLOT, buckets);
			}
		}
		if (filters.strands()) {
			if (scene.getStrand() != null) {
				addEntity(center, scene.getStrand(), MemoriaEntityType.Category.STRAND, buckets);
			}
			for (Strand strand : scene.getStrands()) {
				addEntity(center, strand, MemoriaEntityType.Category.STRAND, buckets);
			}
		}
	}

	private void addEntity(
			AbstractEntity center,
			AbstractEntity candidate,
			MemoriaEntityType.Category category,
			Map<MemoriaEntityType.Category, Map<String, MemoriaLayout.LeafSpec>> buckets) {
		if (candidate == null || candidate.getId() == null) {
			return;
		}
		if (candidate.getObjType() == center.getObjType() && Objects.equals(candidate.getId(), center.getId())) {
			return;
		}
		MemoriaEntityType type = toEntityType(candidate);
		if (type == null) {
			return;
		}
		Map<String, MemoriaLayout.LeafSpec> bucket = buckets.get(category);
		if (bucket == null) {
			return;
		}
		bucket.putIfAbsent(type.nodeKeyGet(), new MemoriaLayout.LeafSpec(
				type,
				candidate.getName(),
				MemoriaNode.defaultIconKeyGet(type)));
	}

	private MemoriaEntityType toEntityType(AbstractEntity entity) {
		long id = entity.getId();
		Book.TYPE objType = entity.getObjType();
		return switch (objType) {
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
}
