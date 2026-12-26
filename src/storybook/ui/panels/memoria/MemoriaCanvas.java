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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.JPanel;
import resources.icons.IconUtil;
import storybook.ui.panels.memoria.model.MemoriaIconCache;
import storybook.ui.panels.memoria.model.MemoriaLink;
import storybook.ui.panels.memoria.model.MemoriaNode;
import storybook.ui.panels.memoria.model.VwportState;

/**
 * Zone de dessin interactive de la vue en étoile Memoria (rendu Swing/Graphics2D).
 */
public final class MemoriaCanvas extends JPanel {

	private static final Color BG_COLOR = new Color(0xF7, 0xF8, 0xFA),
			LINK_SOLID = new Color(0x9A, 0xA5, 0xB1),
			LINK_DASHED = new Color(0xB8, 0xC0, 0xC8),
			LINK_HIGHLIGHT = new Color(0x25, 0x63, 0xEB),
			LABEL_BG = new Color(0xFF, 0xFF, 0xFF, 0xD8),
			LABEL_FG = new Color(0x1F, 0x29, 0x37),
			ANCHOR_FILL = new Color(0xE5, 0xE7, 0xEB),
			ANCHOR_BORDER = new Color(0x6B, 0x72, 0x80);

	private static final Stroke STROKE_SOLID = new BasicStroke(1.5f),
			STROKE_HIGHLIGHT = new BasicStroke(2.4f),
			STROKE_DASHED = new BasicStroke(1.2f, BasicStroke.CAP_BUTT,
					BasicStroke.JOIN_MITER, 10f,
					new float[]{4f, 4f}, 0f);

	private final MemoriaIconCache iconCache;
	private final VwportState vwport = new VwportState();

	private List<MemoriaNode> nodes = List.of();
	private List<MemoriaLink> links = List.of();
	private Map<String, MemoriaNode> nodeById = Map.of();

	private BiFunction<MemoriaNode, Integer, BufferedImage> iconProv;
	private Function<MemoriaNode, String> tooltipProv;
	private Consumer<MemoriaNode> nodeClickListener;

	private MemoriaNode hovNode;
	private MemoriaNode selNode;
	private MemoriaNode dragNode;

	private boolean panning;
	private Point dragStScreen;
	private double dragStPanX;
	private double dragStPanY;

	public MemoriaCanvas(MemoriaIconCache iconCache) {
		this.iconCache = iconCache;
		setBackground(BG_COLOR);
		setOpaque(true);
		installListeners();
	}

	private void installListeners() {
		MouseAdapter adapter = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				requestFocusInWindow();
				Point pt = e.getPoint();
				MemoriaNode hit = hitTest(pt);
				if (e.getButton() == MouseEvent.BUTTON1) {
					if (hit != null && hit.tierGet() != MemoriaNode.Tier.ANCHOR) {
						dragNode = hit;
						selNode = hit;
						repaint();
						return;
					}
					panning = true;
					dragStScreen = pt;
					dragStPanX = vwport.panXGet();
					dragStPanY = vwport.panYGet();
				} else if (e.getButton() == MouseEvent.BUTTON2
						|| e.getButton() == MouseEvent.BUTTON3) {
					panning = true;
					dragStScreen = pt;
					dragStPanX = vwport.panXGet();
					dragStPanY = vwport.panYGet();
				}
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (dragNode != null) {
					MemoriaNode released = dragNode;
					dragNode = null;
					Point2D.Double world = vwport.screenToWorld(e.getPoint(),
							getWidth(), getHeight());
					if (released.contains(world.x, world.y, 4.0)
							&& nodeClickListener != null) {
						nodeClickListener.accept(released);
					}
					repaint();
				}
				panning = false;
				dragStScreen = null;
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (dragNode != null) {
					Point2D.Double world = vwport.screenToWorld(e.getPoint(),
							getWidth(), getHeight());
					dragNode.positionSet(world.x, world.y);
					dragNode.pinnedSet(true);
					repaint();
					return;
				}
				if (panning && dragStScreen != null) {
					double dx = e.getX() - dragStScreen.x;
					double dy = e.getY() - dragStScreen.y;
					vwport.panXSet(dragStPanX + dx);
					vwport.panYSet(dragStPanY + dy);
					repaint();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e) {
				MemoriaNode hit = hitTest(e.getPoint());
				if (!Objects.equals(hit, hovNode)) {
					if (hovNode != null) {
						hovNode.hoveredSet(false);
					}
					hovNode = hit;
					if (hovNode != null) {
						hovNode.hoveredSet(true);
					}
					setToolTipText(tooltipProv != null
							&& hit != null ? tooltipProv.apply(hit) : null);
					repaint();
				}
			}

			@Override
			public void mouseExited(MouseEvent e) {
				if (hovNode != null) {
					hovNode.hoveredSet(false);
					hovNode = null;
					setToolTipText(null);
					repaint();
				}
			}

			@Override
			public void mouseWheelMoved(MouseWheelEvent e) {
				double factor = e.getWheelRotation() < 0 ? 1.12 : 1.0 / 1.12;
				vwport.zoomAt(e.getPoint(), factor, getWidth(), getHeight());
				repaint();
			}
		};

