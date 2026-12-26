/*
 * oStorybook: Open Source software for novelists and authors.
 * Original idea 2008 - 2012 Martin Mustun
 * (C) 2026 Favdb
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

import i18n.I18N;
import java.util.Objects;

/**
 * Types d'entités pouvant servir de pivot central ou de catégorie dans Memoria.
 */
public sealed interface MemoriaEntityType
		permits MemoriaEntityType.Scene,
		MemoriaEntityType.Person,
		MemoriaEntityType.Item,
		MemoriaEntityType.Location,
		MemoriaEntityType.Plot,
		MemoriaEntityType.Relation,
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

	record Relation(long id) implements MemoriaEntityType {

	}

	record Strand(long id) implements MemoriaEntityType {

	}

	record Tag(long id) implements MemoriaEntityType {

	}

	/**
	 * Clé de catégorie stable (utile pour les ancres 16x16 et le regroupement).
	 */
	default Category categoryGet() {
		return switch (this) {
			case Scene ignored ->
				Category.SCENE;
			case Person ignored ->
				Category.PERSON;
			case Item ignored ->
				Category.ITEM;
			case Location ignored ->
				Category.LOCATION;
			case Plot ignored ->
				Category.PLOT;
			case Relation ignored ->
				Category.RELATION;
			case Strand ignored ->
				Category.STRAND;
			case Tag ignored ->
				Category.TAG;
		};
	}

	/**
	 * Identifiant canonique d'un noeud (ex. "person:42").
	 */
	default String nodeKeyGet() {
		return categoryGet().name().toLowerCase() + ":" + id();
	}

	static MemoriaEntityType of(Category category, long id) {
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
			case RELATION ->
				new Relation(id);
			case STRAND ->
				new Strand(id);
			case TAG ->
				new Tag(id);
		};
	}

	public enum Category {
		SCENE("scenes", "anchor:scene"),
		PERSON("persons", "anchor:person"),
		ITEM("items", "anchor:item"),
		LOCATION("locations", "anchor:location"),
		PLOT("plots", "anchor:plot"),
		RELATION("relations", "anchor:relation"),
		STRAND("strands", "anchor:strand"),
		TAG("tags", "anchor:tag");

		private final String msgKey;
		private final String anchorId;

		Category(String msgKey, String anchorId) {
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
