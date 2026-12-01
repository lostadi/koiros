package org.ostadix.koilife;

/** Presses spread across the keys like life, and always die away. */
public final class KeyLifeTest {
    private static int checks;
    // A QWERTY-shaped board: rows of 10, 9 and 7 keys plus a wide space bar, 100 x 150 px keys.
    private static final int[] ROWS = {10, 9, 7};
    private static final float W = 100, H = 150;

    public static void main(String[] args) {
        neighboursAreTheKeysAround();
        aPressSpreadsAcrossTheKeyboard();
        everyWaveDiesAway();
        aWaveLightsEachKeyOnce();
        crowdedKeysStayDark();
        meetingWavesBlendTheirColours();
        stainsFadeBackToTheFlow();
        pressesBringAColourThatShows();
        System.out.println("KeyLifeTest passed: " + checks + " checks");
    }

    private static KeyLife board() {
        int n = 1;
        for (int r : ROWS) n += r;
        float[] l = new float[n], t = new float[n], rt = new float[n], b = new float[n];
        int k = 0;
        for (int row = 0; row < ROWS.length; row++) {
            float offset = (10 - ROWS[row]) * W / 2;
            for (int c = 0; c < ROWS[row]; c++, k++) {
                l[k] = offset + c * W + 5; rt[k] = offset + (c + 1) * W - 5;
                t[k] = row * H + 5; b[k] = (row + 1) * H - 5;
            }
        }
        l[k] = 2 * W + 5; rt[k] = 8 * W - 5; t[k] = 3 * H + 5; b[k] = 4 * H - 5;   // space
        return new KeyLife(l, t, rt, b, W * .4f, H * .4f);
    }

    private static int lit(KeyLife life) {
        int n = 0;
        for (int i = 0; i < life.size(); i++) if (life.lit(i)) n++;
        return n;
    }

    private static void neighboursAreTheKeysAround() {
        KeyLife life = board();
        int[] q = life.neighboursOf(0);
        check(q.length == 2, "q should touch w and a: " + q.length);
        int[] g = life.neighboursOf(14);   // g, in the middle row
        check(g.length >= 6, "A middle key should touch at least six: " + g.length);
        check(life.neighboursOf(life.size() - 1).length >= 6, "Space should touch the bottom row");
        for (int i = 0; i < life.size(); i++)
            for (int j : life.neighboursOf(i)) {
                boolean back = false;
                for (int m : life.neighboursOf(j)) back |= m == i;
                check(back, "Neighbours are not mutual: " + i + ", " + j);
            }
    }

    private static void aPressSpreadsAcrossTheKeyboard() {
        KeyLife life = board();
        life.press(0, 300);
        boolean[] ever = new boolean[life.size()];
        for (int gen = 0; gen < 40; gen++) {
            for (int i = 0; i < life.size(); i++) if (life.lit(i)) ever[i] = true;
            life.step();
        }
        int reached = 0;
        for (boolean e : ever) if (e) reached++;
        check(reached >= life.size() / 2, "A press on q reached only " + reached + " of " + life.size() + " keys");
        check(ever[9], "A press on q never reached p");
    }

    private static void everyWaveDiesAway() {
        java.util.Random random = new java.util.Random(7);
        for (int trial = 0; trial < 300; trial++) {
            KeyLife life = board();
            for (int p = 0; p < 1 + random.nextInt(6); p++) {
                life.press(random.nextInt(life.size()), random.nextInt(360));
                for (int s = random.nextInt(4); s > 0; s--) life.step();
            }
            int gen = 0;
            while (lit(life) > 0 && gen < 200) { life.step(); gen++; }
            check(lit(life) == 0, "A wave was still alive after 200 generations (trial " + trial + ")");
            life.advance(20_000);
            check(!life.busy(), "The keyboard never settled (trial " + trial + ")");
        }
    }

    private static void aWaveLightsEachKeyOnce() {
        KeyLife life = board();
        life.press(14, 120);
        int[] times = new int[life.size()];
        for (int gen = 0; gen < 60; gen++) {
            for (int i = 0; i < life.size(); i++) if (life.lit(i)) times[i]++;
            life.step();
        }
        for (int i = 0; i < life.size(); i++) check(times[i] <= 1, "Key " + i + " was lit " + times[i] + " times by one wave");
    }

    private static void crowdedKeysStayDark() {
        // One generation after a press, the pressed key rests and its neighbours are lit;
        // a key touching three or more of them is not born in the next.
        KeyLife life = board();
        life.press(14, 0);
        life.step();
        int[] lit1 = new int[life.size()];
        for (int i = 0; i < life.size(); i++) lit1[i] = life.lit(i) ? 1 : 0;
        boolean[] before = new boolean[life.size()];
        for (int i = 0; i < life.size(); i++) before[i] = life.lit(i);
        life.step();
        int crowded = 0;
        for (int i = 0; i < life.size(); i++) {
            int n = 0;
            for (int j : life.neighboursOf(i)) n += lit1[j];
            if (!before[i] && i != 14 && n >= 3) {
                crowded++;
                check(!life.lit(i), "A key with " + n + " lit neighbours came alive");
            }
        }
        check(crowded > 0, "The board never crowded a key, so the rule went untested");
    }

    private static void meetingWavesBlendTheirColours() {
        KeyLife life = board();
        life.press(0, 0);
        life.press(9, 120);
        boolean blended = false;
        for (int gen = 0; gen < 20; gen++) {
            life.step();
            for (int i = 0; i < life.size(); i++) {
                if (!life.lit(i)) continue;
                double h = life.hue(i);
                if (Math.abs(ThemeFollower.arc(h - 0)) > 5 && Math.abs(ThemeFollower.arc(h - 120)) > 5) blended = true;
            }
        }
        check(blended, "Where two waves met, no key took their blend");
    }

    private static void stainsFadeBackToTheFlow() {
        KeyLife life = board();
        life.press(3, 200);
        check(life.stain(3) == 1, "A pressed key is not fully stained");
        life.advance(KeyLife.GENERATION_MS);
        life.advance((long) KeyLife.STAIN_MS);
        check(life.stain(3) < .45 && life.stain(3) > .25, "The stain did not fade by about e: " + life.stain(3));
        check(KeyColours.livingLetter(40, 200, 0, false) == KeyColours.letter(40), "An unstained key is not the flow");
        check(KeyColours.livingLetter(40, 200, 1, false) == KeyColours.letter(200), "A stained key is not the wave's colour");
        int flash = KeyColours.livingLetter(40, 200, 1, true), plain = KeyColours.letter(200);
        check((flash >> 16 & 255) >= (plain >> 16 & 255) && (flash >> 8 & 255) >= (plain >> 8 & 255)
            && (flash & 255) >= (plain & 255) && flash != plain, "A lit key does not flash brighter");
    }

    private static void pressesBringAColourThatShows() {
        double[] h = {10, 130, 250};
        check(KeyColours.pressHue(h, 12) == 130 || KeyColours.pressHue(h, 12) == 250, "A press brought its own colour back");
        check(KeyColours.pressHue(h, 190) == 10, "A press did not bring the farthest colour");
        double[] close = {100, 110, 120};
        double p = KeyColours.pressHue(close, 110);
        check(Math.abs(ThemeFollower.arc(p - 110)) >= 120, "Close colours gave a press that does not show: " + p);
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
}
