package org.ostadix.koilife;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.SecureRandom;

final class Settings {
    static final String STORE = "pond";
    static final int MIN_SPEED_PERCENT = 2, MAX_SPEED_PERCENT = 200;
    final SharedPreferences prefs;
    Settings(Context context) {
        prefs = context.getSharedPreferences(STORE, Context.MODE_PRIVATE);
        if (!prefs.contains("seed")) prefs.edit().putLong("seed", new SecureRandom().nextLong()).apply();
    }
    long seed() { return prefs.getLong("seed", 1L); }
    int rate() { return prefs.getInt("rate", 4) == 1 ? 1 : 4; }
    double strength() { return Math.max(0, Math.min(100, prefs.getInt("strength", 85))) / 100.0; }
    double motionSpeed() { return speed("motion_speed", 18); }
    double formSpeed() { return speed("form_speed", 18); }
    double colorSpeed() { return speed("color_speed", 25); }
    private double speed(String key, int defaultPercent) {
        return Math.max(MIN_SPEED_PERCENT, Math.min(MAX_SPEED_PERCENT,
            prefs.getInt(key, defaultPercent))) / 100.0;
    }
    /** Up to twelve lattices (4.1.1; nine before); the classic forms take at most nine. */
    int count() { return Math.max(1, Math.min(lattice() ? 12 : 9, prefs.getInt("count", 3))); }
    boolean varyCount() { return prefs.getBoolean("vary_count", true); }
    boolean collisions() { return prefs.getBoolean("collisions", true); }
    /** New in 2.0, so existing installs receive it on. */
    boolean merging() { return prefs.getBoolean("merging", true); }
    /** New in 2.0: forms respond to touch and to their person's return. */
    boolean companion() { return prefs.getBoolean("companion", true); }
    /** New in 2.0: colours of apps used, read on this phone with usage access. */
    boolean knowMyDay() { return prefs.getBoolean("know_my_day", true); }
    boolean field() { return prefs.getBoolean("field", false); }
    /** New in 3.0: dots that obey their own equations; "classic" keeps the original forms. */
    /** New in 4.8: "life" draws only the Game of Life, no lattice. */
    String model() { return ModelChoice.of(prefs.getString("model", ModelChoice.LATTICE)); }
    boolean lattice() { return ModelChoice.LATTICE.equals(model()); }
    boolean classic() { return ModelChoice.CLASSIC.equals(model()); }
    boolean life() { return ModelChoice.LIFE.equals(model()); }
    /** New in 4.8: the Life model's style: soft glow (default), crisp cells, or round dots. */
    String lifeStyle() {
        String s = prefs.getString("life_style", "glow");
        return "cells".equals(s) || "dots".equals(s) ? s : "glow";
    }
    /** New in 4.10: the Life grid, "standard" (default), "fine", or "retro" (Koiros Home's LCD dots). */
    String lifeResolution() {
        String s = prefs.getString("life_resolution", "standard");
        return "fine".equals(s) || "retro".equals(s) ? s : "standard";
    }
    /** New in 4.10: in Life, the home screen's apps become fixed living cells. Off by default. */
    boolean appsAsPixels() { return prefs.getBoolean("apps_as_pixels", false); }
    /** New in 4.9: in Life, each cell's colour sets its rule and tempo. Off by default. */
    boolean colourRules() { return prefs.getBoolean("colour_rules", false); }
    Pond createPond(long seed) {
        if (life()) return new LifeRenderer(seed);
        return classic() ? new KoiRenderer(seed) : new LatticeRenderer(seed);
    }
    /** True when the pond's model differs from the saved choice. */
    boolean modelChanged(Pond pond) { return !ModelChoice.ofClassName(pond.getClass().getSimpleName()).equals(model()); }
    /** New in 3.2: dots collide with the apps on the home screen (needs the layout reader enabled). */
    boolean homeCollisions() { return prefs.getBoolean("home_collisions", true); }
    /** New in 3.3: the phone's theme follows the pond's colours (when Koiros may set it). */
    boolean themeFollow() { return prefs.getBoolean("theme_follow", true); }
    boolean touchRipples() { return prefs.getBoolean("touch_ripples", true); }
    /** New in 3.9: a tap spreads colour through the lattice's life (separate from the water ripples). */
    boolean tapColour() { return prefs.getBoolean("tap_colour", true); }
    /** Performance mode: the wallpaper always draws at the display's full rate, never slowing when idle or in Battery Saver. */
    boolean performance() { return prefs.getBoolean("performance", false); }
    /** New in 4.0: the lattice's Life world glows across the whole screen, behind the dots. Off unless chosen: the lattices alone. */
    boolean lifeGlow() { return prefs.getBoolean("life_glow", false); }
    /** New in 4.1: the lattices leave a fading trace of their colours as they move. Off unless chosen. */
    boolean afterburn() { return prefs.getBoolean("afterburn", false); }
    /** New in 4.6: crystalline (0) to organic (1); default mostly crystalline, as Lee chose. */
    double character() { return Math.max(0, Math.min(100, prefs.getInt("character", 25))) / 100.0; }
    boolean autoReseed() { return prefs.getBoolean("auto_reseed", true); }
    void newSeed() { prefs.edit().putLong("seed", new SecureRandom().nextLong()).apply(); }
    void configure(Pond renderer) {
        renderer.configure(rate(), strength(), 14000, field(), autoReseed());
        renderer.setAnimationSpeeds(motionSpeed(), formSpeed(), colorSpeed());
        renderer.configurePopulation(count(), varyCount(), collisions(), merging());
        renderer.setTouchRipplesEnabled(touchRipples());
        renderer.setLifeVisible(lifeGlow());
        renderer.setAfterburn(afterburn());
        renderer.setCharacter(character());
        renderer.setLifeStyle(lifeStyle());
        renderer.setColourRules(colourRules());
        renderer.setLifeResolution(lifeResolution());
        renderer.setAppsAsPixels(appsAsPixels());
    }
}
