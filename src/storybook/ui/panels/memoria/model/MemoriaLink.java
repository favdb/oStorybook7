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

import java.util.Objects;

/**
 * Lien non orienté par défaut entre deux nœuds de la vue en étoile Memoria (centre -> ancre 16x16
 * ou ancre -> feuille 32x32).
 */
public final class MemoriaLink {

	public enum Style {
		SOLID,
		DASHED,
		HIGHLIGHTED
	}

	private final String sourceId;
	private final String targetId;
	private Style style;

	public MemoriaLink(String sourceId, String targetId) {
		this(sourceId, targetId, Style.SOLID);
	}

	public MemoriaLink(String sourceId, String targetId, Style style) {
		this.sourceId = Objects.requireNonNull(sourceId, "sourceId");
		this.targetId = Objects.requireNonNull(targetId, "targetId");
		this.style = style != null ? style : Style.SOLID;
	}

	public String sourceIdGet() {
		return sourceId;
	}

	public String targetIdGet() {
		return targetId;
	}

	public Style styleGet() {
		return style;
	}

	public void styleSet(Style style) {
		this.style = style != null ? style : Style.SOLID;
	}

	public boolean involvesGet(String nodeId) {
		if (nodeId == null) {
			return false;
		}
		return sourceId.equals(nodeId) || targetId.equals(nodeId);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof MemoriaLink other)) {
			return false;
		}
		return sourceId.equals(other.sourceId)
				&& targetId.equals(other.targetId)
				&& style == other.style;
	}

	@Override
	public int hashCode() {
		return Objects.hash(sourceId, targetId, style);
	}

}
