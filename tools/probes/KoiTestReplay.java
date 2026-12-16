package org.ostadix.koilife;
public final class KoiTestReplay {
    public static void main(String[] a) {
        PondDynamics pond = new PondDynamics(9L);
        pond.configure(9, false, true);
        pond.advance(0.5, 1, 2, null);
        for (int i = 0; i < 3; i++) pond.advance(0.5, 1, 2, null);
        pond.configure(1, false, true);
        pond.advance(0.5, 1, 2, null);
        for (int i = 0; i < 3; i++) pond.advance(0.5, 1, 2, null);
        pond.configure(9, true, true);
        System.out.println("start target=" + pond.getTargetCount() + " max=" + pond.getMaxCount());
        int t0 = pond.getTargetCount(), ch = 0;
        for (int tick = 0; tick < 300 * 30; tick++) {
            pond.advance(1.0 / 30.0, 1, 2, null);
            if (pond.getTargetCount() != t0) { ch++; t0 = pond.getTargetCount(); }
            if (tick % 1500 == 0) System.out.printf("t=%.0f target=%d visible=%d d01=%.3f r=%.3f%n", tick / 30.0, pond.getTargetCount(), pond.getVisibleCount(),
                Math.hypot(pond.getX(1) - pond.getX(0), pond.getY(1) - pond.getY(0)), pond.getRadius(0));
        }
        System.out.println("changes in 300s: " + ch);
    }
}
