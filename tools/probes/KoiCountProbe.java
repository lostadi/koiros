package org.ostadix.koilife;
/** Offline: how the koi pond's behaviour-driven count moves over ten minutes. */
public final class KoiCountProbe {
    public static void main(String[] a) {
        for (long seed : new long[] {1L, 101L, 821166217176535313L}) {
            PondDynamics pond = new PondDynamics(seed);
            pond.configure(9, true, true);
            int target = pond.getTargetCount(), changes = 0; int[] time = new int[10];
            StringBuilder trace = new StringBuilder();
            for (int tick = 0; tick < 600 * 30; tick++) {
                pond.advance(1.0 / 30.0, 1, 2, null);
                int c = pond.getTargetCount();
                time[c]++;
                if (c != target) { changes++; target = c; if (trace.length() < 300) trace.append(String.format("%.0fs:%d ", tick / 30.0, c)); }
            }
            StringBuilder hist = new StringBuilder();
            for (int c = 1; c <= 9; c++) hist.append(String.format("%d:%.0f%% ", c, 100.0 * time[c] / (600 * 30)));
            System.out.println("seed " + seed + " changes/600s=" + changes + "  " + hist + "\n   " + trace);
        }
    }
}
