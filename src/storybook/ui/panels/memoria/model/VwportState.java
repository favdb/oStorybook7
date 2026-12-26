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

import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * État de cadrage (zoom + panoramique) de la vue Memoria, partagé entre le rendu
 * Graphics2D, le hit-testing et l'export PNG.
 */
public final class VwportState {

	public static final double MIN_ZOOM = 0.25;
	public static final double MAX_ZOOM = 3.0;

	private double zoom = 1.0;
	private double panX = 0.0;
	private double panY = 0.0;

	public double zoomGet() {
		return zoom;
	}

	public void zoomSet(double zoom) {
		if (!Double.isFinite(zoom)) {
			return;
		}
		this.zoom = Math.clamp(zoom, MIN_ZOOM, MAX_ZOOM);
	}

	public double panXGet() {
		return panX;
	}

	public void panXSet(double panX) {
		if (Double.isFinite(panX)) {
			this.panX = panX;
		}
	}

	public double panYGet() {
		return panY;
	}

	public void panYSet(double panY) {
		if (Double.isFinite(panY)) {
			this.panY = panY;
		}
	}

	public void panAdd(double dx, double dy) {
		panXSet(panX + dx);
		panYSet(panY + dy);
	}

	public void reset() {
		zoom = 1.0;
		panX = 0.0;
		panY = 0.0;
	}

	public AffineTransform transformGet(int viewWidth, int viewHeight) {
		AffineTransform at = new AffineTransform();
		at.translate(viewWidth / 2.0 + panX, viewHeight / 2.0 + panY);
		at.scale(zoom, zoom);
		return at;
	}

	public Point2D.Double screenToWorld(Point screen, int viewWidth, int viewHeight) {
		double cx = viewWidth / 2.0 + panX;
		double cy = viewHeight / 2.0 + panY;
		return new Point2D.Double((screen.x - cx) / zoom, (screen.y - cy) / zoom);
	}

	public Point2D.Double worldToScreen(double worldX, double worldY, int viewWidth, int viewHeight) {
		double cx = viewWidth / 2.0 + panX;
		double cy = viewHeight / 2.0 + panY;
		return new Point2D.Double(worldX * zoom + cx, worldY * zoom + cy);
	}

	/**
	 * Ajuste le zoom autour d'un point écran afin que le point graphe sous le curseur reste fixe.
	 */
	public void zoomAt(Point screen, double factor, int viewWidth, int viewHeight) {
		if (screen == null || !Double.isFinite(factor) || factor <= 0.0) {
			return;
		}
		Point2D.Double before = screenToWorld(screen, viewWidth, viewHeight);
		zoomSet(zoom * factor);
		double cx = viewWidth / 2.0 + panX;
		double cy = viewHeight / 2.0 + panY;
		double afterX = before.x * zoom + cx;
		double afterY = before.y * zoom + cy;
		panXSet(panX + (screen.x - afterX));
		panYSet(panY + (screen.y - afterY));
	}

	/**
	 * Cadrage automatique d'une boîte englobante monde dans la zone visible avec marge.
	 */
	public void fitToBounds(Rectangle2D bounds, int viewWidth, int viewHeight, double marginPx) {
		if (bounds == null || bounds.isEmpty() || viewWidth <= 0 || viewHeight <= 0) {
			reset();
			return;
		}
		double availW = Math.max(1.0, viewWidth - 2.0 * marginPx);
		double availH = Math.max(1.0, viewHeight - 2.0 * marginPx);
		double scaleX = availW / Math.max(1.0, bounds.getWidth());
		double scaleY = availH / Math.max(1.0, bounds.getHeight());
		zoomSet(Math.min(scaleX, scaleY));

		double centerX = bounds.getCenterX();
		double centerY = bounds.getCenterY();
		panXSet(-centerX * zoom);
		panYSet(-centerY * zoom);
	}
}