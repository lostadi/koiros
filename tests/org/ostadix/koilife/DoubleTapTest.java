package org.ostadix.koilife;

/** Only two quick taps on the same text box let the keyboard up. */
public final class DoubleTapTest {
    private static int checks;

    public static void main(String[] args) {
        DoubleTap t = new DoubleTap();
        check(!t.tap(1, 0), "A single tap let the keyboard up");
        check(t.tap(1, 200), "A double tap did not let the keyboard up");
        check(!t.tap(1, 300), "A third quick tap counted again");
        check(t.tap(1, 450), "Taps four and five did not make a new double tap");
        t = new DoubleTap();
        check(!t.tap(1, 0) && !t.tap(1, DoubleTap.WINDOW_MS + 1), "Two slow taps let the keyboard up");
        check(t.tap(1, DoubleTap.WINDOW_MS + 100), "A double tap after a slow one did not count");
        t = new DoubleTap();
        check(!t.tap(1, 0) && !t.tap(2, 100), "Taps on two different boxes let the keyboard up");
        t.clear();
        check(!t.tap(2, 150), "A tap after clearing completed a double tap");
        check(!new DoubleTap().tap(0, 0), "The very first tap counted");
        System.out.println("DoubleTapTest passed: " + checks + " checks");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
