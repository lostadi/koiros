package org.ostadix.koilife;
/**
 * Offline: the lattice's behaviour-driven rules and character over long runs.
 * javac -d OUT -sourcepath app/src tools/probes/LatticeRulesProbe.java && java -cp OUT org.ostadix.koilife.LatticeRulesProbe
 */
public final class LatticeRulesProbe {
    public static void main(String[] a) {
        for (double character : new double[] {1, .25, 0}) {
            DotLattice d = new DotLattice(821166217176535313L);
            d.seed(7, 450, 1.0, 2856.0 / 1280.0);
            d.setTargetCount(7 * 450);
            d.setCharacter(character);
            double dt = character == 0 ? .1 : .025;
            int[] edges = new int[4], recipes = new int[12]; int lastArrivals = 0, groups = 0;
            double spreadMin = 1e9, spreadMax = 0, bondMin = 1e9, bondMax = 0; boolean bad = false;
            int steps = (int) (900 / dt);
            for (int s = 0; s < steps; s++) {
                d.step(dt);
                if (d.arrivals != lastArrivals) { lastArrivals = d.arrivals; edges[d.lastArrivalEdge]++; groups++; }
                if (s * dt > 300 && s % (int) (2 / dt) == 0) {
                    double sx = 0; int n = d.getCount();
                    for (int i = 0; i < n; i++) { sx += d.px[i] * d.px[i]; if (!Double.isFinite(d.px[i])) bad = true; }
                    double spread = Math.sqrt(sx / Math.max(1, n));
                    spreadMin = Math.min(spreadMin, spread); spreadMax = Math.max(spreadMax, spread);
                    double bl = 0; int e = 0;
                    for (int k = 0; k < d.edgeCount; k++) { if (d.edgeDying[k]) continue; int p = d.edgeA[k], q = d.edgeB[k];
                        bl += Math.hypot(d.x[p] - d.x[q], d.y[p] - d.y[q]); e++; }
                    bl /= Math.max(1, e); bondMin = Math.min(bondMin, bl); bondMax = Math.max(bondMax, bl);
                }
            }
            System.out.printf("character %.2f (dt %.3f): dots %d bodies %d merges %d divides %d groups %d edges T/R/B/L %d/%d/%d/%d%n",
                character, dt, d.getCount(), d.getBodyCount(), d.getMergeCount(), d.getDivideCount(), groups, edges[0], edges[1], edges[2], edges[3]);
            System.out.printf("   spread %.4f..%.4f (%.1f%%)  mean bond %.5f..%.5f (%.1f%%)  finite=%b%n",
                spreadMin, spreadMax, 100 * (spreadMax - spreadMin) / spreadMax, bondMin, bondMax, 100 * (bondMax - bondMin) / bondMax, !bad);
        }
    }
}
