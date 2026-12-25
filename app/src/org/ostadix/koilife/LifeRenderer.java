package org.ostadix.koilife;

import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;

/**
 * The Life model: only the Game of Life, no lattice. Draws {@link LifeWorld}
 * in one of three styles: Glow, soft halos in the colour flowing through each
 * living cell (the lattice's Life glow, alone); Cells, crisp squares in one
 * drifting colour; or Dots, a crisp round dot per living cell in its colour. No dots exist, so nothing simulates them.
 */
public final class LifeRenderer implements Pond {
    private static final int BACKGROUND = Color.rgb(3, 7, 14);
    private static final int KIND_STEPS = 1440, HALO = 32, DOT = 32;
    private static final int GLOW = 0, CELLS = 1, DOTS = 2;
    private static final long TAP_DEDUPE_NANOS = 200_000_000L;

    private final LifeWorld world;
    private final int[] kindPalette = QuadPainter.kindPalette(KIND_STEPS);
    private final float[] verts = new float[LifeWorld.CELLS * 8];
    private final float[] haloTexs = QuadPainter.quadTexs(LifeWorld.CELLS, HALO);
    private final float[] dotTexs = QuadPainter.quadTexs(LifeWorld.CELLS, DOT);
    private final int[] colors = new int[LifeWorld.CELLS * 4];
    private final Paint glowPaint = new Paint(), cellPaint = new Paint(), dotPaint = new Paint();
    private int style = GLOW;
    private int litCells;
    private double liveliness = 1, affection;
    private double simulationCostMs, geometryCostMs, canvasCostMs;
    private double lastTapU = Double.NaN, lastTapV = Double.NaN;
    private long lastTapNanos;

