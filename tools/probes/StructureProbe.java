package org.ostadix.koilife;
/**
 * Offline: emergent structure with the 4.6 rules on and off, at the default character.
 * javac -d OUT -sourcepath app/src tools/probes/StructureProbe.java && java -cp OUT org.ostadix.koilife.StructureProbe
 */
public final class StructureProbe {
    public static void main(String[] a) {
        for (int on = 1; on >= Integer.parseInt(System.getProperty("lowest", "0")); on--) {
            DotLattice d = new DotLattice(821166217176535313L);
            d.seed(12, 450, 1.0, 2856.0 / 1280.0);
            d.setTargetCount(12 * 450);
            d.setCharacter(.25);
            d.alignTorque = Double.parseDouble(System.getProperty("align", String.valueOf(d.alignTorque)));
            if (on == 0) { d.alignTorque = 0; d.dockAffinity = 0; d.dockHold = 1; d.tipGrowth = 0; d.waveCoupling = 0; }
            double dt = Double.parseDouble(System.getProperty("dt", ".025")); int steps = (int) (Double.parseDouble(System.getProperty("seconds", "600")) / dt), samples = 0;
            double contact = 0; double order = 0, coh = 0, docked = 0, bridges = 0, excited = 0, chains = 0; long ns = 0;
            for (int s = 0; s < steps; s++) {
                long t = System.nanoTime(); d.step(dt); ns += System.nanoTime() - t;
                if (s * dt > 200 && s % 80 == 0) {
                    samples++;
                    contact += d.contactCount > 0 ? d.contactAlign / d.contactCount : 0;
                    double[] sx = new double[7], sy = new double[7]; int[] sn = new int[7]; double c = 0; int cn = 0, ex = 0, ch = 0;
                    for (int i = 0; i < d.getCount(); i++) {
                        if (d.degree[i] >= 2) { int v = d.baseValence[i]; sx[v] += d.orientX[i]; sy[v] += d.orientY[i]; sn[v]++; c += d.coherence[i]; cn++; }
                        if (d.excite[i] > 0) ex++;
                        if (d.baseValence[i] == 2 && d.degree[i] == 2) ch++;
                    }
                    double o = 0; int on2 = 0;
                    for (int v = 3; v < 7; v++) if (sn[v] > 50) { o += Math.hypot(sx[v], sy[v]) / sn[v]; on2++; }
                    order += on2 > 0 ? o / on2 : 0; coh += cn > 0 ? c / cn : 0;
                    int dk = 0, br = 0;
                    for (int e = 0; e < d.edgeCount; e++) if (d.edgeDock[e] && !d.edgeDying[e]) { dk++; if (d.baseValence[d.edgeA[e]] == 2 || d.baseValence[d.edgeB[e]] == 2) br++; }
                    docked += dk; bridges += br; excited += ex / (double) Math.max(1, d.getCount()); chains += ch;
                }
            }
            System.out.printf("structure %s: dots %d bodies %d | contact alignment %.3f orientation order %.3f coherence %.3f | dock bonds %.0f (chain bridges %.0f) chain links %.0f | excited %.1f%% | %.2f ms/step%n",
                on == 1 ? "ON " : "OFF", d.getCount(), d.getBodyCount(), contact / samples, order / samples, coh / samples, docked / samples, bridges / samples,
                chains / samples, 100 * excited / samples, ns / 1e6 / steps);
        }
    }
}
