/*
 * Koiros: two taps on the same text box, close together. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

/**
 * Tells a double tap from single taps: true for the second of two taps on the
 * same place within {@link #WINDOW_MS}. A third quick tap starts over, so
 * tapping on and on does not count again and again. No Android types: the same
 * code runs in the tests.
 */
final class DoubleTap {
    static final long WINDOW_MS = 350;
    private long lastKey, lastAt = Long.MIN_VALUE / 2;
    private boolean armed;

    /** One tap on the place named by key at nowMs; true when it completes a double tap. */
    boolean tap(long key, long nowMs) {
        boolean second = armed && key == lastKey && nowMs - lastAt >= 0 && nowMs - lastAt <= WINDOW_MS;
        armed = !second;
        lastKey = key; lastAt = nowMs;
        return second;
    }

    void clear() { armed = false; }
}
