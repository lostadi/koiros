package org.ostadix.koilife;

import java.util.Random;

/**
 * The Life model's world: the Game of Life alone, with no dots. A toroidal
 * Conway field carries colour ({@link WorldTint}) that a few invisible
 * lineages paint as they wander, standing in for the lattice's bodies, so
 * colour still flows through the living cells. Sparks keep a thinning world
 * alive. Every hue here is a display hue in degrees. Pure Java and
 * allocation-free after construction, so it runs in the JVM tests.
 */
final class LifeWorld {
    /** The standard grid; a world may be finer (see the resolution choice). */
    static final int COLUMNS = 54, ROWS = 120, CELLS = COLUMNS * ROWS, LINEAGES = 4;
    final int columns, rows, cells;
    /** Cells per standard cell: radii given in standard cells are multiplied by this. */
    final double scale;
    private static final double TINT_FADE_SECONDS = 26, GLOW_SECONDS = .35;
    private static final double LIFE_DENSITY = .14, WANDER = .02, HUE_DEGREES_PER_SECOND = 6;
    private static final double TAP_CELLS = 4;
    private static final long SALT = 0x4C69666557726C64L;

    private final LifeField field;
    private final WorldTint tint;
    private final boolean[] alive;
    private final float[] glow;
    private final double[] lineageU = new double[LINEAGES], lineageV = new double[LINEAGES];
    private final double[] heading = new double[LINEAGES], lineageHue = new double[LINEAGES];
    private final double[] sample = new double[2], three = new double[3];
    private Random random;
    private int rate = 4;
    private double drift = 1, colour = 1;
    // A person's attention: lineages turn toward it and hurry, as forms come to look.
    private double attendU = .5, attendV = .5, attendPull;
    // A finger drawing: the colour it started on, and where it last laid life.
    private double strokeHue, strokeU = Double.NaN, strokeV = Double.NaN;
    /** The next colour a person makes: stepped by the golden angle, so taps and strokes span every hue. */
    private double nextHue;
    private static final double GOLDEN_DEGREES = 137.50776405, STROKE_TURN = 1.2;
    // Colours set the rules (an option): each cell's colour sets how often it
    // updates and its birth and survival counts, continuously; faint colour is Conway.
    private static final double[] PRIME_PERIODS = {2, 3, 5, 7, 11, 13};
    private final float[] phase;
    // Apps become pixels (an option): cells under the home screen's apps are held alive and never evolve.
    private final boolean[] fixed;
    private boolean anyFixed;
    private final LifeField.CellRule worldRule = this::nextCell;
    private boolean colourRules;

    LifeWorld(long seed) { this(seed, COLUMNS, ROWS); }

    LifeWorld(long seed, int columns, int rows) {
        this.columns = columns; this.rows = rows; cells = columns * rows;
        scale = columns / (double) COLUMNS;
        tint = new WorldTint(columns, rows);
        alive = new boolean[cells]; glow = new float[cells]; phase = new float[cells]; fixed = new boolean[cells];
        field = new LifeField(columns, rows, seed);
        field.setRate(rate);
        startLineages(seed);
        nextHue = random.nextDouble() * 360;
    }

    void configure(int newRate, boolean autoReseed) {
        rate = newRate == 1 ? 1 : 4;
        field.setRate(rate);
        field.setAutoReseed(autoReseed);
    }

    /** Drift moves the lineages; colour turns their hues. Each is held to [0.02, 2]. */
    void setSpeeds(double newDrift, double newColour) {
        drift = speed(newDrift, drift);
        colour = speed(newColour, colour);
    }

