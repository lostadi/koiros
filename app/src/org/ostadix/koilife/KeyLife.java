/*
 * Koiros: presses spread across the keyboard like life. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

/**
 * The keys as cells of a small life world. Pressing a key lights it in a new
 * lattice colour, and the light spreads to the keys around it, generation by
 * generation, in the manner of the Game of Life: a resting key comes alive when
 * one or two of its neighbours are lit, but not three or more (crowded keys
 * stay dark), so waves leave gaps, and where two waves meet they cancel. A lit
 * key rests for a few generations before it can light again (an excitable
 * medium, as in Greenberg and Hastings), so the light travels outward instead
 * of flickering in place. Each press is its own wave, and a wave lights each
 * key at most once, so every wave dies away. Keys keep a stain of the colour
 * that lit them, fading back to the flowing colours. No Android types: the
 * tests run it directly.
 */
final class KeyLife {
    /** One generation. */
    static final long GENERATION_MS = 90;
    /** Generations a key rests after it has been lit. */
    static final int RESTING = 2;
    /** The stain of a wave's colour fades with this time constant. */
    static final double STAIN_MS = 1400;
    /** At most this many generations are caught up at once, after a pause. */
    private static final int CATCH_UP = 8;

    private final int[][] neighbours;
    /** 0 at rest, 1 lit, 2 .. RESTING + 1 resting. */
    private final int[] state;
    private final double[] hue;
    private final double[] stain;
    /** The newest wave that has lit each key; a wave never lights a key twice. */
    private final int[] wave;
    private final int[] seen;
    private int waves;
    private long carry;

    /**
     * Keys are rectangles; two are neighbours when the gaps between them, across
     * and down, are under the slack (a fraction of a common key's size), so
     * diagonal keys touch too and a wide key such as space has many neighbours.
     */
    KeyLife(float[] left, float[] top, float[] right, float[] bottom, float slackX, float slackY) {
        int n = left.length;
        neighbours = new int[n][];
        state = new int[n];
        hue = new double[n];
        stain = new double[n];
        wave = new int[n];
        seen = new int[n];
        int[] found = new int[n];
        for (int i = 0; i < n; i++) {
            int count = 0;
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                float gapX = Math.max(left[j] - right[i], left[i] - right[j]);
                float gapY = Math.max(top[j] - bottom[i], top[i] - bottom[j]);
                if (gapX < slackX && gapY < slackY) found[count++] = j;
            }
            neighbours[i] = java.util.Arrays.copyOf(found, count);
        }
    }

    int size() { return state.length; }

    int[] neighboursOf(int cell) { return neighbours[cell].clone(); }

    /** A press: the key lights in this colour and starts a new wave. */
    void press(int cell, double colour) {
        if (cell < 0 || cell >= state.length) return;
        waves++;
        state[cell] = 1;
        hue[cell] = colour;
        stain[cell] = 1;
        wave[cell] = waves;
        seen[cell] = waves;
    }

    /** Time passes: stains fade, and a generation runs every {@link #GENERATION_MS}. */
    void advance(long ms) {
        if (ms <= 0) return;
        double fade = Math.exp(-ms / STAIN_MS);
        for (int i = 0; i < stain.length; i++) if (state[i] != 1) stain[i] *= fade;
        carry += ms;
        int steps = 0;
        while (carry >= GENERATION_MS) {
            carry -= GENERATION_MS;
            if (steps++ < CATCH_UP) step();
        }
    }

    /** One generation. */
    void step() {
        int n = state.length;
        int[] next = new int[n];
        for (int i = 0; i < n; i++) {
            int s = state[i];
            if (s == 1) next[i] = 2;
            else if (s > 1) next[i] = s > RESTING ? 0 : s + 1;
            else {
                int lit = 0, newest = 0;
                double x = 0, y = 0;
                for (int j : neighbours[i]) {
                    if (state[j] != 1) continue;
                    lit++;
                    newest = Math.max(newest, wave[j]);
                    x += Math.cos(Math.toRadians(hue[j]));
                    y += Math.sin(Math.toRadians(hue[j]));
                }
                if ((lit == 1 || lit == 2) && newest > seen[i]) {
                    next[i] = -1;   // born this generation; filled in below
                    wave[i] = newest;
                    // Where waves of different colours meet, the newborn takes their blend.
                    hue[i] = ThemeFollower.wrap(Math.toDegrees(Math.atan2(y, x)));
                }
            }
        }
        for (int i = 0; i < n; i++) {
            if (next[i] == -1) {
                next[i] = 1;
                stain[i] = 1;
                seen[i] = wave[i];
            }
            state[i] = next[i];
        }
    }

    boolean lit(int cell) { return state[cell] == 1; }

    /** How strongly the wave's colour still shows on this key, 0 to 1. */
    double stain(int cell) { return stain[cell]; }

    /** The colour of the wave that last lit this key. */
    double hue(int cell) { return hue[cell]; }

    /** Whether anything is still moving or fading, so the keys need drawing. */
    boolean busy() {
        for (int i = 0; i < state.length; i++) if (state[i] != 0 || stain[i] > .02) return true;
        return false;
    }
}
