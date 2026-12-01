package org.ostadix.koilife;

/** The keyboard's letters are the lattice's colours, running across the keys. */
public final class KeyColoursTest {
    private static int checks;

    public static void main(String[] args) {
        endsAreTheMainAndThirdColours();
        middleIsTheSecondColour();
        gradientTakesTheShortWayRound();
        lettersAreTheLatticeNeon();
        darkHuesAreLiftedToRead();
        backgroundIsNearBlack();
        redrawsOnlyWhenColoursMove();
        flowLoopsWithoutASeam();
        newColoursGlideIn();
        paletteIsAlwaysDiverse();
        System.out.println("KeyColoursTest passed: " + checks + " checks");
    }

    private static void endsAreTheMainAndThirdColours() {
        double[] h = {120, 200, 300};
        near(KeyColours.hueAt(h, 0), 120, 1e-9, "Left edge is not the main colour");
        near(KeyColours.hueAt(h, 1), 300, 1e-9, "Right edge is not the third colour");
        near(KeyColours.hueAt(h, -3), 120, 1e-9, "Positions are not clamped at the left");
        near(KeyColours.hueAt(h, 7), 300, 1e-9, "Positions are not clamped at the right");
    }

    private static void middleIsTheSecondColour() {
        double[] h = {120, 200, 300};
        near(KeyColours.hueAt(h, .5), 200, 1e-9, "Middle is not the second colour");
        near(KeyColours.hueAt(h, .25), 160, 1e-9, "Quarter is not between main and second");
    }

    private static void gradientTakesTheShortWayRound() {
        double[] h = {350, 30, 90};
        double q = KeyColours.hueAt(h, .25);   // halfway from 350 to 30 through red, not through cyan
        near(q, 10, 1e-9, "Gradient went the long way round the colour circle: " + q);
    }

    private static void lettersAreTheLatticeNeon() {
        for (double hue = 0; hue < 360; hue += 15) {
            if (Math.abs(ThemeFollower.arc(hue - 240)) < 90) continue;   // lifted hues are tested below
            check(KeyColours.letter(hue) == ThemeFollower.neon(hue), "Letter is not the lattice neon at " + hue);
        }
        check((KeyColours.letterAt(new double[] {0, 0, 0}, .5) >>> 24) == 255, "Letters are not opaque");
        check((KeyColours.hintAt(new double[] {0, 0, 0}, .5) >>> 24) == 0xC0, "Hints are not softer");
    }

    private static void darkHuesAreLiftedToRead() {
        int blue = KeyColours.letter(240);
        check(luminance(blue) > luminance(ThemeFollower.neon(240)) + .05, "Blue letters were not lifted");
        for (double hue = 0; hue < 360; hue += 5) {
            double contrast = (luminance(KeyColours.letter(hue)) + .05)
                / (luminance(KeyColours.background(new double[] {hue, hue, hue})) + .05);
            check(contrast >= 4.5, "Letters do not read on the background at hue " + hue + ": " + contrast);
        }
    }

    private static void backgroundIsNearBlack() {
        for (double hue = 0; hue < 360; hue += 30) {
            int bg = KeyColours.background(new double[] {hue, 0, 0});
            check((bg >> 16 & 255) <= 16 && (bg >> 8 & 255) <= 16 && (bg & 255) <= 16, "Background is not near black at " + hue);
        }
    }

    private static void redrawsOnlyWhenColoursMove() {
        double[] drawn = {100, 200, 300};
        check(KeyColours.moved(null, drawn, 4), "First colours were not drawn");
        check(KeyColours.moved(new double[] {Double.NaN, 0, 0}, drawn, 4), "Unset colours were not drawn");
        check(!KeyColours.moved(drawn, new double[] {102, 198, 303}, 4), "Small moves redrew the keys");
        check(KeyColours.moved(drawn, new double[] {100, 200, 305}, 4), "A moved colour did not redraw");
        check(KeyColours.moved(new double[] {358, 0, 0}, new double[] {4, 0, 0}, 4), "A move across red was missed");
    }

