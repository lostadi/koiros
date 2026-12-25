package org.ostadix.koilife;

import android.graphics.Canvas;

/**
 * What the wallpaper and its preview need from a pond, whichever model draws
 * it: {@link LatticeRenderer} (dots obeying their own equations) or
 * {@link KoiRenderer} (the classic forms).
 */
interface Pond {
    int TOUCH_DOWN = 0, TOUCH_MOVE = 1, TOUCH_UP = 2, TOUCH_TAP = 3;

    void configure(int rate, double strength, int requestedPoints, boolean visibleField, boolean autoReseed);
    void setAnimationSpeeds(double motion, double form, double color);
    void configurePopulation(int count, boolean varying, boolean collisions, boolean merging);
    void setTouchRipplesEnabled(boolean enabled);
    void setPageOffset(double xOffset, double xOffsetStep, double xPixelOffset, double surfaceWidth);
    /** A normalized screen tap for water ripples. */
    void touch(double u, double v);
    /**
     * A tap's colour, given the pond's three dominant display hues: where the
     * model has a life world, the colour spreads through it from the tap.
     */
    default void spreadColour(double u, double v, double[] hues) { }
    /** Whether the model's life world is drawn across the whole screen, where it has one. */
    default void setLifeVisible(boolean visible) { }
    /** Whether moving forms leave a fading trace of their colours, where the model can. */
    default void setAfterburn(boolean on) { }
    /** Crystalline (0) to organic (1), where the model has the choice. */
    default void setCharacter(double organic) { }
    /** The Life model's style, "glow", "cells" or "dots"; other models ignore it. */
    default void setLifeStyle(String style) { }
    /** The Life model's grid: "standard", "fine" or "retro" (one cell per dot of Koiros Home's LCD); others ignore it. */
    default void setLifeResolution(String resolution) { }
    /** Whether the home screen's apps become fixed living cells in the Life model; others ignore it. */
    default void setAppsAsPixels(boolean on) { }
    /** Whether colours set the Life model's rules and tempo; other models ignore it. */
    default void setColourRules(boolean on) { }
    /** The home screen's apps as solid shapes, or null. Forms that do not collide ignore it. */
    default void setHome(HomeLayout layout, double shiftPx) { }
    /** Adds the colours now drawn to the follower: on-screen hues and how much of each shows. */
    default void showColors(ThemeFollower follower) { }
    /** A finger moving over the wallpaper: screen fractions, and screen fractions per second. */
    void stir(double u, double v, double velocityU, double velocityV);
    /** A companion touch in normalized screen coordinates; kind is one of TOUCH_*. */
    void companionTouch(double u, double v, int kind);
    void greet(double strength);
    void setMood(double value);
    double getLiveliness();
    double getAffection();
    void setAffection(double value);
    void tellDay(double[] hues, double[] weights, int count);
    void reseed(long seed);
    void setPointBudget(int requested);
    int getPointCount();
    void render(Canvas canvas, double dtSeconds);
    double getSimulationCostMs();
    double getGeometryCostMs();
    double getCanvasCostMs();
    int getLastLinkCount();
    int getLastPointCount();
    int getMergeCount();
    int getDivideCount();
    int getMergedBodyCount();
    /** Generations of the hidden Life world. */
    long getGeneration();
}
