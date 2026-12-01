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
     * The hue at a point on one loop through the three colours (main, second,
     * third, back to main), so the colours can flow across the keys without a
     * seam. Any position wraps onto the loop.
     */
    static double loopHueAt(double[] hues, double position) {
        double s = (position - Math.floor(position)) * 3;
        int from = Math.min(2, (int) s);
        double t = s - from;
        return ThemeFollower.wrap(hues[from] + ThemeFollower.arc(hues[(from + 1) % 3] - hues[from]) * t);
    }

    /** How much of the loop the keyboard spans at once, left edge to right: all of it, so all three colours always show. */
    static final double SPAN = 1;

    /** The least separation, in degrees, between any two of the keyboard's colours. */
    static final double DIVERSE = 90;

    /**
     * The keyboard's three colours, kept diverse: the lattice's main colour as
     * it is, and the second and third as they are when they stand at least
     * {@link #DIVERSE} degrees from the others, otherwise moved: the second to a
     * third of the way round from the main colour, on its own side, the third
     * to the middle of the wider gap between the other two, so the keys always
     * show a spread of
     * colours even when the lattice is all one family.
     */
    static double[] diverse(double[] hues) {
        double main = hues[0];
        double second = hues[1], third = hues[2];
        double side = ThemeFollower.arc(second - main) >= 0 ? 1 : -1;
        if (Math.abs(ThemeFollower.arc(second - main)) < DIVERSE) second = ThemeFollower.wrap(main + 120 * side);
        if (Math.abs(ThemeFollower.arc(third - main)) < DIVERSE || Math.abs(ThemeFollower.arc(third - second)) < DIVERSE) {
            // The middle of the wider gap between the other two: at least 90 degrees from each.
            double between = ThemeFollower.arc(second - main);
            third = ThemeFollower.wrap(main + between / 2 + 180);
        }
        return new double[] {main, second, third};
    }

    /** A letter's colour as the colours flow: the loop shifted by the phase (0 to 1, once round). */
    static int flowingLetterAt(double[] hues, double position, double phase) {
        return letter(loopHueAt(hues, phase + position * SPAN));
    }

    /**
     * The colour a press brings: whichever of the lattice's three colours is
     * farthest from the key's colour now, so a press always shows; if the three
     * are close together, a colour well round the circle instead.
     */
    static double pressHue(double[] hues, double current) {
        double best = hues[0], far = -1;
        for (double h : hues) {
            double d = Math.abs(ThemeFollower.arc(h - current));
            if (d > far) { far = d; best = h; }
        }
        return far >= 60 ? best : ThemeFollower.wrap(current + 150);
    }

    /**
     * A key's letter with the life world over it: the flowing colour pulled
     * toward the wave's colour by its stain, and while the key is lit, a flash
     * toward white.
     */
    static int livingLetter(double flowing, double wave, double stain, boolean lit) {
        double s = Math.max(0, Math.min(1, stain));
        int rgb = letter(ThemeFollower.wrap(flowing + ThemeFollower.arc(wave - flowing) * s));
        if (!lit) return rgb;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        r += (255 - r) * 2 / 5; g += (255 - g) * 2 / 5; b += (255 - b) * 2 / 5;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /**
     * Moves the shown hues toward the wallpaper's, the short way round, by the
     * fraction of the remaining distance that has elapsed, so new colours glide
     * in rather than jump.
     */
    static void ease(double[] shown, double[] target, double fraction) {
        double f = Math.max(0, Math.min(1, fraction));
        for (int k = 0; k < 3; k++) shown[k] = ThemeFollower.wrap(shown[k] + ThemeFollower.arc(target[k] - shown[k]) * f);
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
