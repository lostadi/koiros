/*
 * Koiros: hands the lattice's colours to the Koiros keyboard. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The wallpaper and the keyboard run in the same app, so the wallpaper hands
 * its three dominant hues straight to the keyboard: no permission, root or
 * restart. The last hues are kept in device storage (readable before the phone
 * is first unlocked, as the keyboard is), so the keyboard has the lattice's
 * colours even while the wallpaper is not drawing. The keyboard redraws when a
 * hue has moved a few degrees, not every frame.
 */
public final class KoirosKeys {
    private static final String STORE = "keyboard_colours";
    /** Redraw the keys once any hue has moved this far. */
    static final double REDRAW_DEGREES = 4;
    /** Keep the hues in storage once any has moved this far. */
    private static final double SAVE_DEGREES = 10;

    private static final double[] hues = {Double.NaN, Double.NaN, Double.NaN};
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
            return hues.clone();
        }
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
        return h == null ? fallback : KeyColours.letterAt(h, position);
    }

    /** A hint letter's colour at a position across the keyboard. */
    public static int hint(Context context, float position, int fallback) {
        double[] h = current(context);
        return h == null ? fallback : KeyColours.hintAt(h, position);
    }

    /** The keyboard's background colour. */
    public static int background(Context context, int fallback) {
        double[] h = current(context);
        return h == null ? fallback : KeyColours.background(h);
    }
}
