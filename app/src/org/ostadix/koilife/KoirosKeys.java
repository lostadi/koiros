/*
 * Koiros: hands the lattice's colours to the Koiros keyboard. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The wallpaper and the keyboard run in the same app, so the wallpaper hands
 * its three dominant hues straight to the keyboard: no permission, root or
 * restart. The last hues are kept in device storage (readable before the phone
 * is first unlocked, as the keyboard is), so the keyboard has the lattice's
 * colours even while the wallpaper is not drawing.
 *
 * While the keyboard is on screen its letters flow: the three colours loop
 * across the keys once every {@link #LOOP_MS}, about 30 times a second (15 in
 * Battery Saver), and new colours from the wallpaper glide in over a couple of
 * seconds. With Android's animations turned off the letters hold still and
 * redraw only when a colour has moved a few degrees.
 */
public final class KoirosKeys {
    private static final String STORE = "keyboard_colours";
    /** Redraw the keys once any hue has moved this far. */
    static final double REDRAW_DEGREES = 4;
    /** Keep the hues in storage once any has moved this far. */
    private static final double SAVE_DEGREES = 10;

    /** Once round the loop of colours. */
    static final long LOOP_MS = 12_000;
    /** New colours glide in with this time constant. */
    private static final double GLIDE_MS = 1_500;

    private static final double[] hues = {Double.NaN, Double.NaN, Double.NaN};
    private static final double[] shown = {Double.NaN, Double.NaN, Double.NaN};
    private static long shownAt;
    private static long checkedAt = -1;
    private static boolean flows = true;
    private static long frameMs = 33;
    private static final double[] drawn = {Double.NaN, Double.NaN, Double.NaN};
    private static final double[] saved = {Double.NaN, Double.NaN, Double.NaN};
    private static final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final Handler main = new Handler(Looper.getMainLooper());

    private KoirosKeys() { }

