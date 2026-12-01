/*
 * Koiros: the keyboard's colours from the lattice's. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

/**
 * The Koiros keyboard draws its letters in the colours the lattice is showing.
 * The pond's three dominant hues (the same ones the theme follows) run across
 * the keyboard as one gradient, main colour at the left, the second in the
 * middle, the third at the right, so each key's letter is the lattice's neon
 * for where it sits. The keys sit on near-black tinted by the main colour, as
 * the dots glow on a dark pond. No Android types: the same code runs in the
 * tests.
 */
final class KeyColours {
    private KeyColours() { }

    /** The hue at a position across the keyboard (0 left, 1 right): main, then second, then third. */
    static double hueAt(double[] hues, double position) {
        double p = Math.max(0, Math.min(1, position)) * 2;
        int from = p < 1 ? 0 : 1;
        double t = p - from;
        // Along the shorter way round the colour circle, as the lattice's own gradients flow.
        return ThemeFollower.wrap(hues[from] + ThemeFollower.arc(hues[from + 1] - hues[from]) * t);
    }

    /**
     * The letter colour: the lattice's neon at this hue, lifted toward white for
     * the dark hues (blue, violet) so it reads on near-black.
     */
    static int letter(double hue) {
        int rgb = ThemeFollower.neon(hue);
        double lift = .5 * Math.pow(Math.max(0, Math.cos(Math.toRadians(hue - 240))), 2);
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        r += (int) Math.round((255 - r) * lift);
        g += (int) Math.round((255 - g) * lift);
        b += (int) Math.round((255 - b) * lift);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** A letter's colour at a position across the keyboard. */
    static int letterAt(double[] hues, double position) {
        return letter(hueAt(hues, position));
    }

    /** Hint letters: the same neon, a little softer. */
    static int hintAt(double[] hues, double position) {
        return letterAt(hues, position) & 0x00FFFFFF | 0xC0000000;
    }

    /** The keyboard's background: near black, tinted by the main colour. */
    static int background(double[] hues) {
        return ThemeFollower.hsv(hues[0], .5, .055);
    }

    /** Whether hues have moved enough since the last drawn set to draw the keys again. */
    static boolean moved(double[] drawn, double[] now, double degrees) {
        if (drawn == null || Double.isNaN(drawn[0])) return true;
        for (int k = 0; k < 3; k++) if (Math.abs(ThemeFollower.arc(now[k] - drawn[k])) >= degrees) return true;
        return false;
    }
}