    /** Advances the world by a frame of {@code seconds}, at most one second. */
    void advance(double seconds) {
        if (!(seconds > 0)) return;
        double s = Math.min(1, seconds);
        for (int k = 0; k < LINEAGES; k++) {
            lineageHue[k] = wrap360(lineageHue[k] + colour * HUE_DEGREES_PER_SECOND * s);
            heading[k] += (random.nextDouble() - .5) * 2 * s;
            double hurry = 1;
            if (attendPull > 0) {
                double du = wrapHalf(attendU - lineageU[k]), dv = wrapHalf(attendV - lineageV[k]) * rows / columns;
                double turn = wrapPi(Math.atan2(dv, du) - heading[k]);
                heading[k] += turn * Math.min(1, 3 * attendPull * s);
                hurry = 1 + 5 * attendPull * Math.min(1, Math.hypot(du, dv) * 4);
            }
            lineageU[k] = wrap1(lineageU[k] + Math.cos(heading[k]) * WANDER * drift * hurry * s);
            lineageV[k] = wrap1(lineageV[k] + Math.sin(heading[k]) * WANDER * drift * hurry * s * columns / rows);
        }
        long before = field.getGeneration();
        int reseeds = field.getReseedCount();
        field.advance(s);
        long ticks = field.getReseedCount() != reseeds ? Math.max(1, field.getGeneration())
            : Math.max(0, field.getGeneration() - before);
        if (ticks == 0) return;
        double generationSeconds = ticks / (double) rate;
        tint.spread(field, generationSeconds, TINT_FADE_SECONDS);
        double amount = .22 * Math.min(1, generationSeconds * 2);
        for (int k = 0; k < LINEAGES; k++) {
            field.seedDisc(lineageU[k], lineageV[k], 1.8 * scale, .35);
            tint.paint(lineageU[k], lineageV[k], 4 * scale, lineageHue[k], amount);
        }
        sowSparks();
    }

    /** Eases each cell's glow toward whether it lives, with a 0.35-second time constant. */
    void ease(double seconds) {
        if (!(seconds > 0)) return;
        float e = (float) -Math.expm1(-Math.min(seconds, 10) / GLOW_SECONDS);
        field.copyCells(alive);
        for (int i = 0; i < cells; i++) glow[i] += ((alive[i] ? 1f : 0f) - glow[i]) * e;
    }

    float glow(int index) { return glow[index]; }
    double hue(int index) { return tint.hue(index); }
    double strength(int index) { return tint.strength(index); }
    /** The one colour of the Cells style: the first lineage's drifting hue. */
    double cellHue() { return lineageHue[0]; }

    /** A burst of life at the tap, in a fresh colour well away from the colour already there. */
    void tap(double u, double v) {
        if (!finite(u) || !finite(v)) return;
        field.seedDisc(u, v, TAP_CELLS * scale, .6);
        double hue = freshHue(u, v);
        tint.paint(u, v, (TAP_CELLS + 1.5) * scale, hue, 1);
        tint.paint(u, v, TAP_CELLS * .6 * scale, hue, 1);
    }

    /** The next golden-angle colour, turned half way round if it would land within 60 degrees of what is at (u, v). */
    double freshHue(double u, double v) {
        double hue = nextHue;
        nextHue = wrap360(nextHue + GOLDEN_DEGREES);
        tint.sample(wrap1(u), wrap1(v), sample);
        if (sample[1] > .1 && Math.abs(ThemeFollower.arc(hue - sample[0])) < 60) hue = wrap360(hue + 180);
        return hue;
    }

    /** Lineages turn toward (u, v) and hurry there with this pull in [0, 1]; 0 lets them wander. */
    void attend(double u, double v, double pull) {
        if (!finite(u) || !finite(v) || !finite(pull)) return;
        attendU = wrap1(u); attendV = wrap1(v);
        attendPull = Math.max(0, Math.min(1, pull));
    }

    /** A finger touches down: the stroke starts in a fresh colour, away from the one under it. */
    void beginStroke(double u, double v) {
        if (!finite(u) || !finite(v)) return;
        strokeHue = freshHue(u, v);
        strokeU = u; strokeV = v;
    }

