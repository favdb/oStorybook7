/*
 * Copyright (C) 2020 favdb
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
package resources.icons;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import resources.MainResources;
import storybook.App;
import storybook.Pref;
import storybook.tools.LOG;
import storybook.tools.file.EnvUtil;

/**
 * Utility class for Icons.
 *
 * @author favdb
 */
public final class IconUtil {

	private IconUtil() {
		// empty
	}

	private static final String DIR = "icons/";
	private static final String MINI = "mini/";
	private static final String SMALL = "png/";
	private static final String LARGE = "png/";

	public enum STATE {
		EMPTY(SMALL + "empty"),
		ERROR(SMALL + "error"),
		OK(SMALL + "ok"),
		UNKNOWN(SMALL + "unknown"),
		WARNING(SMALL + "warning"),
		INFO(SMALL + "info");

		private final Icon icon;

		STATE(String iconKey) {
			this.icon = loadIconFromNormalizedPath(normalizeIconPath(iconKey, SMALL));
		}

		public Icon getIcon() {
			return icon;
		}
	}

	private static int defSize = 16;
	private static ImageIcon fallbackIcon;

	public static void setDefSize() {
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int s = screenSize.width;
		try {
			s = App.pref.getInteger(Pref.KEY.ICON_SCREEN);
		} catch (Exception ex) {
			// ignore
		}
		if (s != screenSize.width) {
			defSize = 16;
		} else {
			int n = 1;
			try {
				n = App.pref.getInteger(Pref.KEY.ICON_SIZE);
			} catch (Exception ex) {
				n = 1;
			}
			defSize = 16 + (n * 8);
		}
	}

	public static int getDefSize() {
		return defSize;
	}

	public static Dimension getDefDim() {
		return new Dimension(defSize, defSize);
	}

	private static void iconNull(String path) {
		LOG.err("icon " + path + " not found");
	}

	private static synchronized ImageIcon getFallbackIcon() {
		if (fallbackIcon == null) {
			int size = Math.max(16, defSize);
			BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			fallbackIcon = new ImageIcon(img);
		}
		return fallbackIcon;
	}

	private static String normalizeIconPath(String key, String defaultSubdir) {
		String normalized = (key == null ? "" : key.trim())
				.toLowerCase(Locale.ROOT)
				.replace('\\', '/')
				.replace('.', '/');

		if (normalized.startsWith("resources/")) {
			normalized = normalized.substring("resources/".length());
		}
		if (normalized.startsWith(DIR)) {
			normalized = normalized.substring(DIR.length());
		}
		while (normalized.contains("//")) {
			normalized = normalized.replace("//", "/");
		}

		boolean hasSubdir = normalized.startsWith(SMALL)
				|| normalized.startsWith(LARGE)
				|| normalized.startsWith(MINI);
		boolean hasExt = normalized.endsWith(".png")
				|| normalized.endsWith(".jpg")
				|| normalized.endsWith(".jpeg")
				|| normalized.endsWith(".gif");

		StringBuilder sb = new StringBuilder(DIR);
		if (!hasSubdir && defaultSubdir != null && !defaultSubdir.isEmpty()) {
			sb.append(defaultSubdir);
		}
		sb.append(normalized);
		if (!hasExt) {
			sb.append(".png");
		}
		return sb.toString();
	}

	private static File resolveExternalFile(String normalizedPath) {
		String fullPath = (EnvUtil.getUserDir()
				+ File.separator + "resources" + File.separator + normalizedPath)
				.replace("/", File.separator);
		return new File(fullPath);
	}

	private static ImageIcon loadIconFromNormalizedPath(String normalizedPath) {
		File file = resolveExternalFile(normalizedPath);
		if (file.exists()) {
			return new ImageIcon(file.getAbsolutePath());
		}
		URL imgURL = MainResources.class.getResource(normalizedPath);
		if (imgURL != null) {
			return new ImageIcon(imgURL);
		}
		iconNull(normalizedPath);
		return getFallbackIcon();
	}

