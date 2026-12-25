package org.ostadix.koilife;

/** Run with java org.ostadix.koilife.ModelChoiceTest; no Android or test library needed. */
public final class ModelChoiceTest {
    private static int checks;

    public static void main(String[] args) {
        prefsResolve();
        rendererClassesResolve();
        System.out.println("ModelChoiceTest passed: " + checks + " checks");
    }

    private static void prefsResolve() {
        check(ModelChoice.LATTICE.equals(ModelChoice.of(null)), "no pref is the lattice");
        check(ModelChoice.LATTICE.equals(ModelChoice.of("")), "an empty pref is the lattice");
        check(ModelChoice.LATTICE.equals(ModelChoice.of("bogus")), "an unknown pref is the lattice");
        check(ModelChoice.LATTICE.equals(ModelChoice.of("lattice")), "lattice round-trips");
        check(ModelChoice.CLASSIC.equals(ModelChoice.of("classic")), "classic round-trips");
        check(ModelChoice.LIFE.equals(ModelChoice.of("life")), "life round-trips");
    }

    private static void rendererClassesResolve() {
        check(ModelChoice.LIFE.equals(ModelChoice.ofClassName("LifeRenderer")), "LifeRenderer is life");
        check(ModelChoice.CLASSIC.equals(ModelChoice.ofClassName("KoiRenderer")), "KoiRenderer is classic");
        check(ModelChoice.LATTICE.equals(ModelChoice.ofClassName("LatticeRenderer")), "LatticeRenderer is lattice");
        check(ModelChoice.LATTICE.equals(ModelChoice.ofClassName(null)), "no class is the lattice");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
