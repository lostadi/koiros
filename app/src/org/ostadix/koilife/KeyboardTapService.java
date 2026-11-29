/*
 * Koiros: the keyboard comes up on a double tap only. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;

/**
 * Keeps the on-screen keyboard down until a text box is tapped twice.
 *
 * <p>While this optional service is on, it uses Android's own switch for
 * accessibility services that hides the on-screen keyboard, so a single tap on
 * a text box moves the cursor but brings up nothing, and apps that open the
 * keyboard by themselves stay quiet. Two taps on the same text box within a
 * third of a second (or a long press on it) let the keyboard up. When the
 * keyboard goes away, or another app comes to the front, it is hidden again.
 *
 * <p>It learns only that a tap landed on a text box (or Termux's terminal) and
 * where that box is. It never reads what is typed or shown. Koiros has no
 * internet permission.
 */
public final class KeyboardTapService extends AccessibilityService {
    /** How long a let-up keyboard may take to appear before the switch closes again. */
    private static final long APPEAR_MS = 1500, RETAP_MS = 250, IGNORE_MS = 400;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final DoubleTap gate = new DoubleTap();
    private final Rect bounds = new Rect();
    private boolean allowed, imeSeen;
    private CharSequence allowedPackage;
    private long ignoreTapsUntil;
    private float tapX, tapY;
    private final Runnable closeIfNotShown = () -> { if (allowed && !imeSeen) hideKeyboard(); };
    private final Runnable retap = () -> {
        // The app asked for the keyboard while it was held down and may not ask
        // again: tap the box once more, now that it is let up.
        if (!allowed || imeSeen) return;
        Path path = new Path();
        path.moveTo(tapX, tapY);
        ignoreTapsUntil = SystemClock.uptimeMillis() + IGNORE_MS;
        try {
            dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 40)).build(), null, null);
        } catch (RuntimeException e) {
            Log.w("KoiLife", "Keyboard tap could not be repeated: " + e.getClass().getSimpleName());
        }
    };

    @Override protected void onServiceConnected() {
        hideKeyboard();
        Log.i("KoiLife", "Keyboard on double tap: on");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        switch (event.getEventType()) {
            case AccessibilityEvent.TYPE_VIEW_CLICKED: tapped(event, false); break;
            case AccessibilityEvent.TYPE_VIEW_LONG_CLICKED: tapped(event, true); break;
            case AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:
                if (allowed && event.getPackageName() != null && allowedPackage != null
                    && !isKeyboardPackage(event.getPackageName())
                    && !event.getPackageName().toString().contentEquals(allowedPackage)) hideKeyboard();
                break;
            case AccessibilityEvent.TYPE_WINDOWS_CHANGED: windowsChanged(); break;
            default: break;
        }
    }

    private void tapped(AccessibilityEvent event, boolean longPress) {
        if (SystemClock.uptimeMillis() < ignoreTapsUntil) return;
        AccessibilityNodeInfo node = event.getSource();
        if (node == null) return;
        try {
            if (!isTextBox(node)) return;
            node.getBoundsInScreen(bounds);
            long key = ((long) event.getWindowId() << 48) ^ ((long) bounds.left << 32) ^ ((long) bounds.top << 16) ^ bounds.right;
            boolean twice = gate.tap(key, SystemClock.uptimeMillis());
            if (longPress || twice) {
                tapX = bounds.exactCenterX(); tapY = bounds.exactCenterY();
                letKeyboardUp(event.getPackageName());
            }
        } finally {
            node.recycle();
        }
    }

    private static boolean isTextBox(AccessibilityNodeInfo node) {
        if (node.isEditable()) return true;
        CharSequence name = node.getClassName();
        return name != null && name.toString().endsWith("TerminalView");
    }

    private boolean isKeyboardPackage(CharSequence name) {
        return name.toString().contains("inputmethod") || name.toString().contains("keyboard");
    }

    private void windowsChanged() {
        if (!allowed) return;
        boolean shown = false;
        List<AccessibilityWindowInfo> windows = getWindows();
        for (AccessibilityWindowInfo w : windows) {
            if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) shown = true;
        }
        if (shown) imeSeen = true;
        else if (imeSeen) hideKeyboard();
    }

    private void letKeyboardUp(CharSequence packageName) {
        allowed = true; imeSeen = false; allowedPackage = packageName;
        getSoftKeyboardController().setShowMode(SHOW_MODE_AUTO);
        handler.removeCallbacks(retap); handler.removeCallbacks(closeIfNotShown);
        handler.postDelayed(retap, RETAP_MS);
        handler.postDelayed(closeIfNotShown, APPEAR_MS);
    }

    private void hideKeyboard() {
        allowed = false; imeSeen = false; allowedPackage = null;
        gate.clear();
        handler.removeCallbacks(retap); handler.removeCallbacks(closeIfNotShown);
        getSoftKeyboardController().setShowMode(SHOW_MODE_HIDDEN);
    }

    @Override public void onInterrupt() { }

    @Override public boolean onUnbind(android.content.Intent intent) {
        handler.removeCallbacksAndMessages(null);
        getSoftKeyboardController().setShowMode(SHOW_MODE_AUTO);
        return super.onUnbind(intent);
    }
}
