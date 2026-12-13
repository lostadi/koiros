/*
 * Koiros: hands the lattice's colours to Koiros Home. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/**
 * Sends the lattice's three live colours to Koiros Home (org.ostadix.home), so its
 * text takes the wallpaper's colours. Only after that launcher has said hello to
 * this wallpaper since it last became visible (it does so only when its text
 * follows the wallpaper); with no such launcher nothing is
 * sent. An explicit broadcast to that one package, at most once every
 * {@link #MIN_INTERVAL_MS}, and only when a colour changed. Unlike Android's public
 * wallpaper colours, this re-themes nothing else on the phone.
 */
final class LauncherColours {
    static final String PACKAGE = "org.ostadix.home";
    static final String ACTION = "org.ostadix.home.COLOURS";
    static final long MIN_INTERVAL_MS = 5000;

    private final int[] last = new int[3];
    private long sentAt = -MIN_INTERVAL_MS;
    private boolean sentOnce;

    /** True when these colours are due: changed, and the interval has passed (or forced). */
    boolean due(int[] colours, long now, boolean force) {
        boolean changed = !sentOnce || colours[0] != last[0] || colours[1] != last[1] || colours[2] != last[2];
        return changed && (force || now - sentAt >= MIN_INTERVAL_MS);
    }

    void send(Context context, int[] colours, boolean force) {
        long now = SystemClock.uptimeMillis();
        if (!due(colours, now, force)) return;
        System.arraycopy(colours, 0, last, 0, 3);
        sentAt = now;
        sentOnce = true;
        Intent intent = new Intent(ACTION).setPackage(PACKAGE)
                .putExtra("primary", colours[0]).putExtra("secondary", colours[1]).putExtra("tertiary", colours[2]);
        try {
            context.sendBroadcast(intent);
        } catch (RuntimeException ignored) {
            // the launcher was uninstalled meanwhile: nothing to colour
        }
    }

    /** The lattice's colours as Koiros gives them to the theme: diverse, bright hues. */
    static int[] fromHues(double[] hues) {
        double[] spread = KeyColours.diverse(hues);
        return new int[] { ThemeFollower.neon(spread[0]), ThemeFollower.neon(spread[1]), ThemeFollower.neon(spread[2]) };
    }
}
