package org.ostadix.koilife;

/** Run with java org.ostadix.koilife.LifeWorldTest; no Android or test library needed. */
public final class LifeWorldTest {
    private static int checks;
    private static final int C = LifeWorld.COLUMNS;

    public static void main(String[] args) {
        advancesAtChosenRate();
        clampsLongGaps();
        lineagesPaintTheWorld();
        tapSeedsLifeAndColour();
        staysAliveWithoutAutoReseed();
        glowEasesTowardLife();
        cellHueFollowsColourSpeed();
        colorsAreFiniteWhenEmpty();
        reproducibleFromSeed();
        strokeLaysLifeAlongTheFinger();
        attentionDrawsLineages();
        gatherRingsTheWelcome();
        dayColoursArriveAtEdges();
        colourRulesAreContinuousAndPrime();
        peopleMakeEveryColour();
        finerWorldsScaleTheirReach();
        appsHeldAsLivingPixels();
        System.out.println("LifeWorldTest passed: " + checks + " checks");
    }

    private static void advancesAtChosenRate() {
        LifeWorld w = new LifeWorld(3);
        w.configure(4, false);
        long g0 = w.generation();
        w.advance(1.0);
        check(w.generation() - g0 == 4, "4 Hz gives four generations a second");
        w.configure(1, false);
        long g1 = w.generation();
        w.advance(1.0);
        check(w.generation() - g1 == 1, "1 Hz gives one generation a second");
    }

    private static void clampsLongGaps() {
        LifeWorld w = new LifeWorld(4);
        w.configure(4, false);
        long g0 = w.generation();
        w.advance(3600);
        check(w.generation() - g0 == 4, "an hour-long gap is taken as one second");
        w.advance(Double.NaN);
        w.advance(-5);
        check(w.generation() - g0 == 4, "NaN and negative gaps do nothing");
    }

    private static void lineagesPaintTheWorld() {
        LifeWorld w = new LifeWorld(5);
        w.configure(4, true);
        for (int k = 0; k < 20; k++) w.advance(.25);
        int coloured = 0;
        for (int i = 0; i < LifeWorld.CELLS; i++) if (w.strength(i) > .05) coloured++;
        check(coloured >= 200, "lineages colour at least 200 cells, got " + coloured);
    }