    public LifeRenderer(long seed) {
        world = new LifeWorld(seed);
        glowPaint.setShader(new BitmapShader(QuadPainter.sprite(HALO, true, .9), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        glowPaint.setStyle(Paint.Style.FILL);
        glowPaint.setFilterBitmap(true);
        glowPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        cellPaint.setStyle(Paint.Style.FILL);
        dotPaint.setShader(new BitmapShader(QuadPainter.sprite(DOT, false, .92), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setFilterBitmap(true);
    }

    // ------------------------------------------------------------------ settings

    @Override public void configure(int rate, double strength, int requestedPoints, boolean visibleField, boolean autoReseed) {
        world.configure(rate, autoReseed);
    }
    @Override public void setAnimationSpeeds(double motion, double form, double color) { world.setSpeeds(motion, color); }
    @Override public void configurePopulation(int count, boolean varying, boolean collisions, boolean merging) { }
    @Override public void setTouchRipplesEnabled(boolean enabled) { }
    @Override public void setLifeStyle(String name) {
        style = "cells".equals(name) ? CELLS : "dots".equals(name) ? DOTS : GLOW;
    }
    @Override public void setPageOffset(double xOffset, double xOffsetStep, double xPixelOffset, double surfaceWidth) { }

    // ------------------------------------------------------------------ touch

    /** Both a ripple tap and a colour tap seed life; the same tap arriving by both paths seeds once. */
    @Override public void touch(double u, double v) { tap(u, v); }
    @Override public void spreadColour(double u, double v, double[] hues) { tap(u, v); }
    private void tap(double u, double v) {
        long now = System.nanoTime();
        if (u == lastTapU && v == lastTapV && now - lastTapNanos < TAP_DEDUPE_NANOS) return;
        lastTapU = u; lastTapV = v; lastTapNanos = now;
        world.tap(u, v);
    }
    @Override public void stir(double u, double v, double velocityU, double velocityV) { }
    @Override public void companionTouch(double u, double v, int kind) { }
    @Override public void greet(double strength) { }
    @Override public void setMood(double value) { liveliness = value; }
    @Override public double getLiveliness() { return liveliness; }
    @Override public double getAffection() { return affection; }
    @Override public void setAffection(double value) { affection = Math.max(0, Math.min(1, value)); }
    @Override public void tellDay(double[] hues, double[] weights, int count) { }
    @Override public void reseed(long seed) { world.reseed(seed); }
    @Override public void setPointBudget(int requested) { }
    @Override public int getPointCount() { return litCells; }
    @Override public void showColors(ThemeFollower follower) { world.addColors(follower, style == CELLS); }

    // ------------------------------------------------------------------ drawing

    @Override public void render(Canvas canvas, double dtSeconds) {
        long started = System.nanoTime();
        int width = canvas.getWidth(), height = canvas.getHeight();
        if (width <= 0 || height <= 0) return;
        double elapsed = Math.max(0, Math.min(1, dtSeconds));
        world.advance(elapsed);
        world.ease(elapsed);
        long simulated = System.nanoTime();
        int s = style;
        int quads = s == CELLS ? cellGeometry(width, height) : s == DOTS ? dotGeometry(width, height) : glowGeometry(width, height);
        litCells = quads;
        long built = System.nanoTime();
        canvas.drawColor(BACKGROUND);
        if (quads > 0) QuadPainter.drawQuads(canvas, quads, verts, s == CELLS ? null : s == DOTS ? dotTexs : haloTexs, colors,
            s == CELLS ? cellPaint : s == DOTS ? dotPaint : glowPaint);
        long drawn = System.nanoTime();
        simulationCostMs = (simulated - started) / 1e6;
        geometryCostMs = (built - simulated) / 1e6;
        canvasCostMs = (drawn - built) / 1e6;
    }

    /** As the lattice's Life glow: a halo per living cell in the colour flowing through it. */
    private int glowGeometry(int width, int height) {
        float cellW = width / (float) LifeWorld.COLUMNS, cellH = height / (float) LifeWorld.ROWS;
        float g = 1.25f * Math.max(cellW, cellH);
        int quads = 0;
        for (int y = 0, i = 0; y < LifeWorld.ROWS; y++) {
            for (int x = 0; x < LifeWorld.COLUMNS; x++, i++) {
                float glow = world.glow(i);
                if (glow < .03f) continue;
                double strength = Math.min(1, world.strength(i) * 1.6);
                int alpha = (int) (255 * glow * (.07 + .23 * strength));
                if (alpha < 3) continue;
                quad(quads++, (x + .5f) * cellW, (y + .5f) * cellH, g, g, QuadPainter.withAlpha(kindColor(world.hue(i)), alpha));
            }
        }
        return quads;
    }

    /** Crisp squares, one drifting colour, each fading briefly in and out. */
    private int cellGeometry(int width, int height) {
        float cellW = width / (float) LifeWorld.COLUMNS, cellH = height / (float) LifeWorld.ROWS;
        float halfW = Math.max(.5f, cellW * .5f - 1), halfH = Math.max(.5f, cellH * .5f - 1);
        int color = kindColor(world.cellHue());
        int quads = 0;
        for (int y = 0, i = 0; y < LifeWorld.ROWS; y++) {
            for (int x = 0; x < LifeWorld.COLUMNS; x++, i++) {
                float glow = world.glow(i);
                if (glow < .03f) continue;
                int alpha = (int) (255 * glow * .85f);
                if (alpha < 3) continue;
                quad(quads++, (x + .5f) * cellW, (y + .5f) * cellH, halfW, halfH, QuadPainter.withAlpha(color, alpha));
            }
        }
        return quads;
    }

    /** A round dot per living cell, in the colour flowing through it, growing and fading as it is born and dies. */
    private int dotGeometry(int width, int height) {
        float cellW = width / (float) LifeWorld.COLUMNS, cellH = height / (float) LifeWorld.ROWS;
        float full = .5f * Math.min(cellW, cellH);
        int quads = 0;
        for (int y = 0, i = 0; y < LifeWorld.ROWS; y++) {
            for (int x = 0; x < LifeWorld.COLUMNS; x++, i++) {
                float glow = world.glow(i);
                if (glow < .03f) continue;
                int alpha = (int) (255 * Math.min(1f, glow * 1.15f));
                if (alpha < 3) continue;
                float r = full * (.55f + .45f * glow);
                quad(quads++, (x + .5f) * cellW, (y + .5f) * cellH, r, r, QuadPainter.withAlpha(kindColor(world.hue(i)), alpha));
            }
        }
        return quads;
    }

    private void quad(int q, float cx, float cy, float halfW, float halfH, int color) {
        int w = q * 8;
        verts[w] = cx - halfW; verts[w + 1] = cy - halfH; verts[w + 2] = cx + halfW; verts[w + 3] = cy - halfH;
        verts[w + 4] = cx + halfW; verts[w + 5] = cy + halfH; verts[w + 6] = cx - halfW; verts[w + 7] = cy + halfH;
        int m = q * 4;
        colors[m] = color; colors[m + 1] = color; colors[m + 2] = color; colors[m + 3] = color;
    }

    private int kindColor(double hue) {
        double h = hue % 360; if (h < 0) h += 360;
        int k = (int) (h * (KIND_STEPS / 360.0));
        return kindPalette[k >= KIND_STEPS ? k - KIND_STEPS : k];
    }

    // ------------------------------------------------------------------ reports

    @Override public double getSimulationCostMs() { return simulationCostMs; }
    @Override public double getGeometryCostMs() { return geometryCostMs; }
    @Override public double getCanvasCostMs() { return canvasCostMs; }
    @Override public int getLastLinkCount() { return 0; }
    @Override public int getLastPointCount() { return litCells; }
    @Override public int getMergeCount() { return 0; }
    @Override public int getDivideCount() { return 0; }
    @Override public int getMergedBodyCount() { return 0; }
    @Override public long getGeneration() { return world.generation(); }
}
