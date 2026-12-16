package org.ostadix.koilife;
/**
 * Offline: a hash of the lattice's full state after a fixed seeded run, and the
 * time per step. An optimisation that claims identical output must leave the
 * hash unchanged. Run at low priority: nice -n 19 java ...
 */
public final class GoldenHash {
    public static void main(String[] a) {
        int steps = a.length > 0 ? Integer.parseInt(a[0]) : 1500;
        DotLattice d = new DotLattice(821166217176535313L);
        d.seed(12, 450, 1.0, 2856.0 / 1280.0); d.setTargetCount(12 * 450); d.setCharacter(.25);
        for (int s = 0; s < 300; s++) d.step(.025);
        java.util.Arrays.fill(d.cost, 0); d.costSteps = 0;
        long t = System.nanoTime();
        for (int s = 0; s < steps; s++) d.step(.025);
        double ms = (System.nanoTime() - t) / 1e6 / steps;
        long h = 1469598103934665603L;
        for (int i = 0; i < d.getCount(); i++) {
            h = h * 31 + Double.doubleToLongBits(d.x[i]); h = h * 31 + Double.doubleToLongBits(d.y[i]);
            h = h * 31 + Double.doubleToLongBits(d.hue[i]); h = h * 31 + Double.doubleToLongBits(d.phase[i]);
            h = h * 31 + Double.doubleToLongBits(d.excite[i]); h = h * 31 + d.degree[i];
        }
        h = h * 31 + d.getEdgeCount();
        System.out.printf("hash %016x dots %d edges %d: %.2f ms/step (hash %.2f pairs %.2f bonds+bend %.2f field %.2f integrate %.2f)%n",
            h, d.getCount(), d.getEdgeCount(), ms, d.cost[0] / 1e6 / d.costSteps, d.cost[1] / 1e6 / d.costSteps,
            d.cost[2] / 1e6 / d.costSteps, d.cost[3] / 1e6 / d.costSteps, d.cost[4] / 1e6 / d.costSteps);
    }
}
