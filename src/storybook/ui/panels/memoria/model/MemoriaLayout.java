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
import java.util.List;
import java.util.Objects;
import javax.swing.Icon;
import resources.icons.ICONS;

/**
 * Moteur de placement sectoriel en étoile à 3 niveaux pour Memoria : centre (64x64) -> ancres de
 * catégories (16x16) -> feuilles liées (32x32).
 */
public final class MemoriaLayout {

	public record LeafSpec(
			MemoriaEntityType entityType,
			String label,
			ICONS.K iconKey) {

		public LeafSpec   {
			Objects.requireNonNull(entityType, "entityType");
			label = label != null ? label : "";
		}
	}

	public record CategoryBucket(
			MemoriaEntityType.Category category,
			ICONS.K anchorIconKey,
			List<LeafSpec> leaves) {

		public CategoryBucket   {
			Objects.requireNonNull(category, "category");
			leaves = leaves != null ? List.copyOf(leaves) : List.of();
		}
	}

	public record LayoutResult(
			List<MemoriaNode> nodes,
			List<MemoriaLink> links) {

	}

	private double radiusAnchor = 150.0;
	private double radiusLeaf = 250.0;
	private double ringStep = 78.0;
	private int maxPerRing = 10;
	private double sectorFillRatio = 0.80;

	public double radiusAnchorGet() {
		return radiusAnchor;
	}

	public void radiusAnchorSet(double radiusAnchor) {
		if (radiusAnchor > 0.0 && Double.isFinite(radiusAnchor)) {
			this.radiusAnchor = radiusAnchor;
		}
	}

	public double radiusLeafGet() {
		return radiusLeaf;
	}

	public void radiusLeafSet(double radiusLeaf) {
		if (radiusLeaf > 0.0 && Double.isFinite(radiusLeaf)) {
			this.radiusLeaf = radiusLeaf;
		}
	}

	public double ringStepGet() {
		return ringStep;
	}

	public void ringStepSet(double ringStep) {
		if (ringStep > 0.0 && Double.isFinite(ringStep)) {
			this.ringStep = ringStep;
		}
	}

	public int maxPerRingGet() {
		return maxPerRing;
	}

	public void maxPerRingSet(int maxPerRing) {
		this.maxPerRing = Math.max(1, maxPerRing);
	}

	public double sectorFillRatioGet() {
		return sectorFillRatio;
	}

	public void sectorFillRatioSet(double sectorFillRatio) {
		if (Double.isFinite(sectorFillRatio)) {
			this.sectorFillRatio = Math.clamp(sectorFillRatio, 0.20, 1.0);
		}
	}

	public LayoutResult compute(
			MemoriaEntityType centerType,
			String centerLabel,
			ICONS.K centerIconKey,
			List<CategoryBucket> buckets) {
		return compute(centerType, centerLabel, centerIconKey, null, buckets);
	}

	public LayoutResult compute(
			MemoriaEntityType centerType,
			String centerLabel,
			ICONS.K centerIconKey,
			Icon centerIcon,
			List<CategoryBucket> buckets) {
		Objects.requireNonNull(centerType, "centerType");

		List<MemoriaNode> nodes = new ArrayList<>();
		List<MemoriaLink> links = new ArrayList<>();

		ICONS.K resolvedCenterKey = centerIconKey != null
				? centerIconKey
				: MemoriaNode.defaultIconKeyGet(centerType);

		MemoriaNode center = new MemoriaNode(
				centerType.nodeKeyGet(),
				MemoriaNode.Tier.CENTER,
				centerType,
				centerLabel,
				resolvedCenterKey,
				centerIcon);
		center.positionSet(0.0, 0.0);
		nodes.add(center);

		if (buckets == null || buckets.isEmpty()) {
			return new LayoutResult(List.copyOf(nodes), List.copyOf(links));
		}

		List<CategoryBucket> nonEmpty = buckets.stream()
				.filter(b -> b != null && !b.leaves().isEmpty())
				.toList();
		if (nonEmpty.isEmpty()) {
			return new LayoutResult(List.copyOf(nodes), List.copyOf(links));
		}

		double[] weights = new double[nonEmpty.size()];
		double totalWeight = 0.0;
		for (int i = 0; i < nonEmpty.size(); i++) {
			int count = nonEmpty.get(i).leaves().size();
			weights[i] = Math.sqrt(Math.max(1, count));
			totalWeight += weights[i];
		}

		double cursorAngle = -Math.PI / 2.0; // départ à 12h
		for (int i = 0; i < nonEmpty.size(); i++) {
			CategoryBucket bucket = nonEmpty.get(i);
			double sweep = (2.0 * Math.PI) * (weights[i] / totalWeight);
			double midAngle = cursorAngle + sweep / 2.0;

			MemoriaEntityType.Category cat = bucket.category();
			String anchorId = cat.anchorIdGet();
			MemoriaEntityType anchorEntity = MemoriaEntityType.of(cat, 0L);
			ICONS.K anchorKey = bucket.anchorIconKey() != null
					? bucket.anchorIconKey()
					: MemoriaNode.defaultIconKeyGet(anchorEntity);

			MemoriaNode anchor = new MemoriaNode(
					anchorId,
					MemoriaNode.Tier.ANCHOR,
					anchorEntity,
					cat.labelGet(),
					anchorKey);
			anchor.positionSet(
					Math.cos(midAngle) * radiusAnchor,
					Math.sin(midAngle) * radiusAnchor);
			nodes.add(anchor);
			links.add(new MemoriaLink(center.idGet(), anchorId));

			placeLeavesInSector(bucket.leaves(), anchorId, cursorAngle, sweep, nodes, links);
			cursorAngle += sweep;
		}

		return new LayoutResult(List.copyOf(nodes), List.copyOf(links));
	}

	private void placeLeavesInSector(
			List<LeafSpec> leaves,
			String anchorId,
			double startAngle,
			double sweep,
			List<MemoriaNode> nodes,
			List<MemoriaLink> links) {
		int count = leaves.size();
		double usableSweep = sweep * sectorFillRatio;
		double baseAngle = startAngle + (sweep - usableSweep) / 2.0;

		for (int i = 0; i < count; i++) {
			LeafSpec leaf = leaves.get(i);
			int ringIndex = i / maxPerRing;
			int indexInRing = i % maxPerRing;
			int itemsInRing = Math.min(maxPerRing, count - ringIndex * maxPerRing);

			double angle = (itemsInRing == 1)
					? baseAngle + usableSweep / 2.0
					: baseAngle + usableSweep * ((double) indexInRing / (itemsInRing - 1));

			double radius = radiusLeaf + ringIndex * ringStep;
			MemoriaNode node = new MemoriaNode(
					leaf.entityType().nodeKeyGet(),
					MemoriaNode.Tier.LEAF,
					leaf.entityType(),
					leaf.label(),
					leaf.iconKey());
			node.positionSet(
					Math.cos(angle) * radius,
					Math.sin(angle) * radius);
			nodes.add(node);
			links.add(new MemoriaLink(anchorId, node.idGet()));
		}
	}
}