	private static ImageIcon asImageIcon(Icon icon) {
		if (icon instanceof ImageIcon imageIcon) {
			return imageIcon;
		}
		if (icon == null) {
			return getFallbackIcon();
		}
		int w = Math.max(1, icon.getIconWidth());
		int h = Math.max(1, icon.getIconHeight());
		BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = bi.createGraphics();
		try {
			icon.paintIcon(null, g2, 0, 0);
		} finally {
			g2.dispose();
		}
		return new ImageIcon(bi);
	}

	public static Icon getIconMini(String key) {
		return loadIconFromNormalizedPath(normalizeIconPath(key, MINI));
	}

	public static Icon getIconSmall(ICONS.K key) {
		return getIconSmall(key != null ? key.toString() : ICONS.K.UNKNOWN.toString());
	}

	public static Icon getIconSmall(String key) {
		Icon ic = loadIconFromNormalizedPath(normalizeIconPath(key, SMALL));
		return resizeIcon(asImageIcon(ic), defSize);
	}

	public static Icon getIconLarge(String subpath, String key) {
		String combined = (subpath == null || subpath.isEmpty())
				? key
				: subpath + "/" + key;
		return loadIconFromNormalizedPath(normalizeIconPath(combined, LARGE));
	}

	public static Icon getIconLarge(ICONS.K key) {
		return getIcon(key, getDefSize() * 2);
	}

	public static Icon getIconLarge(ICONS.K key, int size) {
		return getIcon(key, size);
	}

	public static Icon getIcon(ICONS.K key) {
		ICONS.K safeKey = key != null ? key : ICONS.K.UNKNOWN;
		return loadIconFromNormalizedPath(normalizeIconPath(safeKey.toString(), LARGE));
	}

	public static Icon getIcon(String key) {
		return loadIconFromNormalizedPath(normalizeIconPath(key, LARGE));
	}

	public static Icon getIcon(ICONS.K key, int size) {
		Icon ic = getIcon(key);
		if (size <= 0) {
			return ic;
		}
		return resizeIcon(asImageIcon(ic), size);
	}

	public static Icon getIcon(String key, int size) {
		Icon ic = getIcon(key);
		if (size <= 0) {
			return ic;
		}
		return resizeIcon(asImageIcon(ic), size);
	}

	public static Icon getIcon(String key, Dimension size) {
		if (size == null) {
			return getIcon(key);
		}
		return getIcon(key, size.width, size.height);
	}

	public static Icon getIcon(String key, int width, int height) {
		ImageIcon icon = loadIconFromNormalizedPath(normalizeIconPath(key, LARGE));
		return resizeIcon(icon, width, height);
	}

	public static String getIconLink(ICONS.K key) {
		ICONS.K safeKey = key != null ? key : ICONS.K.UNKNOWN;
		String path = normalizeIconPath(safeKey.toString(), LARGE);
		File f = resolveExternalFile(path);
		if (!f.exists()) {
			return DIR + "unknown.png";
		}
		return f.getAbsolutePath();
	}

	public static Icon getJpegIcon(String subpath, String key) {
		String combined = (subpath == null || subpath.isEmpty()) ? key : subpath + "/" + key;
		return getJpeg(normalizeMediaPath(combined, ".jpeg"), defSize * 3);
	}

	public static Icon getJpegIcon(String key) {
		return getJpeg(normalizeMediaPath(key, ".jpeg"), defSize * 4);
	}

	private static String normalizeMediaPath(String key, String ext) {
		String normalized = (key == null ? "" : key.trim())
				.toLowerCase(Locale.ROOT)
				.replace('\\', '/')
				.replace('.', '/');
		if (normalized.startsWith("resources/")) {
			normalized = normalized.substring("resources/".length());
		}
		if (!normalized.startsWith(DIR)) {
			normalized = DIR + normalized;
		}
		if (!normalized.endsWith(ext)) {
			normalized = normalized + ext;
		}
		return normalized;
	}

