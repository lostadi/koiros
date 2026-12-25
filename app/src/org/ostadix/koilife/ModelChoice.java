package org.ostadix.koilife;

/** The three models by name: the saved {@code model} pref, and which one a running pond is. */
final class ModelChoice {
    static final String LATTICE = "lattice", CLASSIC = "classic", LIFE = "life";

    private ModelChoice() { }

    /** The saved choice; anything unknown is the default, the Emergent lattice. */
    static String of(String pref) {
        if (CLASSIC.equals(pref)) return CLASSIC;
        if (LIFE.equals(pref)) return LIFE;
        return LATTICE;
    }

    /** The model a pond's class draws, by its simple name, so tests need no Android. */
    static String ofClassName(String simpleName) {
        if ("LifeRenderer".equals(simpleName)) return LIFE;
        if ("KoiRenderer".equals(simpleName)) return CLASSIC;
        return LATTICE;
    }
}