		addMouseListener(adapter);
		addMouseMotionListener(adapter);
		addMouseWheelListener(adapter);
	}

	public void iconProvSet(BiFunction<MemoriaNode, Integer, BufferedImage> iconProv) {
		this.iconProv = iconProv;
	}

	public void tooltipProvSet(Function<MemoriaNode, String> tooltipProvider) {
		this.tooltipProv = tooltipProvider;
	}

	public void nodeClickListenerSet(Consumer<MemoriaNode> nodeClickListener) {
		this.nodeClickListener = nodeClickListener;
	}

	public void graphSet(List<MemoriaNode> nodes, List<MemoriaLink> links) {
		this.nodes = nodes != null ? List.copyOf(nodes) : List.of();
		this.links = links != null ? List.copyOf(links) : List.of();
		Map<String, MemoriaNode> map = new HashMap<>(this.nodes.size());
		for (MemoriaNode n : this.nodes) {
			map.put(n.idGet(), n);
		}
		this.nodeById = map;
		this.hovNode = null;
		this.dragNode = null;
		repaint();
	}

	public void resetView() {
		vwport.reset();
		Rectangle2D bounds = computeWorldBounds();
		if (bounds != null && !bounds.isEmpty() && getWidth() > 0 && getHeight() > 0) {
			vwport.fitToBounds(bounds, getWidth(), getHeight(), 48.0);
		}
		repaint();
	}

	public void exportPng(File file) throws IOException {
		Rectangle2D bounds = computeWorldBounds();
		int width = Math.max(640, getWidth());
		int height = Math.max(480, getHeight());
		if (bounds != null && !bounds.isEmpty()) {
			width = Math.clamp((int) Math.ceil(bounds.getWidth() + 120), 640, 4096);
			height = Math.clamp((int) Math.ceil(bounds.getHeight() + 120), 480, 4096);
		}
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(BG_COLOR);
			g2.fillRect(0, 0, width, height);
			VwportState exportViewport = new VwportState();
			if (bounds != null && !bounds.isEmpty()) {
				exportViewport.fitToBounds(bounds, width, height, 56.0);
			}
			renderGraph(g2, width, height, exportViewport);
		} finally {
			g2.dispose();
		}
		ImageIO.write(image, "PNG", file);
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			renderGraph(g2, getWidth(), getHeight(), vwport);
		} finally {
			g2.dispose();
		}
	}

	private void renderGraph(Graphics2D g2, int width, int height, VwportState vp) {
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_BILINEAR);

		AffineTransform saved = g2.getTransform();
		g2.transform(vp.transformGet(width, height));

		Set<String> highlightedKeys = collectHighlightedKeys();
		boolean hasFocus = !highlightedKeys.isEmpty();

		drawLinks(g2, highlightedKeys, hasFocus);
		drawNodes(g2, highlightedKeys, hasFocus);
		drawLabels(g2, highlightedKeys, hasFocus);

		g2.setTransform(saved);
	}

	private Set<String> collectHighlightedKeys() {
		MemoriaNode focus = hovNode != null ? hovNode : selNode;
		if (focus == null) {
			return Set.of();
		}
		String focusId = focus.idGet();
		Set<String> keys = new HashSet<>();
		keys.add(focusId);
		for (MemoriaLink link : links) {
			if (link == null) {
				continue;
			}
			if (link.involvesGet(focusId)) {
				keys.add(link.sourceIdGet());
				keys.add(link.targetIdGet());
			}
		}
		return keys;
	}

	private void drawLinks(Graphics2D g2, Set<String> highlightedKeys, boolean hasFocus) {
		Composite originalComposite = g2.getComposite();
		for (MemoriaLink link : links) {
			if (link == null) {
				continue;
			}
			MemoriaNode a = nodeById.get(link.sourceIdGet());
			MemoriaNode b = nodeById.get(link.targetIdGet());
			if (a == null || b == null) {
				continue;
			}
			boolean isHighlighted = hasFocus
					&& highlightedKeys.contains(a.idGet())
					&& highlightedKeys.contains(b.idGet());

			if (hasFocus && !isHighlighted) {
				g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
			} else {
				g2.setComposite(originalComposite);
			}

			if (isHighlighted || link.styleGet() == MemoriaLink.Style.HIGHLIGHTED) {
				g2.setStroke(STROKE_HIGHLIGHT);
				g2.setColor(LINK_HIGHLIGHT);
			} else if (link.styleGet() == MemoriaLink.Style.DASHED) {
				g2.setStroke(STROKE_DASHED);
				g2.setColor(LINK_DASHED);
			} else {
				g2.setStroke(STROKE_SOLID);
				g2.setColor(LINK_SOLID);
			}

			g2.drawLine(
					(int) Math.round(a.xGet()),
					(int) Math.round(a.yGet()),
					(int) Math.round(b.xGet()),
					(int) Math.round(b.yGet()));
		}
		g2.setComposite(originalComposite);
	}

	private void drawNodes(Graphics2D g2, Set<String> highlightedKeys, boolean hasFocus) {
		Composite originalComposite = g2.getComposite();
		for (MemoriaNode node : nodes) {
			boolean isHighlighted = !hasFocus || highlightedKeys.contains(node.idGet());
			g2.setComposite(isHighlighted
					? originalComposite
					: AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));

			int size = node.iconSizeGet();
			int x = (int) Math.round(node.xGet() - size / 2.0);
			int y = (int) Math.round(node.yGet() - size / 2.0);

			if (node.tierGet() == MemoriaNode.Tier.ANCHOR) {
				g2.setColor(ANCHOR_FILL);
				g2.fillOval(x, y, size, size);
				g2.setColor(ANCHOR_BORDER);
				g2.setStroke(new BasicStroke(1.0f));
				g2.drawOval(x, y, size, size);
			} else {
				BufferedImage img = resolveNodeImage(node, size);
				if (img != null) {
					g2.drawImage(img, x, y, size, size, null);
				} else {
					drawFallbackCircle(g2, node, x, y, size);
				}

				if (node.equals(selNode) || node.equals(hovNode)) {
					g2.setColor(LINK_HIGHLIGHT);
					g2.setStroke(new BasicStroke(2.0f));
					g2.drawOval(x - 3, y - 3, size + 6, size + 6);
				}
			}
		}
		g2.setComposite(originalComposite);
	}

	private BufferedImage resolveNodeImage(MemoriaNode node, int size) {
		if (iconProv != null) {
			BufferedImage provided = iconProv.apply(node, size);
			if (provided != null) {
				return provided;
			}
		}
		Icon source = node.sourceIconGet();
		if (source != null) {
			BufferedImage img = iconToBufferedImage(source, size);
			if (img != null) {
				return img;
			}
		}
		Icon fallback = IconUtil.getIconSmall(node.iconKeyGet());
		return fallback != null ? iconToBufferedImage(fallback, size) : null;
	}

	private static BufferedImage iconToBufferedImage(Icon icon, int size) {
		if (icon == null || size <= 0) {
			return null;
		}
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = image.createGraphics();
		try {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
					RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			int iw = Math.max(1, icon.getIconWidth());
			int ih = Math.max(1, icon.getIconHeight());
			double scale = Math.min((double) size / iw, (double) size / ih);
			int drawW = Math.max(1, (int) Math.round(iw * scale));
			int drawH = Math.max(1, (int) Math.round(ih * scale));
			int dx = (size - drawW) / 2;
			int dy = (size - drawH) / 2;
			g2.translate(dx, dy);
			g2.scale((double) drawW / iw, (double) drawH / ih);
			icon.paintIcon(null, g2, 0, 0);
		} finally {
			g2.dispose();
		}
		return image;
	}

	private void drawFallbackCircle(Graphics2D g2, MemoriaNode node, int x, int y, int size) {
		g2.setColor(new Color(0xE2, 0xE8, 0xF0));
		g2.fillOval(x, y, size, size);
		g2.setColor(new Color(0x47, 0x55, 0x69));
		g2.setStroke(new BasicStroke(1.2f));
		g2.drawOval(x, y, size, size);

		String label = node.labelGet();
		if (!label.isEmpty()) {
			g2.setFont(getFont().deriveFont(Font.BOLD, Math.max(9f, size * 0.35f)));
			FontMetrics fm = g2.getFontMetrics();
			String ch = label.substring(0, 1).toUpperCase();
			g2.drawString(ch, x + (size - fm.stringWidth(ch)) / 2,
					y + (size + fm.getAscent() - fm.getDescent()) / 2);
		}
	}

	private void drawLabels(Graphics2D g2, Set<String> highlightedKeys, boolean hasFocus) {
		Font baseFont = getFont();
		Composite originalComposite = g2.getComposite();
		List<Rectangle2D.Double> placed = new ArrayList<>();

		for (MemoriaNode node : nodes) {
			boolean isHighlighted = !hasFocus || highlightedKeys.contains(node.idGet());
			g2.setComposite(isHighlighted
					? originalComposite
					: AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));

			String raw = node.labelGet();
			if (raw == null || raw.isBlank()) {
				continue;
			}

			MemoriaNode.Tier tier = node.tierGet();
			float fontSize = switch (tier) {
				case CENTER ->
					20f;
				case ANCHOR ->
					12f;
				case LEAF ->
					16f;
			};
			int style = tier == MemoriaNode.Tier.CENTER ? Font.BOLD : Font.PLAIN;
			int maxChars = switch (tier) {
				case CENTER ->
					34;
				case ANCHOR ->
					14;
				case LEAF ->
					22;
			};

			String text = ellipsize(raw, maxChars);
			Font font = baseFont.deriveFont(style, fontSize);
			g2.setFont(font);
			FontMetrics fm = g2.getFontMetrics();

			int textW = fm.stringWidth(text);
			int textH = fm.getHeight();
			int padX = tier == MemoriaNode.Tier.ANCHOR ? 3 : 4;
			int padY = 1;

			double boxW = textW + padX * 2.0;
			double boxH = textH + padY * 2.0;
			double boxX = node.xGet() - boxW / 2.0;
			double boxY = node.yGet() + node.iconSizeGet() / 2.0 + 3.0;

			Rectangle2D.Double rect = new Rectangle2D.Double(boxX, boxY, boxW, boxH);
			if (tier != MemoriaNode.Tier.CENTER && overlapsAny(rect, placed)) {
				rect.y = node.yGet() - node.iconSizeGet() / 2.0 - boxH - 3.0;
			}
			placed.add(rect);
			node.labelBoundsSet(rect);

			if (tier != MemoriaNode.Tier.ANCHOR || isHighlighted) {
				g2.setColor(LABEL_BG);
				g2.fillRoundRect(
						(int) Math.round(rect.x),
						(int) Math.round(rect.y),
						(int) Math.round(rect.width),
						(int) Math.round(rect.height),
						6, 6);
			}

			g2.setColor(tier == MemoriaNode.Tier.ANCHOR ? ANCHOR_BORDER : LABEL_FG);
			g2.drawString(
					text,
					(int) Math.round(rect.x + padX),
					(int) Math.round(rect.y + padY + fm.getAscent()));
		}

		g2.setComposite(originalComposite);
	}

	private static boolean overlapsAny(Rectangle2D.Double candidate,
			List<Rectangle2D.Double> placed) {
		for (Rectangle2D.Double r : placed) {
			if (candidate.intersects(r)) {
				return true;
			}
		}
		return false;
	}

	private static String ellipsize(String text, int maxChars) {
		if (text.length() <= maxChars) {
			return text;
		}
		return text.substring(0, Math.max(1, maxChars - 1)) + "…";
	}

	private MemoriaNode hitTest(Point screenPt) {
		if (nodes.isEmpty() || getWidth() <= 0 || getHeight() <= 0) {
			return null;
		}
		Point2D.Double world = vwport.screenToWorld(screenPt, getWidth(), getHeight());
		for (int i = nodes.size() - 1; i >= 0; i--) {
			MemoriaNode node = nodes.get(i);
			if (node.contains(world.x, world.y, 4.0)) {
				return node;
			}
		}
		return null;
	}

	private Rectangle2D computeWorldBounds() {
		if (nodes.isEmpty()) {
			return null;
		}
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		for (MemoriaNode n : nodes) {
			double half = n.iconSizeGet() / 2.0 + 16.0;
			minX = Math.min(minX, n.xGet() - half);
			minY = Math.min(minY, n.yGet() - half);
			maxX = Math.max(maxX, n.xGet() + half);
			maxY = Math.max(maxY, n.yGet() + half);
		}
		return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
	}

}
