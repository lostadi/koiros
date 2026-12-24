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
    static final int COLUMNS = 54, ROWS = 120, CELLS = COLUMNS * ROWS, LINEAGES = 4;
    private static final double TINT_FADE_SECONDS = 26, GLOW_SECONDS = .35;
    private static final double LIFE_DENSITY = .14, WANDER = .02, HUE_DEGREES_PER_SECOND = 6;
    private static final double TAP_CELLS = 4;
    private static final long SALT = 0x4C69666557726C64L;

    private final LifeField field;
    private final WorldTint tint = new WorldTint(COLUMNS, ROWS);
    private final boolean[] alive = new boolean[CELLS];
    private final float[] glow = new float[CELLS];
    private final double[] lineageU = new double[LINEAGES], lineageV = new double[LINEAGES];
    private final double[] heading = new double[LINEAGES], lineageHue = new double[LINEAGES];
    private final double[] sample = new double[2], three = new double[3];
    private Random random;
    private int rate = 4;
    private double drift = 1, colour = 1;

    LifeWorld(long seed) {
        field = new LifeField(COLUMNS, ROWS, seed);
        field.setRate(rate);
        startLineages(seed);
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
            lineageU[k] = wrap1(lineageU[k] + Math.cos(heading[k]) * WANDER * drift * s);
            lineageV[k] = wrap1(lineageV[k] + Math.sin(heading[k]) * WANDER * drift * s * COLUMNS / ROWS);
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
            field.seedDisc(lineageU[k], lineageV[k], 1.8, .35);
            tint.paint(lineageU[k], lineageV[k], 4, lineageHue[k], amount);
        }
        sowSparks();
    }

    /** Eases each cell's glow toward whether it lives, with a 0.35-second time constant. */
    void ease(double seconds) {
        if (!(seconds > 0)) return;
        float e = (float) -Math.expm1(-Math.min(seconds, 10) / GLOW_SECONDS);
        field.copyCells(alive);
        for (int i = 0; i < CELLS; i++) glow[i] += ((alive[i] ? 1f : 0f) - glow[i]) * e;
    }

    float glow(int index) { return glow[index]; }
    double hue(int index) { return tint.hue(index); }
    double strength(int index) { return tint.strength(index); }
    /** The one colour of the Cells style: the first lineage's drifting hue. */
    double cellHue() { return lineageHue[0]; }

    /** A burst of life at the tap, painted in the lineage hue farthest from the colour already there. */
    void tap(double u, double v) {
        if (Double.isNaN(u) || Double.isNaN(v) || Double.isInfinite(u) || Double.isInfinite(v)) return;
        field.seedDisc(u, v, TAP_CELLS, .6);
        tint.sample(u, v, sample);
        double hue = lineageHue[0], far = -1;
        for (int k = 0; k < LINEAGES; k++) {
            double d = sample[1] > .05 ? Math.abs(ThemeFollower.arc(lineageHue[k] - sample[0])) : random.nextDouble();
            if (d > far) { far = d; hue = lineageHue[k]; }
        }
        tint.paint(u, v, TAP_CELLS + 1.5, hue, 1);
        tint.paint(u, v, TAP_CELLS * .6, hue, 1);
    }

    /** The colours now lit, each weighted by how much it glows (and, in Glow, how strong it is). */
    void addColors(ThemeFollower follower, boolean cells) {
        for (int i = 0; i < CELLS; i++) {
            float g = glow[i];
            if (g <= .03f) continue;
            if (cells) follower.add(cellHue(), g);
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
        double density = field.getPopulation() / (double) CELLS;
        if (density >= LIFE_DENSITY) return;
        int count = 1 + (int) Math.min(5, (LIFE_DENSITY - density) * 40);
        three[0] = lineageHue[0]; three[1] = lineageHue[1]; three[2] = lineageHue[2];
        double[] palette = KeyColours.diverse(three);
        for (int k = 0; k < count; k++) {
            double u = random.nextDouble(), v = random.nextDouble();
            field.seedDisc(u, v, 2.2, .5);
            double hue = random.nextBoolean() ? lineageHue[random.nextInt(LINEAGES)] : palette[random.nextInt(3)];
            tint.paint(u, v, 3, hue, .7);
        }
    }

    private static double speed(double value, double fallback) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return fallback;
        return Math.max(.02, Math.min(2, value));
    }
    private static double wrap1(double x) { return x - Math.floor(x); }
    private static double wrap360(double h) { h %= 360; return h < 0 ? h + 360 : h; }
}
