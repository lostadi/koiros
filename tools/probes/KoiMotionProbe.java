package org.ostadix.koilife;
/** Offline: koi speeds and closeness at a fixed count, to calibrate the count urge. */
public final class KoiMotionProbe {
    public static void main(String[] a) {
        for (int n : new int[] {1, 3, 5, 7, 9}) {
            PondDynamics pond = new PondDynamics(101L);
            pond.configure(n, false, true);
            double[] px = new double[9], py = new double[9];
            double speedSum = 0, closeSum = 0; int samples = 0;
            for (int tick = 0; tick < 120 * 30; tick++) {
                pond.advance(1.0 / 30.0, 1, 2, null);
                if (tick > 300) {
                    double s = 0; int close = 0;
                    for (int i = 0; i < n; i++) {
                        s += Math.hypot(pond.getX(i) - px[i], pond.getY(i) - py[i]) * 30;
                        for (int j = i + 1; j < n; j++) {
                            double r = 2.0 * pond.getRadius(i) * 1.15;
                            if (Math.hypot(pond.getX(j) - pond.getX(i), pond.getY(j) - pond.getY(i)) < r) close++;
                        }
                    }
                    speedSum += s / n; closeSum += n > 1 ? close / (n * (n - 1) / 2.0) : 0; samples++;
                }
                for (int i = 0; i < n; i++) { px[i] = pond.getX(i); py[i] = pond.getY(i); }
            }
            System.out.printf("n=%d meanSpeed=%.4f closePerBody=%.3f radius=%.3f%n", n, speedSum / samples, closeSum / samples, pond.getRadius(0));
        }
    }
}