    private static SharedPreferences store(Context context) {
        return context.getApplicationContext().createDeviceProtectedStorageContext()
            .getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    /** The hues to draw with, read from storage the first time; null before the wallpaper has shown any. */
    private static double[] current(Context context) {
        synchronized (hues) {
            if (Double.isNaN(hues[0])) {
                try {
                    SharedPreferences prefs = store(context);
                    if (!prefs.contains("h0")) return null;
                    for (int k = 0; k < 3; k++) hues[k] = saved[k] = prefs.getFloat("h" + k, 0);
                } catch (RuntimeException e) {
                    return null;
                }
            }
            long now = SystemClock.uptimeMillis();
            if (Double.isNaN(shown[0])) System.arraycopy(hues, 0, shown, 0, 3);
            else if (now > shownAt) KeyColours.ease(shown, hues, 1 - Math.exp(-(now - shownAt) / GLIDE_MS));
            shownAt = now;
            return KeyColours.diverse(shown);
        }
    }

    /** The keyboard's three colours now (diverse, gliding); null before the wallpaper has shown any. */
    static double[] huesNow(Context context) { return current(context); }

    /** Where the flow is now, for the GPU path. */
    static double phaseNow() { return phase(); }

    /** Where the flow is now, 0 to 1, once round every {@link #LOOP_MS}. */
    private static double phase() {
        return flows ? (SystemClock.uptimeMillis() % LOOP_MS) / (double) LOOP_MS : 0;
    }

    /** Re-reads Battery Saver and the animation setting at most every five seconds. */
    private static void check(Context context) {
        long now = SystemClock.uptimeMillis();
        if (checkedAt >= 0 && now - checkedAt < 5_000) return;
        checkedAt = now;
        try {
            flows = Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
            PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            frameMs = power != null && power.isPowerSaveMode() ? 66 : 33;
        } catch (RuntimeException ignored) { }
    }

    /** Whether the letters should flow now (Android's animations are on and colours are known). */
    public static boolean flows(Context context) {
        check(context);
        return flows && current(context) != null;
    }

    /** Milliseconds between flowing frames: about 30 a second, 15 in Battery Saver. */
    public static long frameMillis(Context context) {
        check(context);
        return frameMs;
    }

    /**
     * Milliseconds to the next frame for a keyboard whose life world is given:
     * the full rate while a press's wave is spreading, and half of it while the
     * colours only drift (a twelve-second loop moves about a degree a frame
     * either way, so the eye cannot tell; the keyboard draws half as often).
     */
    public static long frameMillis(Context context, Object life) {
        long ms = frameMillis(context);
        return busy(life) ? ms : 2 * ms;
    }

    /** From the wallpaper: the gliding dominant hues, every few seconds while it draws. */
    static void publish(Context context, double[] now) {
        if (Double.isNaN(now[0])) return;
        boolean redraw, save;
        synchronized (hues) {
            System.arraycopy(now, 0, hues, 0, 3);
            redraw = KeyColours.moved(drawn, now, REDRAW_DEGREES);
            if (redraw) System.arraycopy(now, 0, drawn, 0, 3);
            save = KeyColours.moved(saved, now, SAVE_DEGREES);
            if (save) System.arraycopy(now, 0, saved, 0, 3);
        }
        if (save) {
            try {
                store(context).edit().putFloat("h0", (float) now[0]).putFloat("h1", (float) now[1])
                    .putFloat("h2", (float) now[2]).apply();
            } catch (RuntimeException ignored) { }
        }
        if (redraw && !listeners.isEmpty()) {
            main.post(() -> { for (Runnable r : listeners) r.run(); });
        }
    }

    /** For a keyboard view: called on the main thread when the colours have moved. */
    public static void listen(Runnable redraw) { listeners.addIfAbsent(redraw); }

    public static void unlisten(Runnable redraw) { listeners.remove(redraw); }

    /** A letter's colour at a position across the keyboard (0 left, 1 right); fallback before any colours. */
    public static int letter(Context context, float position, int fallback) {
        double[] h = current(context);
        return h == null ? fallback : KeyColours.flowingLetterAt(h, position, phase());
    }

    /** The flowing hue at a position across the keyboard now; NaN before any colours. */
    public static double hueAt(Context context, float position) {
        double[] h = current(context);
        return h == null ? Double.NaN : KeyColours.loopHueAt(h, phase() + position * KeyColours.SPAN);
    }

    /** The colour a press at this position brings to the keyboard's life world; NaN before any colours. */
    public static double pressHue(Context context, float position) {
        double[] h = current(context);
        return h == null ? Double.NaN : KeyColours.pressHue(h, hueAt(context, position));
    }

    /**
     * A letter's colour with presses spreading over the keys: the flowing
     * colour, stained by the wave that last lit this key ({@code life} may be
     * null). Hints are a little softer.
     */
    public static int living(Context context, float position, int fallback, Object life, int cell, boolean hint) {
        double flowing = hueAt(context, position);
        if (Double.isNaN(flowing)) return fallback;
        int rgb;
        if (life instanceof KeyLife && cell >= 0 && cell < ((KeyLife) life).size()) {
            KeyLife world = (KeyLife) life;
            rgb = KeyColours.livingLetter(flowing, world.hue(cell), world.stain(cell), world.lit(cell));
        } else {
            rgb = KeyColours.letter(flowing);
        }
        return hint ? rgb & 0x00FFFFFF | 0xC0000000 : rgb;
    }

    /** A life world for these keys (rectangles in the view's pixels). */
    public static Object life(float[] left, float[] top, float[] right, float[] bottom, float keyWidth, float keyHeight) {
        return new KeyLife(left, top, right, bottom, keyWidth * .4f, keyHeight * .4f);
    }

    public static void press(Object life, int cell, double hue) {
        if (life instanceof KeyLife && !Double.isNaN(hue)) ((KeyLife) life).press(cell, hue);
    }

    public static void advance(Object life, long ms) {
        if (life instanceof KeyLife) ((KeyLife) life).advance(ms);
    }

    public static boolean busy(Object life) {
        return life instanceof KeyLife && ((KeyLife) life).busy();
    }

    /** A hint letter's colour at a position across the keyboard. */
    public static int hint(Context context, float position, int fallback) {
        double[] h = current(context);
        return h == null ? fallback : KeyColours.flowingLetterAt(h, position, phase()) & 0x00FFFFFF | 0xC0000000;
    }

    /** The keyboard's background colour. */
    public static int background(Context context, int fallback) {
        double[] h = current(context);
        return h == null ? fallback : KeyColours.background(h);
    }
}
