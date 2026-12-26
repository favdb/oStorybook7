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

import java.awt.geom.Rectangle2D;
import java.util.Objects;
import javax.swing.Icon;
import resources.icons.ICONS;

/**
 * Nœud affiché dans la vue en étoile de Memoria (centre 64x64, ancre 16x16, feuille 32x32).
 */
public final class MemoriaNode {

	public enum Tier {
		CENTER(64),
		ANCHOR(10),
		LEAF(32);

		private final int iconSize;

		Tier(int iconSize) {
			this.iconSize = iconSize;
		}

		public int iconSizeGet() {
			return iconSize;
		}
	}

	private final String id;
	private final Tier tier;
	private final MemoriaEntityType entityType;
	private final String label;
	private final ICONS.K iconKey;

	private Icon sourceIcon;
	private double x;
	private double y;
	private boolean pinned;
	private boolean hovered;
	private Rectangle2D.Double labelBounds;

	public MemoriaNode(
			String id,
			Tier tier,
			MemoriaEntityType entityType,
			String label) {
		this(id, tier, entityType, label, defaultIconKeyGet(entityType), null);
	}

	public MemoriaNode(
			String id,
			Tier tier,
			MemoriaEntityType entityType,
			String label,
			ICONS.K iconKey) {
		this(id, tier, entityType, label, iconKey, null);
	}

	public MemoriaNode(
			String id,
			Tier tier,
			MemoriaEntityType entityType,
			String label,
			ICONS.K iconKey,
			Icon sourceIcon) {
		this.id = Objects.requireNonNull(id, "id");
		this.tier = Objects.requireNonNull(tier, "tier");
		this.entityType = Objects.requireNonNull(entityType, "entityType");
		this.label = label != null ? label : "";
		this.iconKey = iconKey != null ? iconKey : defaultIconKeyGet(entityType);
		this.sourceIcon = sourceIcon;
	}

	public static ICONS.K defaultIconKeyGet(MemoriaEntityType entityType) {
		if (entityType == null) {
			return ICONS.K.UNKNOWN;
		}
		return switch (entityType.categoryGet()) {
			case SCENE ->
				ICONS.K.ENT_SCENE;
			case PERSON ->
				ICONS.K.ENT_PERSON;
			case ITEM ->
				ICONS.K.ENT_ITEM;
			case LOCATION ->
				ICONS.K.ENT_LOCATION;
			case PLOT ->
				ICONS.K.ENT_PLOT;
			case RELATION ->
				ICONS.K.ENT_RELATION;
			case STRAND ->
				ICONS.K.ENT_STRAND;
			case TAG ->
				ICONS.K.ENT_TAG;
		};
	}

	public String idGet() {
		return id;
	}

	public String keyGet() {
		return id;
	}

	public Tier tierGet() {
		return tier;
	}

	public MemoriaEntityType entityTypeGet() {
		return entityType;
	}

	public String labelGet() {
		return label;
	}

	public ICONS.K iconKeyGet() {
		return iconKey;
	}

	public Icon sourceIconGet() {
		return sourceIcon;
	}

	public void sourceIconSet(Icon sourceIcon) {
		this.sourceIcon = sourceIcon;
	}

	public int iconSizeGet() {
		return tier.iconSizeGet();
	}

	public double xGet() {
		return x;
	}

	public void xSet(double x) {
		this.x = x;
	}

	public double yGet() {
		return y;
	}

	public void ySet(double y) {
		this.y = y;
	}

	public void positionSet(double x, double y) {
		this.x = x;
		this.y = y;
	}

	public boolean pinnedGet() {
		return pinned;
	}

	public void pinnedSet(boolean pinned) {
		this.pinned = pinned;
	}

	public boolean hoveredGet() {
		return hovered;
	}

	public void hoveredSet(boolean hovered) {
		this.hovered = hovered;
	}

	public Rectangle2D.Double labelBoundsGet() {
		return labelBounds;
	}

	public void labelBoundsSet(Rectangle2D.Double labelBounds) {
		this.labelBounds = labelBounds;
	}

	public boolean pivotableGet() {
		return tier != Tier.ANCHOR;
	}

	public double distanceSqTo(double worldX, double worldY) {
		double dx = worldX - x;
		double dy = worldY - y;
		return dx * dx + dy * dy;
	}

	public boolean contains(double worldX, double worldY, double padding) {
		double radius = Math.max(8.0, iconSizeGet() / 2.0 + padding);
		return distanceSqTo(worldX, worldY) <= radius * radius;
	}

	public void resetLayoutState() {
		this.x = 0.0;
		this.y = 0.0;
		this.pinned = false;
		this.hovered = false;
		this.labelBounds = null;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof MemoriaNode other)) {
			return false;
		}
		return id.equals(other.id);
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

	@Override
	public String toString() {
		return "MemoriaNode{" + id + ", tier=" + tier + ", label='" + label + "'}";
	}
}
