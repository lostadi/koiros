package org.ostadix.koilife;

import android.content.res.Resources;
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
 * Every cell stays on its grid: a person changes the world, never its shape.
 * A finger draws life in colours that keep turning as it goes; holding
 * draws the colours to look; a tap brings a burst of life in a fresh colour
 * and a brightening pulse; coming home gathers life to meet you; the apps you
 * used arrive at the edges; it is calmer at night and quickens with play.
 *
 * Resolution: the standard grid, twice as fine, or the retro screen's own
 * dots (Koiros Home's LCD pitch), one cell to each dot. The home screen's
 * apps are left dark, or (an option) become fixed living pixels that never
 * evolve except as the screen changes.
 */
public final class LifeRenderer implements Pond {
    private static final int BACKGROUND = Color.rgb(3, 7, 14);
    private static final int KIND_STEPS = 1440, HALO = 32, DOT = 32;
    private static final int GLOW = 0, CELLS = 1, DOTS = 2;
    static final int STANDARD = 0, FINE = 1, RETRO = 2;
    private static final int PULSES = 6;
    private static final double PULSE_WIDTH = .045, PULSE_LIFE = 1.8;

    private final long seed;
    private LifeWorld world;
    private int resolution = STANDARD, builtResolution = -1, builtWidth, builtHeight;
    // The grid on the canvas: cell size and where cell (0, 0)'s centre sits; dot radius at full life.
    private float cellW, cellH, originX, originY, dotFull;
    private final int[] kindPalette = QuadPainter.kindPalette(KIND_STEPS);
    private float[] verts, haloTexs, dotTexs;
    private int[] colors;
    private final Paint glowPaint = new Paint(), cellPaint = new Paint(), dotPaint = new Paint();
    private int style = GLOW;
    private int litCells;
    private double liveliness = 1, affection;
    private double simulationCostMs, geometryCostMs, canvasCostMs;
    // Settings that must survive rebuilding the world.
    private int rate = 4;
    private boolean autoReseed = true, colourRules, appsAsPixels;
    private double drift = 1, colourSpeed = 1;
    // Touch and companion state.
    private final double[] contact = new double[3], dayWhere = new double[8];
    private boolean touching;
    private double attention, attentionU = .5, attentionV = .5, engagement;
    private final double[] pulseU = new double[PULSES], pulseV = new double[PULSES], pulseAge = new double[PULSES];
    private final double[] pulseStrength = new double[PULSES];
    private double gathering, gatherU = .5, gatherV = .45;
    // The home screen: cells under its apps are dark, or fixed living pixels.
    private final HomeCollider home = new HomeCollider();
    private volatile HomeLayout homeLayout;
    private volatile double homeShift;
    private HomeLayout maskLayout;
    private double maskShift = Double.NaN;
    private boolean maskPixels;
    private boolean[] inApp;
    private boolean anyInApp;

    public LifeRenderer(long seed) {
        this.seed = seed;
        glowPaint.setShader(new BitmapShader(QuadPainter.sprite(HALO, true, .9), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        glowPaint.setStyle(Paint.Style.FILL);
        glowPaint.setFilterBitmap(true);
        glowPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        cellPaint.setStyle(Paint.Style.FILL);
        dotPaint.setShader(new BitmapShader(QuadPainter.sprite(DOT, false, .92), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setFilterBitmap(true);
        build(STANDARD, LifeWorld.COLUMNS, LifeWorld.ROWS);
    }

    /** The retro screen's dot pitch in pixels, as Koiros Home draws its LCD: 3 dp, at least 4 px. */
    static int retroPitch() {
        return Math.max(4, Math.round(3 * Resources.getSystem().getDisplayMetrics().density));
    }

    private void build(int forResolution, int columns, int rows) {
        world = new LifeWorld(seed, columns, rows);
        world.configure(rate, autoReseed);
        world.setSpeeds(drift, colourSpeed);
        world.setColourRules(colourRules);
        int n = world.cells;
        verts = new float[n * 8];
        haloTexs = QuadPainter.quadTexs(n, HALO);
        dotTexs = QuadPainter.quadTexs(n, DOT);
        colors = new int[n * 4];
        inApp = new boolean[n];
        anyInApp = false;
        maskLayout = null; maskShift = Double.NaN;
        builtResolution = forResolution;
    }

    /** Rebuilds the world when the resolution or (for the retro grid) the canvas changes, and places the grid. */
    private void fit(int width, int height) {
        int want = resolution;
        if (want == STANDARD) {
            if (builtResolution != STANDARD) build(STANDARD, LifeWorld.COLUMNS, LifeWorld.ROWS);
        } else if (want == FINE) {
            if (builtResolution != FINE) build(FINE, LifeWorld.COLUMNS * 2, LifeWorld.ROWS * 2);
        } else {
            int pitch = retroPitch();
            int columns = Math.min(512, (width + pitch - 1) / pitch), rows = Math.min(512, (height + pitch - 1) / pitch);
            if (builtResolution != RETRO || world.columns != columns || world.rows != rows) build(RETRO, columns, rows);
        }
        if (width != builtWidth || height != builtHeight) { maskLayout = null; maskShift = Double.NaN; }
        builtWidth = width; builtHeight = height;
        if (builtResolution == RETRO) {
            // One cell per LCD dot: the dot follows a gap of a quarter pitch, tiled from the screen's corner as Koiros Home does.
            int pitch = retroPitch();
            int gap = Math.max(1, pitch / 4);
            cellW = cellH = pitch;
            originX = originY = gap + (pitch - gap) * .5f;
            dotFull = (pitch - gap) * .5f;
        } else {
            cellW = width / (float) world.columns; cellH = height / (float) world.rows;
            originX = cellW * .5f; originY = cellH * .5f;
            dotFull = .5f * Math.min(cellW, cellH);
        }
    }

    // ------------------------------------------------------------------ settings

    @Override public void configure(int rate, double strength, int requestedPoints, boolean visibleField, boolean autoReseed) {
        this.rate = rate; this.autoReseed = autoReseed;
        world.configure(rate, autoReseed);
    }
    @Override public void setAnimationSpeeds(double motion, double form, double color) {
        drift = motion; colourSpeed = color;
        world.setSpeeds(motion, color);
    }
    @Override public void configurePopulation(int count, boolean varying, boolean collisions, boolean merging) { }
    @Override public void setTouchRipplesEnabled(boolean enabled) { }
    @Override public void setLifeStyle(String name) {
        style = "cells".equals(name) ? CELLS : "dots".equals(name) ? DOTS : GLOW;
    }
    @Override public void setLifeResolution(String name) {
        resolution = "fine".equals(name) ? FINE : "retro".equals(name) ? RETRO : STANDARD;
    }
    @Override public void setColourRules(boolean on) { colourRules = on; world.setColourRules(on); }
    @Override public void setAppsAsPixels(boolean on) {
        if (on == appsAsPixels) return;
        appsAsPixels = on;
        maskLayout = null; maskShift = Double.NaN;
        if (!on) world.setFixed(null);
    }
    @Override public void setPageOffset(double xOffset, double xOffsetStep, double xPixelOffset, double surfaceWidth) { }
    @Override public void setHome(HomeLayout layout, double shiftPx) { homeLayout = layout; homeShift = shiftPx; }

    // ------------------------------------------------------------------ touch

    /** Ripples would bend the grid; Life answers taps through spreadColour instead. */
    @Override public void touch(double u, double v) { }
    /** A tap: a burst of life in a fresh colour, and a brightening pulse. */
    @Override public void spreadColour(double u, double v, double[] hues) {
        if (!finite(u) || !finite(v)) return;
        world.tap(u, v);
        pulse(u, v, .8);
        engagement = Math.max(engagement, .6);
    }
    /** A finger moving draws life, its colour turning as it travels. */
    @Override public void stir(double u, double v, double velocityU, double velocityV) {
        if (!finite(u) || !finite(v)) return;
        world.stroke(clamp(u, 0, 1), clamp(v, 0, 1));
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
        fit(width, height);
        double elapsed = Math.max(0, Math.min(1, dtSeconds));
        respond(elapsed);
        updateHome(width, height);
        // Calmer at night and on a low battery; quicker while a person plays.
        world.advance(elapsed * liveliness * (1 + .8 * engagement));
        world.ease(elapsed);
        long simulated = System.nanoTime();
        int s = style;
        int quads = geometry(s, width, height);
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

    /** One quad per lit cell, in the chosen style, each at its own cell's centre. */
    private int geometry(int s, int width, int height) {
        int columns = world.columns, rows = world.rows;
        float halo = 1.25f * Math.max(cellW, cellH);
        float halfW = Math.max(.5f, cellW * .5f - 1), halfH = Math.max(.5f, cellH * .5f - 1);
        if (builtResolution == RETRO) { halfW = halfH = dotFull; }
        int cellColor = kindColor(world.cellHue());
        boolean lifting = attention > 0 || anyPulse();
        int quads = 0;
        for (int y = 0, i = 0; y < rows; y++) {
            float cy = originY + y * cellH;
            for (int x = 0; x < columns; x++, i++) {
                float glow = world.glow(i);
                if (glow < .03f) continue;
                float cx = originX + x * cellW;
                boolean pixel = anyInApp && inApp[i];
                if (pixel && !maskPixels) continue;                 // the apps stay dark
                float lift = lifting ? brightness(cx / width, cy / height, width, height) : 1;
                int alpha;
                if (s == CELLS) {
                    alpha = (int) (255 * glow * .85f * lift);
                    if (alpha < 3) continue;
                    quad(quads++, cx, cy, halfW, halfH, QuadPainter.withAlpha(cellColor, Math.min(255, alpha)));
                } else if (s == DOTS) {
                    alpha = (int) (255 * Math.min(1f, glow * 1.15f) * (pixel ? .75f : 1f) * lift);
                    if (alpha < 3) continue;
                    float r = dotFull * (.55f + .45f * glow);
                    quad(quads++, cx, cy, r, r, QuadPainter.withAlpha(kindColor(world.hue(i)), Math.min(255, alpha)));
                } else {
                    double strength = Math.min(1, world.strength(i) * 1.6);
                    alpha = (int) (255 * glow * (.07 + .23 * strength) * lift);
                    if (alpha < 3) continue;
                    quad(quads++, cx, cy, halo, halo, QuadPainter.withAlpha(kindColor(world.hue(i)), Math.min(255, alpha)));
                }
            }
        }
        return quads;
    }

    /** A passing pulse ring or a held finger brightens the cells there; their size and place never change. */
    private float brightness(double u, double v, int width, int height) {
        double extent = Math.min(width, height);
        double lift = 1;
        if (attention > 0) {
            double dx = (u - attentionU) * width / extent, dy = (v - attentionV) * height / extent;
            lift += attention * (.25 + .3 * affection) * Math.exp(-(dx * dx + dy * dy) / (.13 * .13));
        }
        for (int k = 0; k < PULSES; k++) {
            if (pulseStrength[k] <= 0) continue;
            double dx = (u - pulseU[k]) * width / extent, dy = (v - pulseV[k]) * height / extent;
            double ring = (Math.hypot(dx, dy) - (.03 + .42 * pulseAge[k])) / PULSE_WIDTH;
            if (Math.abs(ring) < 3) lift += .6 * pulseStrength[k] * (1 - pulseAge[k] / PULSE_LIFE) * Math.exp(-ring * ring);
        }
        return (float) Math.min(1.8, lift);
    }

    // ------------------------------------------------------------------ response

    private void respond(double dt) {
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
    }

    /**
     * Finds the cells under the home screen's apps whenever the layout or its
     * page moves. They stay dark, or, with apps as pixels, are held alive and
     * never evolve, so the world plays round them.
     */
    private void updateHome(int width, int height) {
        HomeLayout layout = homeLayout;
        double shift = homeShift;
        if (layout == maskLayout && shift == maskShift && maskPixels == appsAsPixels) return;
        maskLayout = layout; maskShift = shift; maskPixels = appsAsPixels;
        home.prepare(layout, shift, width, height, 0);
        boolean any = false;
        int columns = world.columns, rows = world.rows;
        for (int y = 0, i = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++, i++) {
                boolean in = home.active() && home.collide(originX + x * cellW, originY + y * cellH, contact);
                inApp[i] = in;
                any |= in;
            }
        }
        anyInApp = any;
        world.setFixed(appsAsPixels && any ? inApp : null);
    }

    private boolean anyPulse() {
        for (int k = 0; k < PULSES; k++) if (pulseStrength[k] > 0) return true;
        return false;
    }

    private void pulse(double u, double v, double strength) {
        int slot = 0;
        for (int k = 0; k < PULSES; k++) {
            if (pulseStrength[k] <= 0) { slot = k; break; }
            if (pulseAge[k] > pulseAge[slot]) slot = k;
        }
        pulseU[slot] = u; pulseV[slot] = v; pulseAge[slot] = 0; pulseStrength[slot] = clamp(strength, 0, 1.2);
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
