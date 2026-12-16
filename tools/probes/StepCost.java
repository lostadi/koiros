package org.ostadix.koilife;
/** Offline: milliseconds per lattice step at 12 lattices, after a warm-up. */
public final class StepCost {
    public static void main(String[] a) {
        DotLattice d = new DotLattice(821166217176535313L);
        d.seed(12, 450, 1.0, 2856.0 / 1280.0); d.setTargetCount(12 * 450);
        for (int s = 0; s < 4000; s++) d.step(.025);
        java.util.Arrays.fill(d.cost, 0); d.costSteps = 0;
        long t = System.nanoTime(); for (int s = 0; s < 2000; s++) d.step(.025);
        System.out.printf("dots %d edges %d: %.2f ms/step  hash %.2f pairs %.2f bonds+bend %.2f field %.2f integrate %.2f observe %.2f%n", d.getCount(), d.getEdgeCount(), (System.nanoTime() - t) / 1e6 / 2000,
            d.cost[0] / 1e6 / d.costSteps, d.cost[1] / 1e6 / d.costSteps, d.cost[2] / 1e6 / d.costSteps, d.cost[3] / 1e6 / d.costSteps, d.cost[4] / 1e6 / d.costSteps, d.cost[5] / 1e6 / d.costSteps);
    }
}
