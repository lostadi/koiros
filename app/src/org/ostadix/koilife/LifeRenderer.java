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
 * drifting colour; or Dots, a crisp round dot per living cell in its colour.
 * No lattice exists, so nothing simulates one.
 *
 * It answers a person as the lattice does: a finger drags the cells' dots
 * along and draws life in the colour it started on; holding draws the
 * colours to look and swells what lies near; a tap sends a pulse and a burst
 * of life; ripples push the dots; coming home gathers life to meet you; the
 * apps you used arrive at the edges; it is calmer at night and quickens with
 * play; dots keep out of the home screen's apps and drift with its pages.
 */
public final class LifeRenderer implements Pond {
    private static final int BACKGROUND = Color.rgb(3, 7, 14);
    private static final int KIND_STEPS = 1440, HALO = 32, DOT = 32;
    private static final int GLOW = 0, CELLS = 1, DOTS = 2;
    private static final int PULSES = 6;
    /** How far (short-side fractions) a held finger swells dots, a stir drags them, and a pulse ring is wide. */
    private static final double ATTEND_REACH = .13, STIR_REACH = .12, PULSE_WIDTH = .045, PULSE_LIFE = 1.8;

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
    // Touch and companion state, as in the lattice.
    private final TouchRipples ripples = new TouchRipples();
    private final double[] rippleSample = new double[3], contact = new double[3], dayWhere = new double[8];
    private boolean ripplesEnabled = true, touching;
    private double attention, attentionU = .5, attentionV = .5, engagement;
    private double stirU, stirV, stirVelocityU, stirVelocityV, stirFade, stirAt, elapsedTime;
    private final float[] offsetX = new float[LifeWorld.CELLS], offsetY = new float[LifeWorld.CELLS];
    private boolean offsets;
    private final double[] pulseU = new double[PULSES], pulseV = new double[PULSES], pulseAge = new double[PULSES];
    private final double[] pulseStrength = new double[PULSES];
    private double gathering, gatherU = .5, gatherV = .45;
    private volatile double pageCentered;
    private final HomeCollider home = new HomeCollider();
    private volatile HomeLayout homeLayout;
    private volatile double homeShift;
    // Per-cell placement, written by place().
    private float placedX, placedY, swell;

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
    @Override public void setTouchRipplesEnabled(boolean enabled) {
        ripplesEnabled = enabled;
        if (!enabled) ripples.clear();
    }
    @Override public void setLifeStyle(String name) {
        style = "cells".equals(name) ? CELLS : "dots".equals(name) ? DOTS : GLOW;
    }
    @Override public void setColourRules(boolean on) { world.setColourRules(on); }
    @Override public void setPageOffset(double xOffset, double xOffsetStep, double xPixelOffset, double surfaceWidth) {
        pageCentered = PageDrift.centeredOffset(xOffset, xOffsetStep, xPixelOffset, surfaceWidth);
    }
    @Override public void setHome(HomeLayout layout, double shiftPx) { homeLayout = layout; homeShift = shiftPx; }

    // ------------------------------------------------------------------ touch