	public static Icon getJpeg(String path, int z) {
		ImageIcon icon = loadIconFromNormalizedPath(path);
		return resizeIcon(icon, z);
	}

	public static Dimension getDimension(String key) {
		Icon icon = getIcon(key);
		return new Dimension(icon.getIconWidth(), icon.getIconHeight());
	}

	public static Dimension getDimension(ICONS.K key) {
		Icon icon = getIcon(key);
		return new Dimension(icon.getIconWidth(), icon.getIconHeight());
	}

	public static ImageIcon getImageIcon(String resourceKey) {
		return getImageIcon(resourceKey, null);
	}

	public static ImageIcon getImageIcon(String key, Dimension size) {
		//LOG.trace("getImageIcon(key=" + key + ", size=" + size + ")");
		if (size != null) {
			return asImageIcon(getIcon(key, size.width, size.height));
		}
		return asImageIcon(getIcon(key));
	}

	public static ImageIcon resizeIcon(ImageIcon icon, int width, int height) {
		return resizeIcon(icon, new Dimension(width, height));
	}

	public static ImageIcon resizeIcon(ImageIcon icon, Dimension size) {
		if (icon == null || size == null || size.height <= 0 || size.width <= 0) {
			return icon;
		}
		if (icon.getIconHeight() == size.height && icon.getIconWidth() == size.width) {
			return icon;
		}
		double imageHeight = Math.max(1, icon.getIconHeight());
		double imageWidth = Math.max(1, icon.getIconWidth());
		int sw = size.width;
		int sh = size.height;
		if (imageHeight / size.height > imageWidth / size.width) {
			sw = Math.max(1, (int) Math.round(sh * imageWidth / imageHeight));
		} else {
			sh = Math.max(1, (int) Math.round(sw * imageHeight / imageWidth));
		}
		Image scaled = icon.getImage().getScaledInstance(sw, sh, Image.SCALE_SMOOTH);
		return new ImageIcon(scaled);
	}

	public static ImageIcon resizeIcon(ImageIcon icon, int size) {
		if (icon == null || size <= 0) {
			return icon;
		}
		int imageHeight = Math.max(1, icon.getIconHeight());
		if (imageHeight == size) {
			return icon;
		}
		double imageWidth = Math.max(1, icon.getIconWidth());
		int sw = Math.max(1, (int) Math.round(imageWidth * ((double) size / imageHeight)));
		Image scaled = icon.getImage().getScaledInstance(sw, size, Image.SCALE_SMOOTH);
		return new ImageIcon(scaled);
	}

	public static ImageIcon createImageIcon(Class<?> c, String path) {
		Class<?> anchor = (c != null) ? c : MainResources.class;
		String normalized = normalizeIconPath(path, LARGE);
		URL imgURL = anchor.getResource(normalized);
		if (imgURL != null) {
			return new ImageIcon(imgURL);
		}
		iconNull(normalized);
		return getFallbackIcon();
	}

	public static Image getIconImage(String key) {
		return asImageIcon(getIcon(key)).getImage();
	}

	public static Image getIconImageSmall(String key) {
		return asImageIcon(getIconSmall(key)).getImage();
	}

	public static Image getIconImageSmall(ICONS.K key) {
		return asImageIcon(getIconSmall(key)).getImage();
	}

	public static Icon getIconExternal(String filename, Dimension size) {
		ImageIcon img = new ImageIcon(filename);
		return resizeIcon(img, size);
	}

	public static Dimension getImageDimension(File file) {
		try {
			BufferedImage bimg = ImageIO.read(file);
			return bimg != null ? new Dimension(bimg.getWidth(), bimg.getHeight()) : null;
		} catch (IOException ex) {
			return null;
		}
	}

	public static ImageIcon getImageIcon(ICONS.K k, int zoom) {
		return asImageIcon(getIcon(k, zoom));
	}
}