    private static void flowLoopsWithoutASeam() {
        double[] h = {120, 200, 300};
        near(KeyColours.loopHueAt(h, 0), 120, 1e-9, "Loop does not start at the main colour");
        near(KeyColours.loopHueAt(h, 1.0 / 3), 200, 1e-9, "Loop does not pass the second colour");
        near(KeyColours.loopHueAt(h, 2.0 / 3), 300, 1e-9, "Loop does not pass the third colour");
        near(KeyColours.loopHueAt(h, 1 - 1e-12), 120, 1e-6, "Loop has a seam where it closes");
        near(KeyColours.loopHueAt(h, 1.25), KeyColours.loopHueAt(h, .25), 1e-9, "Positions do not wrap onto the loop");
        near(KeyColours.loopHueAt(h, -.25), KeyColours.loopHueAt(h, .75), 1e-9, "Negative positions do not wrap");
        // Small steps in phase are small steps in colour everywhere: no jumps as it flows.
        for (double p = 0; p < 2; p += .001) {
            check(Math.abs(ThemeFollower.arc(KeyColours.loopHueAt(h, p + .001) - KeyColours.loopHueAt(h, p))) < 1,
                "Flow jumps at " + p);
        }
        check(KeyColours.flowingLetterAt(h, 0, .25) == KeyColours.letter(KeyColours.loopHueAt(h, .25)),
            "The phase does not shift the left edge");
        check(KeyColours.flowingLetterAt(h, 1, 0) == KeyColours.letter(KeyColours.loopHueAt(h, KeyColours.SPAN)),
            "The right edge is not one span along");
    }

    private static void newColoursGlideIn() {
        double[] shown = {350, 100, 200};
        KeyColours.ease(shown, new double[] {10, 100, 260}, .5);
        near(shown[0], 0, 1e-9, "Did not glide the short way across red");
        near(shown[1], 100, 1e-9, "A settled colour moved");
        near(shown[2], 230, 1e-9, "Did not glide halfway");
        KeyColours.ease(shown, new double[] {10, 100, 260}, 7);
        near(shown[2], 260, 1e-9, "A full step did not arrive");
    }

    private static void paletteIsAlwaysDiverse() {
        java.util.Random random = new java.util.Random(11);
        for (int trial = 0; trial < 20000; trial++) {
            double[] h = {random.nextDouble() * 360, random.nextDouble() * 360, random.nextDouble() * 360};
            if (trial % 3 == 0) { h[1] = h[0] + random.nextGaussian() * 15; h[2] = h[0] + random.nextGaussian() * 15; }
            double[] d = KeyColours.diverse(h);
            near(d[0], h[0], 1e-9, "The main colour moved");
            for (int a = 0; a < 3; a++)
                for (int b = a + 1; b < 3; b++)
                    check(Math.abs(ThemeFollower.arc(d[a] - d[b])) >= KeyColours.DIVERSE - 1e-9,
                        "Colours " + java.util.Arrays.toString(d) + " from " + java.util.Arrays.toString(h) + " are not diverse");
        }
        double[] spread = {10, 130, 250};
        double[] kept = KeyColours.diverse(spread);
        for (int k = 0; k < 3; k++) near(kept[k], spread[k], 1e-9, "Already diverse colours were moved");
        // Across the keyboard, the whole loop shows: every colour appears somewhere.
        for (int k = 0; k < 3; k++) {
            boolean shows = false;
            for (double x = 0; x <= 1; x += .01)
                shows |= Math.abs(ThemeFollower.arc(KeyColours.loopHueAt(kept, .37 + x * KeyColours.SPAN) - kept[k])) < 3;
            check(shows, "Colour " + k + " does not show across the keyboard");
        }
    }

    private static double luminance(int rgb) {
        double r = channel(rgb >> 16 & 255), g = channel(rgb >> 8 & 255), b = channel(rgb & 255);
        return .2126 * r + .7152 * g + .0722 * b;
    }

    private static double channel(int c) {
        double x = c / 255.0;
        return x <= .03928 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4);
    }

    private static void near(double a, double b, double tolerance, String message) {
        check(Math.abs(ThemeFollower.arc(a - b)) <= tolerance, message + " (" + a + " vs " + b + ")");
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
}
