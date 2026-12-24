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

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
