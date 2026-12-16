package org.ostadix.koilife;
/** Offline diagnostics: local bond-angle regularity by valence, and whether an excitation spreads. */
public final class OrderProbe {
    public static void main(String[] a) {
        DotLattice d = new DotLattice(821166217176535313L);
        d.seed(12, 450, 1.0, 2856.0 / 1280.0);
        d.setTargetCount(12 * 450);
        d.setCharacter(a.length > 0 ? Double.parseDouble(a[0]) : .25);
        if (a.length > 1) d.bendStiffness *= Double.parseDouble(a[1]);
        if (a.length > 3) { d.hiddenExtent *= Double.parseDouble(a[3]); d.hiddenFloor *= Double.parseDouble(a[3]); }
        long t0 = System.nanoTime();
        for (int s = 0; s < 8000; s++) d.step(.025);
        System.out.printf("%.2f ms/step bodies %d%n", (System.nanoTime() - t0) / 1e6 / 8000, d.getBodyCount());
        double[] mag = new double[7]; int[] n = new int[7], full = new int[7];
        for (int i = 0; i < d.getCount(); i++) {
            int v = d.baseValence[i];
            if (d.degree[i] >= 2) { mag[v] += Math.hypot(d.orientX[i], d.orientY[i]); n[v]++; }
            if (d.degree[i] == v) full[v]++;
        }
        for (int v = 2; v < 7; v++) System.out.printf("valence %d: dots %d, saturated %d, local order |psi| %.3f%n", v, n[v], full[v], n[v] > 0 ? mag[v] / n[v] : 0);
        if (a.length > 2) return;
        // Excite the dots of the largest crowd near the middle and watch.
        int kicked = 0;
        for (int i = 0; i < d.getCount() && kicked < 40; i++) if (Math.hypot(d.px[i], d.py[i]) < .15 && d.degree[i] >= 3) { d.excite[i] = 2; kicked++; }
        for (int t = 0; t <= 200; t++) {
            if (t % 20 == 0) { int ex = 0; for (int i = 0; i < d.getCount(); i++) if (d.excite[i] > 0) ex++; System.out.printf("t=%.1fs excited=%d%n", t * .025, ex); }
            d.step(.025);
        }
    }
}
