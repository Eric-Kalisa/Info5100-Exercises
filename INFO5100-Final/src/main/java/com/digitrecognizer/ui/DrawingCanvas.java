package com.digitrecognizer.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;

/**
 * Black canvas where the user draws a digit with the mouse or a touchscreen.
 * White strokes on black background match MNIST convention.
 */
public class DrawingCanvas extends Canvas {

    private static final double BRUSH_RADIUS = 6.0;
    private static final Color  BG_COLOR     = Color.BLACK;
    private static final Color  INK_COLOR    = Color.WHITE;

    private double  lastX, lastY;
    private boolean hasDrawing = false;

    public DrawingCanvas(double width, double height) {
        super(width, height);
        clearCanvas();
        setupMouseHandlers();
        setupTouchHandlers();
    }

    // ── Input handlers ──────────────────────────────────────────────────────

    private void setupMouseHandlers() {
        setOnMousePressed(e -> {
            lastX = e.getX();
            lastY = e.getY();
            dot(lastX, lastY);
            hasDrawing = true;
        });
        setOnMouseDragged(e -> {
            line(lastX, lastY, e.getX(), e.getY());
            lastX = e.getX();
            lastY = e.getY();
            hasDrawing = true;
        });
    }

    private void setupTouchHandlers() {
        setOnTouchPressed(e -> {
            lastX = e.getTouchPoint().getX();
            lastY = e.getTouchPoint().getY();
            dot(lastX, lastY);
            hasDrawing = true;
            e.consume();
        });
        setOnTouchMoved(e -> {
            double x = e.getTouchPoint().getX();
            double y = e.getTouchPoint().getY();
            line(lastX, lastY, x, y);
            lastX = x;
            lastY = y;
            hasDrawing = true;
            e.consume();
        });
    }

    // ── Drawing primitives ──────────────────────────────────────────────────

    private void dot(double x, double y) {
        GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(INK_COLOR);
        double d = BRUSH_RADIUS * 2;
        gc.fillOval(x - BRUSH_RADIUS, y - BRUSH_RADIUS, d, d);
    }

    private void line(double x1, double y1, double x2, double y2) {
        GraphicsContext gc = getGraphicsContext2D();
        gc.setStroke(INK_COLOR);
        gc.setLineWidth(BRUSH_RADIUS * 2);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.strokeLine(x1, y1, x2, y2);
    }

    // ── Public API ──────────────────────────────────────────────────────────

    /** Snapshot the current canvas pixels for preprocessing. */
    public WritableImage snapshot() {
        WritableImage img = new WritableImage((int) getWidth(), (int) getHeight());
        snapshot(null, img);
        return img;
    }

    public void clear() {
        clearCanvas();
        hasDrawing = false;
    }

    public boolean hasDrawing() {
        return hasDrawing;
    }

    private void clearCanvas() {
        GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(BG_COLOR);
        gc.fillRect(0, 0, getWidth(), getHeight());
    }
}