    /** The finger moved to (u, v): life is laid along the way, its colour turning as it goes. */
    void stroke(double u, double v) {
        if (!finite(u) || !finite(v)) return;
        if (!finite(strokeU)) { beginStroke(u, v); return; }
        double du = (u - strokeU) * COLUMNS, dv = (v - strokeV) * ROWS;   // in standard cells
        double cells = Math.hypot(du, dv);
        if (cells < 1.5) return;
        int steps = (int) Math.min(40, Math.ceil(cells / 1.5));
        for (int k = 1; k <= steps; k++) {
            double t = k / (double) steps;
            double pu = wrap1(strokeU + (u - strokeU) * t), pv = wrap1(strokeV + (v - strokeV) * t);
            field.seedDisc(pu, pv, 1.4 * scale, .5);
            tint.paint(pu, pv, 2.4 * scale, wrap360(strokeHue + STROKE_TURN * cells * t), .85);
        }
        strokeHue = wrap360(strokeHue + STROKE_TURN * cells);   // the colour keeps turning as the finger travels
        strokeU = u; strokeV = v;
    }

    void endStroke() { strokeU = Double.NaN; strokeV = Double.NaN; }

    /** Coming back home: a ring of life gathers round (u, v), in every lineage's colour. */
    void gather(double u, double v, double strength) {
        if (!finite(u) || !finite(v) || !(strength > 0)) return;
        double s = Math.min(1, strength);
        int n = 6 + (int) (6 * s);
        double radius = .08 + .06 * s;
        for (int k = 0; k < n; k++) {
            double a = 2 * Math.PI * k / n;
            double pu = wrap1(u + Math.cos(a) * radius), pv = wrap1(v + Math.sin(a) * radius * columns / rows);
            field.seedDisc(pu, pv, 2.2 * scale, .55);
            tint.paint(pu, pv, 3.2 * scale, lineageHue[k % LINEAGES], .9);
        }
        field.seedDisc(u, v, 2.5 * scale, .5);
    }

    /** The colours of the apps a person spent time in arrive at the edges of the world, as in the lattice. */
    void tellDay(double[] hues, double[] weights, int count, double[] whereOut) {
        if (hues == null || weights == null) return;
        int n = Math.min(count, Math.min(hues.length, Math.min(weights.length, 4)));
        for (int k = 0; k < n; k++) {
            if (!finite(hues[k])) continue;
            double weight = Math.max(.2, Math.min(1, finite(weights[k]) ? weights[k] : .2));
            double u = (k & 1) == 0 ? .05 : .95;
            double v = .16 + .66 * (wrap360(hues[k] * 2.3 + k * 97) / 360);
            field.seedDisc(u, v, (3.5 + 3 * weight) * scale, .55);
            tint.paint(u, v, (7 + 6 * weight) * scale, wrap360(hues[k]), .95 * weight);
            if (whereOut != null && whereOut.length >= 2 * (k + 1)) { whereOut[2 * k] = u; whereOut[2 * k + 1] = v; }
        }
    }

    /** Whether each cell's colour sets its rule and tempo (true) or every cell follows Conway (false). */
    void setColourRules(boolean on) {
        if (on == colourRules) return;
        colourRules = on;
        java.util.Arrays.fill(phase, 0);
        field.setRule(colourRules || anyFixed ? worldRule : null);
    }

    /**
     * Cells held alive, which never evolve: the home screen's apps as pixels.
     * Null or all false frees every cell. Cells freed by a change of screen
     * evolve again from where they are.
     */
    void setFixed(boolean[] mask) {
        boolean any = false;
        for (int i = 0; i < cells; i++) { boolean f = mask != null && i < mask.length && mask[i]; fixed[i] = f; any |= f; }
        anyFixed = any;
        field.setRule(colourRules || anyFixed ? worldRule : null);
    }
    boolean isFixed(int i) { return anyFixed && fixed[i]; }

    private boolean nextCell(int i, boolean alive, int n) {
        if (anyFixed && fixed[i]) return true;
        return colourRules ? nextByColour(i, alive, n) : n == 3 || (alive && n == 2);
    }

