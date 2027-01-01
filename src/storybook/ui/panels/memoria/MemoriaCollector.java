/*
 * oStorybook: Open Source software for novelists and authors.
 * Original idea 2008 - 2012 Martin Mustun
 * Copyright (C) 2026 Favdb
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
import storybook.db.scene.Scene;
import storybook.db.scene.Scenes;
import storybook.db.strand.Strand;
import storybook.db.tag.Tag;
import storybook.project.Project;
import storybook.ui.frames.MainFrame;

/**
 * Collect entities associated with a central entity to populate {@link MemoriaLayout}.
 */
public final class MemoriaCollector {

	public record FilterOpt(
			boolean scenes,
			boolean persons,
			boolean locations,
			boolean items,
			boolean plots,
			boolean strands) {

		public static FilterOpt all() {
			return new FilterOpt(true, true, true, true, true, true);
		}
	}

	private final MainFrame mainFrame;
	private final Project project;

	public MemoriaCollector(MainFrame mainFrame) {
		this.mainFrame = Objects.requireNonNull(mainFrame, "mainFrame");
		this.project = mainFrame.project;
	}

	public List<MemoriaLayout.CATBucket> collect(AbstractEntity center, FilterOpt filters) {
		if (center == null || project == null) {
			return List.of();
		}
		FilterOpt active = filters != null ? filters : FilterOpt.all();
		Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> buckets = initBuckets();

		switch (center.getObjType()) {
			case ITEM ->
				collectFromScenes(center,
						project.scenes.findBy((Item) center), active, buckets);
			case LOCATION ->
				collectFromScenes(center,
						project.scenes.findBy((Location) center), active, buckets);
			case PERSON ->
				collectFromScenes(center,
						project.scenes.findBy((Person) center), active, buckets);
			case PLOT ->
				collectFromScenes(center,
						project.scenes.findBy((Plot) center), active, buckets);
			case STRAND ->
				collectFromScenes(center,
						project.scenes.findBy((Strand) center), active, buckets);
			case TAG ->
				collectSceneBucket(center,
						project.scenes.findBy((Tag) center), active, buckets);
			case SCENE ->
				collectFromScene(center, (Scene) center, active, buckets);
			default -> {
				// Type non géré
			}
		}

		List<MemoriaLayout.CATBucket> result = new ArrayList<>();
		for (Map.Entry<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> entry : buckets.entrySet()) {
			if (!entry.getValue().isEmpty()) {
				result.add(new MemoriaLayout.CATBucket(
						entry.getKey(),
						null,
						List.copyOf(entry.getValue().values())));
			}
		}
		return List.copyOf(result);
	}

	private Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> initBuckets() {
		Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> map
				= new EnumMap<>(MemoriaEntityType.CAT.class);
		for (MemoriaEntityType.CAT category : MemoriaEntityType.CAT.values()) {
			map.put(category, new LinkedHashMap<>());
		}
		return map;
	}

	private void collectSceneBucket(AbstractEntity center, List<Scene> scenes,
			FilterOpt filters,
			Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> buckets) {
		if (!filters.scenes() || scenes == null) {
			return;
		}
		for (Scene scene : scenes) {
			addEntity(center, scene, MemoriaEntityType.CAT.SCENE, buckets);
		}
	}

	private void collectFromScenes(AbstractEntity center, List<Scene> scenes,
			FilterOpt filters,
			Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> buckets) {
		List<Scene> safeScenes = scenes != null ? scenes : List.of();
		collectSceneBucket(center, safeScenes, filters, buckets);

		if (filters.items()) {
			for (Scene scene : safeScenes) {
				for (Item item : scene.getItems()) {
					addEntity(center, item, MemoriaEntityType.CAT.ITEM, buckets);
				}
			}
		}
		if (filters.locations()) {
			for (Scene scene : safeScenes) {
				for (Location location : scene.getLocations()) {
					addEntity(center, location, MemoriaEntityType.CAT.LOCATION, buckets);
				}
			}
		}
		if (filters.persons()) {
			for (Scene scene : safeScenes) {
				for (Person person : scene.getPersons()) {
					addEntity(center, person, MemoriaEntityType.CAT.PERSON, buckets);
				}
			}
		}
		if (filters.plots()) {
			for (Scene scene : safeScenes) {
				for (Plot plot : scene.getPlots()) {
					addEntity(center, plot, MemoriaEntityType.CAT.PLOT, buckets);
				}
			}
		}
		if (filters.strands()) {
			for (Scene scene : safeScenes) {
				if (scene.getStrand() != null) {
					addEntity(center, scene.getStrand(), MemoriaEntityType.CAT.STRAND, buckets);
				}
				for (Strand strand : scene.getStrands()) {
					addEntity(center, strand, MemoriaEntityType.CAT.STRAND, buckets);
				}
			}
		}
	}

	private void collectFromScene(AbstractEntity center, Scene scene,
			FilterOpt filters,
			Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> buckets) {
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
				addEntity(center, item, MemoriaEntityType.CAT.ITEM, buckets);
			}
		}
		if (filters.locations()) {
			for (Location location : scene.getLocations()) {
				addEntity(center, location, MemoriaEntityType.CAT.LOCATION, buckets);
			}
		}
		if (filters.persons()) {
			for (Person person : scene.getPersons()) {
				addEntity(center, person, MemoriaEntityType.CAT.PERSON, buckets);
			}
		}
		if (filters.plots()) {
			for (Plot plot : scene.getPlots()) {
				addEntity(center, plot, MemoriaEntityType.CAT.PLOT, buckets);
			}
		}
		if (filters.strands()) {
			if (scene.getStrand() != null) {
				addEntity(center, scene.getStrand(), MemoriaEntityType.CAT.STRAND, buckets);
			}
			for (Strand strand : scene.getStrands()) {
				addEntity(center, strand, MemoriaEntityType.CAT.STRAND, buckets);
			}
		}
	}

	private void addEntity(AbstractEntity center, AbstractEntity candidate,
			MemoriaEntityType.CAT category,
			Map<MemoriaEntityType.CAT, Map<String, MemoriaLayout.LEAF>> buckets) {
		if (candidate == null || candidate.getId() == null) {
			return;
		}
		if (candidate.getObjType() == center.getObjType()
				&& Objects.equals(candidate.getId(), center.getId())) {
			return;
		}
		MemoriaEntityType type = toEntityType(candidate);
		if (type == null) {
			return;
		}
		Map<String, MemoriaLayout.LEAF> bucket = buckets.get(category);
		if (bucket == null) {
			return;
		}
		bucket.putIfAbsent(type.nodeKeyGet(), new MemoriaLayout.LEAF(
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
