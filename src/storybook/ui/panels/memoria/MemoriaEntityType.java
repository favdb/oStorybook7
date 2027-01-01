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

import i18n.I18N;
import java.util.Objects;

/**
 * Types of entities that can serve as a central hub or category in Memoria.
 */
public sealed interface MemoriaEntityType
		permits MemoriaEntityType.Scene,
		MemoriaEntityType.Person,
		MemoriaEntityType.Item,
		MemoriaEntityType.Location,
		MemoriaEntityType.Plot,
		MemoriaEntityType.Strand,
		MemoriaEntityType.Tag {

	long id();

	record Scene(long id) implements MemoriaEntityType {

	}

	record Person(long id) implements MemoriaEntityType {

	}

	record Item(long id) implements MemoriaEntityType {

	}

	record Location(long id) implements MemoriaEntityType {

	}

	record Plot(long id) implements MemoriaEntityType {

	}

	record Strand(long id) implements MemoriaEntityType {

	}

	record Tag(long id) implements MemoriaEntityType {

	}

	/**
	 * Clé de catégorie stable (utile pour les ancres et le regroupement).
	 */
	default CAT categoryGet() {
		return switch (this) {
			case Scene ignored ->
				CAT.SCENE;
			case Person ignored ->
				CAT.PERSON;
			case Item ignored ->
				CAT.ITEM;
			case Location ignored ->
				CAT.LOCATION;
			case Plot ignored ->
				CAT.PLOT;
			case Strand ignored ->
				CAT.STRAND;
			case Tag ignored ->
				CAT.TAG;
		};
	}

	/**
	 * Identifiant canonique d'un noeud (ex. "person:42").
	 */
	default String nodeKeyGet() {
		return categoryGet().name().toLowerCase() + ":" + id();
	}

	static MemoriaEntityType of(CAT category, long id) {
		Objects.requireNonNull(category, "category");
		return switch (category) {
			case SCENE ->
				new Scene(id);
			case PERSON ->
				new Person(id);
			case ITEM ->
				new Item(id);
			case LOCATION ->
				new Location(id);
			case PLOT ->
				new Plot(id);
			case STRAND ->
				new Strand(id);
			case TAG ->
				new Tag(id);
		};
	}

	public enum CAT {
		SCENE("scenes", "anchor:scene"),
		PERSON("persons", "anchor:person"),
		ITEM("items", "anchor:item"),
		LOCATION("locations", "anchor:location"),
		PLOT("plots", "anchor:plot"),
		STRAND("strands", "anchor:strand"),
		TAG("tags", "anchor:tag");

		private final String msgKey;
		private final String anchorId;

		CAT(String msgKey, String anchorId) {
			this.msgKey = msgKey;
			this.anchorId = anchorId;
		}

		public String labelGet() {
			return I18N.getMsg(msgKey);
		}

		public String anchorIdGet() {
			return anchorId;
		}
	}

}