    /**
     * The colour rule for one cell. Its tempo: a strongly coloured cell updates
     * once every p generations, p running through the primes 2, 3, 5, 7, 11, 13
     * round the colour circle and blending between them; in between updates it
     * keeps its state. Its rule: births need 3 neighbours, widening to 3 or 4
     * toward one side of the circle; survival needs 2 or 3, widening down to 1
     * on another side and up to 4 on a third. Every threshold moves smoothly
     * with hue and with how strong the colour is, so faint colour is plain Conway.
     */
    boolean nextByColour(int i, boolean alive, int n) {
        double strength = Math.min(1, tint.strength(i) * 1.6);
        if (!(strength > 0)) return n == 3 || (alive && n == 2);
        double hue = tint.hue(i);
        float p = phase[i] + (float) (1 / (1 + strength * (primePeriod(hue) - 1)));
        if (p < 1) { phase[i] = p; return alive; }
        phase[i] = p - 1;
        double a = Math.toRadians(hue);
        double birth = 3 + strength * .45 * (1 + Math.sin(a));
        double window = .55 + .5 * (birth - 3);
        double low = 2 - strength * 1.05 * Math.max(0, Math.cos(a));
        double high = 3 + strength * 1.2 * Math.max(0, Math.sin(a + 2.1));
        return alive ? n >= low && n <= high : Math.abs(n - birth) < window;
    }

    /** Generations between updates for a fully coloured cell: a prime at six hues, blended between them. */
    static double primePeriod(double hue) {
        double h = wrap360(hue) / 60;
        int k = (int) h;
        double t = h - k;
        return PRIME_PERIODS[k % 6] * (1 - t) + PRIME_PERIODS[(k + 1) % 6] * t;
    }

    double lineageU(int k) { return lineageU[k]; }
    double lineageV(int k) { return lineageV[k]; }

    /** The colours now lit, each weighted by how much it glows (and, in Glow, how strong it is). */
    void addColors(ThemeFollower follower, boolean oneColour) {
        for (int i = 0; i < cells; i++) {
            float g = glow[i];
            if (g <= .03f) continue;
            if (oneColour) follower.add(cellHue(), g);
            else follower.add(tint.hue(i), g * tint.strength(i));
        }
    }

    void reseed(long seed) {
        field.reseed(seed);
        tint.clear();
        java.util.Arrays.fill(glow, 0);
        startLineages(seed);
    }

    long generation() { return field.getGeneration(); }
    int population() { return field.getPopulation(); }
    void copyCells(boolean[] out) { field.copyCells(out); }
    /** Test entry point: replaces the cells. */
    void setCells(boolean[] cells) { field.setCells(cells); }

    private void startLineages(long seed) {
        random = new Random(seed ^ SALT);
        double base = random.nextDouble() * 360;
        for (int k = 0; k < LINEAGES; k++) {
            lineageU[k] = random.nextDouble();
            lineageV[k] = random.nextDouble();
            heading[k] = random.nextDouble() * 2 * Math.PI;
            lineageHue[k] = wrap360(base + k * 360.0 / LINEAGES);
        }
    }

    /** As the lattice's sparks: a thinning world gets a few small sparks, each in a lineage colour. */
    private void sowSparks() {
        double density = field.getPopulation() / (double) cells;
        if (density >= LIFE_DENSITY) return;
        int count = (int) Math.ceil((1 + Math.min(5, (LIFE_DENSITY - density) * 40)) * scale * scale);
        three[0] = lineageHue[0]; three[1] = lineageHue[1]; three[2] = lineageHue[2];
        double[] palette = KeyColours.diverse(three);
        for (int k = 0; k < count; k++) {
            double u = random.nextDouble(), v = random.nextDouble();
            field.seedDisc(u, v, 2.2 * scale, .5);
            double hue = random.nextBoolean() ? lineageHue[random.nextInt(LINEAGES)] : palette[random.nextInt(3)];
            tint.paint(u, v, 3 * scale, hue, .7);
        }
    }

    private static double speed(double value, double fallback) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return fallback;
        return Math.max(.02, Math.min(2, value));
    }
    private static boolean finite(double x) { return !Double.isNaN(x) && !Double.isInfinite(x); }
    private static double wrapHalf(double x) { return x - Math.floor(x + .5); }
    private static double wrapPi(double a) { return a - 2 * Math.PI * Math.floor((a + Math.PI) / (2 * Math.PI)); }
    private static double wrap1(double x) { return x - Math.floor(x); }
    private static double wrap360(double h) { h %= 360; return h < 0 ? h + 360 : h; }
}