    private static void tapSeedsLifeAndColour() {
        LifeWorld w = new LifeWorld(6);
        w.configure(4, false);
        w.setCells(new boolean[LifeWorld.CELLS]);
        w.tap(.5, .5);
        boolean[] alive = new boolean[LifeWorld.CELLS];
        w.copyCells(alive);
        int near = 0;
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            if (dx * dx + dy * dy <= 16 && alive[(60 + dy) * C + 27 + dx]) near++;
        }
        check(near >= 10, "a tap brings at least 10 cells to life, got " + near);
        check(w.strength(60 * C + 27) > .5, "a tap paints strong colour at its centre");
    }

    private static void staysAliveWithoutAutoReseed() {
        LifeWorld w = new LifeWorld(7);
        w.configure(4, false);
        w.setCells(new boolean[LifeWorld.CELLS]);
        for (int k = 0; k < 5; k++) w.advance(1.0);
        check(w.population() > 0, "sparks keep an emptied world alive without auto reseed");
    }

    private static void glowEasesTowardLife() {
        LifeWorld w = new LifeWorld(8);
        boolean[] cells = new boolean[LifeWorld.CELLS];
        cells[10 * C + 10] = true;
        w.setCells(cells);
        w.ease(.35);
        float lit = w.glow(10 * C + 10);
        check(lit > .55f && lit < .7f, "one time constant gives about 63% glow, got " + lit);
        w.ease(3);
        check(w.glow(10 * C + 10) > .99f, "glow reaches full after a few time constants");
        w.setCells(new boolean[LifeWorld.CELLS]);
        w.ease(2);
        check(w.glow(10 * C + 10) < .03f, "a dead cell's glow fades within two seconds");
    }

    private static void cellHueFollowsColourSpeed() {
        double slow = hueTravel(.02), fast = hueTravel(2.0);
        check(slow > 0, "the slowest colour drift still moves the hue");
        double ratio = fast / slow;
        check(ratio >= 80 && ratio <= 120, "hue travel is proportional to colour speed, ratio " + ratio);
    }

    private static double hueTravel(double colour) {
        LifeWorld w = new LifeWorld(9);
        w.setSpeeds(1, colour);
        double travel = 0, last = w.cellHue();
        for (int k = 0; k < 100; k++) {
            w.advance(.1);
            double now = w.cellHue();
            travel += Math.abs(ThemeFollower.arc(now - last));
            last = now;
        }
        return travel;
    }

    private static void colorsAreFiniteWhenEmpty() {
        LifeWorld w = new LifeWorld(10);
        w.setCells(new boolean[LifeWorld.CELLS]);
        w.ease(3);
        for (boolean cells : new boolean[] {false, true}) {
            ThemeFollower f = new ThemeFollower();
            w.addColors(f, cells);
            double[] out = new double[3];
            check(f.peaks(out) == 0, "an empty world adds no colours");
            for (double v : out) check(!Double.isNaN(v), "no NaN colours");
        }
    }

    private static void reproducibleFromSeed() {
        LifeWorld a = new LifeWorld(11), b = new LifeWorld(11);
        for (LifeWorld w : new LifeWorld[] {a, b}) {
            w.configure(4, true);
            for (int k = 0; k < 12; k++) w.advance(.3);
            w.tap(.2, .7);
            w.advance(.5);
        }
        boolean[] ca = new boolean[LifeWorld.CELLS], cb = new boolean[LifeWorld.CELLS];
        a.copyCells(ca); b.copyCells(cb);
        check(java.util.Arrays.equals(ca, cb), "same seed and calls give the same world");
        check(a.cellHue() == b.cellHue(), "same seed and calls give the same hue");
    }

    private static int liveNear(LifeWorld w, int cx, int cy, int r) {
        boolean[] cells = new boolean[LifeWorld.CELLS];
        w.copyCells(cells);
        int n = 0;
        for (int y = cy - r; y <= cy + r; y++)
            for (int x = cx - r; x <= cx + r; x++)
                if (cells[((y + LifeWorld.ROWS) % LifeWorld.ROWS) * C + (x + C) % C]) n++;
        return n;
    }

    private static void strokeLaysLifeAlongTheFinger() {
        LifeWorld w = new LifeWorld(11);
        w.setCells(new boolean[LifeWorld.CELLS]);
        w.beginStroke(.2, .5);
        w.stroke(.8, .5);
        int row = (int) (.5 * LifeWorld.ROWS);
        check(liveNear(w, (int) (.35 * C), row, 2) > 3, "life laid partway along the stroke");
        check(liveNear(w, (int) (.65 * C), row, 2) > 3, "life laid further along the stroke");
        check(liveNear(w, (int) (.5 * C), row + 30, 3) == 0, "nothing laid away from the stroke");
        check(w.strength(row * C + C / 2) > .3, "the stroke carries colour");
        w.endStroke();
        w.stroke(.9, .9);
        check(liveNear(w, (int) (.9 * C), (int) (.9 * LifeWorld.ROWS), 2) == 0, "a new stroke starts without a line from the old one");
        w.stroke(Double.NaN, .5);
    }

    private static double meanDistance(LifeWorld w, double u, double v) {
        double sum = 0;
        for (int k = 0; k < LifeWorld.LINEAGES; k++) {
            double du = w.lineageU(k) - u, dv = w.lineageV(k) - v;
            du -= Math.floor(du + .5); dv -= Math.floor(dv + .5);
            sum += Math.hypot(du, dv);
        }
        return sum / LifeWorld.LINEAGES;
    }

    private static void attentionDrawsLineages() {
        LifeWorld free = new LifeWorld(21), drawn = new LifeWorld(21);
        drawn.attend(.5, .5, 1);
        for (int k = 0; k < 120; k++) { free.advance(.1); drawn.advance(.1); }
        check(meanDistance(drawn, .5, .5) < meanDistance(free, .5, .5) * .7, "attention draws the lineages in");
        drawn.attend(Double.NaN, .5, 1);
    }

    private static void gatherRingsTheWelcome() {
        LifeWorld w = new LifeWorld(31);
        w.setCells(new boolean[LifeWorld.CELLS]);
        w.gather(.5, .5, 1);
        check(liveNear(w, C / 2, LifeWorld.ROWS / 2, 12) > 30, "a welcome brings life round the meeting point");
        w.gather(.5, .5, 0);
    }

    private static void dayColoursArriveAtEdges() {
        LifeWorld w = new LifeWorld(41);
        double[] where = new double[8];
        w.tellDay(new double[] {200, 30}, new double[] {1, .5}, 2, where);
        check(where[0] < .1 && where[2] > .9, "day colours arrive at the left and right edges");
        int x = (int) (where[0] * C), y = (int) (where[1] * LifeWorld.ROWS);
        double h = w.hue(y * C + x);
        check(w.strength(y * C + x) > .5 && Math.abs(ThemeFollower.arc(h - 200)) < 10, "the app's colour is painted there");
        w.tellDay(null, null, 0, null);
    }

    private static void colourRulesAreContinuousAndPrime() {
        check(LifeWorld.primePeriod(0) == 2 && LifeWorld.primePeriod(60) == 3 && LifeWorld.primePeriod(300) == 13, "primes at the six hues");
        check(Math.abs(LifeWorld.primePeriod(359.999) - 2) < .01, "the tempo closes round the circle");
        double worst = 0;
        for (double h = 0; h < 360; h += .5) worst = Math.max(worst, Math.abs(LifeWorld.primePeriod(h + .5) - LifeWorld.primePeriod(h)));
        check(worst < .1, "the tempo moves smoothly with hue");
        LifeWorld w = new LifeWorld(51);
        w.setColourRules(true);
        // An uncoloured cell plays Conway.
        int blank = -1;
        for (int i = 0; i < LifeWorld.CELLS && blank < 0; i++) if (w.strength(i) == 0) blank = i;
        check(blank >= 0, "a blank cell exists");
        for (int n = 0; n <= 8; n++) {
            check(w.nextByColour(blank, false, n) == (n == 3), "blank births as Conway");
            check(w.nextByColour(blank, true, n) == (n == 2 || n == 3), "blank survival as Conway");
        }
        // A strongly red cell (prime 2) changes on every other generation.
        double[] where = new double[2];
        w.tellDay(new double[] {0}, new double[] {1}, 1, where);
        int x = (int) (where[0] * C), y = (int) (where[1] * LifeWorld.ROWS), i = y * C + x;
        check(w.strength(i) > .6, "the cell is coloured");
        int changes = 0;
        for (int g = 0; g < 20; g++) if (w.nextByColour(i, true, 0)) { } else changes++;
        check(changes >= 9 && changes <= 11, "a red cell updates every other generation: " + changes);
        w.setColourRules(false);
    }

    private static void peopleMakeEveryColour() {
        LifeWorld w = new LifeWorld(61);
        boolean[] sextant = new boolean[6];
        for (int k = 0; k < 12; k++) {
            double hue = w.freshHue(.5, .5);
            sextant[(int) (hue / 60) % 6] = true;
        }
        int covered = 0;
        for (boolean b : sextant) if (b) covered++;
        check(covered == 6, "a dozen taps reach every part of the colour circle");
        // A stroke's colour turns as it travels.
        w.setCells(new boolean[w.cells]);
        w.beginStroke(.1, .3);
        w.stroke(.9, .3);
        int row = (int) (.3 * LifeWorld.ROWS);
        double a = w.hue(row * C + (int) (.2 * C)), b = w.hue(row * C + (int) (.8 * C));
        check(Math.abs(ThemeFollower.arc(a - b)) > 20, "the far end of a stroke has turned to another colour");
    }

    private static void finerWorldsScaleTheirReach() {
        LifeWorld fine = new LifeWorld(71, C * 2, LifeWorld.ROWS * 2);
        check(fine.cells == C * 2 * LifeWorld.ROWS * 2 && fine.scale == 2, "a fine world has four times the cells");
        fine.setCells(new boolean[fine.cells]);
        fine.tap(.5, .5);
        boolean[] cells = new boolean[fine.cells];
        fine.copyCells(cells);
        int live = 0;
        for (boolean c : cells) if (c) live++;
        check(live > 40, "a tap in a fine world covers the same share of the screen: " + live);
        fine.advance(.5);
        LifeWorld retro = new LifeWorld(72, 160, 357);
        retro.advance(.5);
        check(retro.generation() > 0, "a retro-sized world runs");
    }

    private static void appsHeldAsLivingPixels() {
        LifeWorld w = new LifeWorld(81);
        w.configure(4, false);
        boolean[] mask = new boolean[w.cells];
        for (int y = 50; y < 60; y++) for (int x = 20; x < 30; x++) mask[y * C + x] = true;
        w.setFixed(mask);
        for (int k = 0; k < 8; k++) w.advance(.25);
        boolean[] cells = new boolean[w.cells];
        w.copyCells(cells);
        boolean all = true;
        for (int i = 0; i < w.cells; i++) if (mask[i] && !cells[i]) all = false;
        check(all, "an app's cells stay alive");
        check(w.isFixed(55 * C + 25) && !w.isFixed(0), "fixed cells are the app's");
        w.setFixed(null);
        check(!w.isFixed(55 * C + 25), "a changed screen frees them");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
