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

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import resources.icons.ICONS;
import resources.icons.IconUtil;
import storybook.db.abs.AbstractEntity;

/**
 * Cache léger de BufferedImage pour Memoria :
 * - clé entité : "TYPE:id:size" (évite les collisions d'icônes personnalisées/couleurs)
 * - clé générique : "KEY:size" (ancres / repli ICONS.K)
 */
public final class MemoriaIconCache {

	private final Map<String, BufferedImage> cache = new ConcurrentHashMap<>();
	private int maxEntries = 512;

	public int maxEntriesGet() {
		return maxEntries;
	}

	public void maxEntriesSet(int maxEntries) {
		this.maxEntries = Math.max(64, maxEntries);
	}

	public BufferedImage imageGet(AbstractEntity entity, int size) {
		if (entity == null) {
			return imageGet(ICONS.K.UNKNOWN, size);
		}
		int safeSize = Math.max(8, size);
		String key = entity.getObjType() + ":" + entity.getId() + ":" + safeSize;
		BufferedImage existing = cache.get(key);
		if (existing != null) {
			return existing;
		}
		putIfRoom(key, scaleToSquare(entity.getIcon(), safeSize));
		return cache.get(key);
	}

	public BufferedImage imageGet(ICONS.K key, int size) {
		ICONS.K safeKey = key != null ? key : ICONS.K.UNKNOWN;
		int safeSize = Math.max(8, size);
		String cacheKey = "K:" + safeKey.name() + ":" + safeSize;
		BufferedImage existing = cache.get(cacheKey);
		if (existing != null) {
			return existing;
		}
		Icon raw = IconUtil.getIcon(safeKey, safeSize);
		putIfRoom(cacheKey, scaleToSquare(raw, safeSize));
		return cache.get(cacheKey);
	}

	public BufferedImage imageGet(MemoriaNode node) {
		Objects.requireNonNull(node, "node");
		return imageGet(node.iconKeyGet(), node.iconSizeGet());
	}

	public void clear() {
		cache.clear();
	}

	private void putIfRoom(String key, BufferedImage img) {
		if (img == null) {
			return;
		}
		if (cache.size() >= maxEntries) {
			cache.clear();
		}
		cache.put(key, img);
	}

	private BufferedImage scaleToSquare(Icon icon, int size) {
		if (icon == null) {
			return null;
		}
		BufferedImage source = toBufferedImage(icon, size);
		if (source == null) {
			return null;
		}
		if (source.getWidth() == size && source.getHeight() == size) {
			return source;
		}
		BufferedImage target = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = target.createGraphics();
		try {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			double ratio = Math.min((double) size / source.getWidth(), (double) size / source.getHeight());
			int drawW = Math.max(1, (int) Math.round(source.getWidth() * ratio));
			int drawH = Math.max(1, (int) Math.round(source.getHeight() * ratio));
			int dx = (size - drawW) / 2;
			int dy = (size - drawH) / 2;
			g2.drawImage(source, dx, dy, drawW, drawH, null);
		} finally {
			g2.dispose();
		}
		return target;
	}

	private BufferedImage toBufferedImage(Icon icon, int fallbackSize) {
		if (icon instanceof ImageIcon imageIcon) {
			Image img = imageIcon.getImage();
			if (img instanceof BufferedImage bi) {
				return bi;
			}
			int w = (img != null && img.getWidth(null) > 0) ? img.getWidth(null) : Math.max(1, icon.getIconWidth());
			int h = (img != null && img.getHeight(null) > 0) ? img.getHeight(null) : Math.max(1, icon.getIconHeight());
			if (w <= 0 || h <= 0) {
				w = fallbackSize;
				h = fallbackSize;
			}
			BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g2 = bi.createGraphics();
			try {
				g2.drawImage(img, 0, 0, null);
			} finally {
				g2.dispose();
			}
			return bi;
		}
		int w = icon.getIconWidth() > 0 ? icon.getIconWidth() : fallbackSize;
		int h = icon.getIconHeight() > 0 ? icon.getIconHeight() : fallbackSize;
		BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = bi.createGraphics();
		try {
			icon.paintIcon(null, g2, 0, 0);
		} finally {
			g2.dispose();
		}
		return bi;
	}
}