    /** A tap starts a ripple that pushes the dots. */
    @Override public void touch(double u, double v) { if (ripplesEnabled) ripples.touch(u, v); }
    /** A tap's colour: a burst of life in the colour farthest from what is there, and a pulse. */
    @Override public void spreadColour(double u, double v, double[] hues) {
        if (!finite(u) || !finite(v)) return;
        world.tap(u, v);
        pulse(u, v, .8);
        engagement = Math.max(engagement, .6);
    }
    /** A finger moving: nearby dots move with it, and it draws life in the colour it started on. */
    @Override public void stir(double u, double v, double velocityU, double velocityV) {
        if (!finite(u) || !finite(v)) return;
        stirU = clamp(u, 0, 1); stirV = clamp(v, 0, 1);
        stirVelocityU = finite(velocityU) ? clamp(velocityU, -6, 6) : 0;
        stirVelocityV = finite(velocityV) ? clamp(velocityV, -6, 6) : 0;
        stirFade = 1; stirAt = elapsedTime;
        world.stroke(stirU, stirV);
        engagement = Math.max(engagement, .6);
    }
    @Override public void companionTouch(double u, double v, int kind) {
        if (!finite(u) || !finite(v)) return;
        attentionU = clamp(u, 0, 1); attentionV = clamp(v, 0, 1);
        if (kind == TOUCH_DOWN) {
            touching = true; attention = Math.max(attention, .45); engagement = 1;
            world.beginStroke(attentionU, attentionV);
        } else if (kind == TOUCH_MOVE) {
            if (touching) attention = Math.max(attention, .45);
        } else if (kind == TOUCH_TAP) {
            touching = false; affection = Companion.pet(affection); attention = 1; engagement = 1;
            pulse(attentionU, attentionV, .6 + .4 * affection);
            world.endStroke();
        } else {
            touching = false;
            world.endStroke();
        }
    }
    /** Coming home after a while: life gathers to meet you, and a wide pulse goes out. */
    @Override public void greet(double strength) {
        double s = clamp(strength, 0, 1);
        if (!(s > 0)) return;
        gathering = Math.max(gathering, s); engagement = Math.max(engagement, s);
        world.gather(gatherU, gatherV, s);
        pulse(gatherU, gatherV, .7 + .5 * s);
    }
    @Override public void setMood(double value) { liveliness = clamp(value, .35, 1.2); }
    @Override public double getLiveliness() { return liveliness; }
    @Override public double getAffection() { return affection; }
    @Override public void setAffection(double value) { affection = clamp(value, 0, 1); }
    @Override public void tellDay(double[] hues, double[] weights, int count) {
        java.util.Arrays.fill(dayWhere, Double.NaN);
        world.tellDay(hues, weights, count, dayWhere);
        for (int k = 0; k < 4; k++) if (finite(dayWhere[2 * k])) pulse(dayWhere[2 * k], dayWhere[2 * k + 1], .6);
    }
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
        elapsedTime += elapsed;
        respond(elapsed, width, height);
        // Calmer at night and on a low battery; quicker while a person plays.
        world.advance(elapsed * liveliness * (1 + .8 * engagement));
        world.ease(elapsed);
        long simulated = System.nanoTime();
        float dotRadius = .5f * Math.min(width / (float) LifeWorld.COLUMNS, height / (float) LifeWorld.ROWS);
        home.prepare(homeLayout, homeShift, width, height, dotRadius);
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
                if (!place(x, y, i, cellW, cellH, g)) continue;
                float gs = g * swell;
                quad(quads++, placedX, placedY, gs, gs, QuadPainter.withAlpha(kindColor(world.hue(i)), Math.min(255, (int) (alpha * swell))));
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
                if (!place(x, y, i, cellW, cellH, halfW)) continue;
                quad(quads++, placedX, placedY, halfW * swell, halfH * swell, QuadPainter.withAlpha(color, alpha));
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
                if (!place(x, y, i, cellW, cellH, r)) continue;
                r *= swell;
                quad(quads++, placedX, placedY, r, r, QuadPainter.withAlpha(kindColor(world.hue(i)), Math.min(255, (int) (alpha * (.85f + .15f * swell)))));
            }
        }
        return quads;
    }

    // ------------------------------------------------------------------ response

    /** Ages the touch state for a frame and moves the stir offsets. */
    private void respond(double dt, int width, int height) {
        ripples.advance(dt);
        engagement *= Math.exp(-dt / 6);
        gathering *= Math.exp(-dt / 3);
        if (!touching) attention *= Math.exp(-dt / 1.6);
        if (attention < .01) attention = 0;
        // The colours come to look: lineages turn toward a held finger, more eagerly with affection;
        // after a welcome they gather where life met you.
        double pull = attention * (.45 + .55 * affection);
        if (pull > .02) world.attend(attentionU, attentionV, pull);
        else if (gathering > .05) world.attend(gatherU, gatherV, .6 * gathering);
        else world.attend(.5, .5, 0);
        for (int k = 0; k < PULSES; k++) if (pulseStrength[k] > 0) {
            pulseAge[k] += dt;
            if (pulseAge[k] > PULSE_LIFE) pulseStrength[k] = 0;
        }
        if (stirFade > 0 && elapsedTime - stirAt > .06) {
            stirFade *= Math.exp(-dt / .18);
            if (stirFade < .02) stirFade = 0;
        }
        moveOffsets(dt, width, height);
    }

    /** Dots near a moving finger move with it at once and drift back to their cells over about a second. */
    private void moveOffsets(double dt, int width, int height) {
        if (!offsets && stirFade <= 0) return;
        float relax = (float) Math.exp(-dt / .8);
        float cellW = width / (float) LifeWorld.COLUMNS, cellH = height / (float) LifeWorld.ROWS;
        float limit = 3.5f * Math.max(cellW, cellH);
        double extent = Math.min(width, height);
        double reach2 = STIR_REACH * STIR_REACH;
        double moveX = stirFade * stirVelocityU * width * dt * .75, moveY = stirFade * stirVelocityV * height * dt * .75;
        boolean stirring = stirFade > 0 && (moveX != 0 || moveY != 0);
        boolean any = false;
        for (int y = 0, i = 0; y < LifeWorld.ROWS; y++) {
            for (int x = 0; x < LifeWorld.COLUMNS; x++, i++) {
                float ox = offsetX[i] * relax, oy = offsetY[i] * relax;
                if (stirring) {
                    double dx = ((x + .5) * cellW - stirU * width) / extent, dy = ((y + .5) * cellH - stirV * height) / extent;
                    double d2 = dx * dx + dy * dy;
                    if (d2 < 4 * reach2) {
                        double g = Math.exp(-d2 / reach2);
                        ox += (float) (moveX * g); oy += (float) (moveY * g);
                    }
                }
                ox = Math.max(-limit, Math.min(limit, ox)); oy = Math.max(-limit, Math.min(limit, oy));
                if (Math.abs(ox) < .05f) ox = 0;
                if (Math.abs(oy) < .05f) oy = 0;
                offsetX[i] = ox; offsetY[i] = oy;
                any |= ox != 0 || oy != 0;
            }
        }
        offsets = any;
    }

    private void pulse(double u, double v, double strength) {
        int slot = 0;
        for (int k = 0; k < PULSES; k++) {
            if (pulseStrength[k] <= 0) { slot = k; break; }
            if (pulseAge[k] > pulseAge[slot]) slot = k;
        }
        pulseU[slot] = u; pulseV[slot] = v; pulseAge[slot] = 0; pulseStrength[slot] = clamp(strength, 0, 1.2);
    }

    /**
     * Where cell (x, y) is drawn this frame and how much it swells: its stir
     * offset, the ripples' push, the page drift; swollen by a held finger, a
     * passing pulse and a ripple's crest. Returns false for a dot inside an app
     * on the home screen; one at an app's edge is moved out to it.
     */
    private boolean place(int x, int y, int i, float cellW, float cellH, float radius) {
        float width = cellW * LifeWorld.COLUMNS, height = cellH * LifeWorld.ROWS;
        double extent = Math.min(width, height);
        double cx = (x + .5) * cellW + offsetX[i], cy = (y + .5) * cellH + offsetY[i];
        double u = cx / width, v = cy / height;
        double grow = 1;
        if (ripplesEnabled && ripples.getActiveCount() > 0) {
            ripples.sample(u, v, width / extent, height / extent, rippleSample);
            cx += rippleSample[0] * extent * .35; cy += rippleSample[1] * extent * .35;
            grow += rippleSample[2] * 5;
        }
        if (attention > 0) {
            double dx = (u - attentionU) * width / extent, dy = (v - attentionV) * height / extent;
            grow += attention * (.35 + .4 * affection) * Math.exp(-(dx * dx + dy * dy) / (ATTEND_REACH * ATTEND_REACH));
        }
        for (int k = 0; k < PULSES; k++) {
            if (pulseStrength[k] <= 0) continue;
            double dx = (u - pulseU[k]) * width / extent, dy = (v - pulseV[k]) * height / extent;
            double ring = (Math.hypot(dx, dy) - (.03 + .42 * pulseAge[k])) / PULSE_WIDTH;
            if (Math.abs(ring) < 3) grow += .7 * pulseStrength[k] * (1 - pulseAge[k] / PULSE_LIFE) * Math.exp(-ring * ring);
        }
        cx += PageDrift.pixelShift(pageCentered, .7, extent);
        if (home.active() && home.collide(cx, cy, contact)) {
            if (contact[2] > radius * 2.2) return false;       // inside an app: no dot
            cx += contact[2] * contact[0]; cy += contact[2] * contact[1];
        }
        placedX = (float) cx; placedY = (float) cy; swell = (float) Math.min(2.2, grow);
        return true;
    }

    private static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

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
