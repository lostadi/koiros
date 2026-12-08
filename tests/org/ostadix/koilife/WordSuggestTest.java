package org.ostadix.koilife;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

/** The suggestion bar: completions by frequency, corrections in the middle, the typed word kept on the left. */
public final class WordSuggestTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        WordSuggest small = WordSuggest.read(new BufferedReader(new StringReader(
                "Monday\t111\nhe\t200\nhell\t90\nhello\t120\nhelp\t150\nhelpful\t100\nthe\t222\nthen\t180\nthey\t190\n")));
        completesByFrequency(small);
        keepsOwnWords(small);
        laysOutTheBar(small);
        bundledListWorks();
        System.out.println("WordSuggestTest passed: " + checks + " checks");
    }

    private static void completesByFrequency(WordSuggest w) {
        same(w.complete("hel", 3), new String[] {"help", "hello", "helpful"}, "Completions not by frequency");
        same(w.complete("Hel", 2), new String[] {"Help", "Hello"}, "Capital not carried");
        same(w.complete("mon", 1), new String[] {"Monday"}, "Name lost its capital");
        same(w.complete("xyz", 3), new String[0], "Unknown prefix gave words");
        same(w.complete("", 3), new String[0], "Empty prefix gave words");
        check(w.known("Hello") && w.known("THE") && !w.known("teh"), "known() is wrong");
    }

    private static void keepsOwnWords(WordSuggest w) {
        check(!w.known("koiros"), "koiros known before being kept");
        w.keep("Koiros");
        check(w.known("koiros"), "Kept word not known");
        same(w.complete("koi", 2), new String[] {"Koiros"}, "Kept word not completed");
        w.keep("hellcat");
        same(w.complete("hell", 3), new String[] {"hellcat", "hello", "hell"}, "Own word not ranked high");
    }

    private static void laysOutTheBar(WordSuggest w) {
        WordSuggest.Bar b = w.bar("teh", "the", new String[] {"the", "ten"});
        same(b.slots, new String[] {"teh", "the", "ten"}, "Correction bar wrong");
        check(b.literal == 0 && b.autoCorrects, "Correction bar flags wrong");
        b = w.bar("the", null, null);
        same(b.slots, new String[] {"then", "the", "they"}, "Known-word bar wrong");   // best in the middle, next on the right
        check(b.literal == -1 && !b.autoCorrects, "Known-word bar flags wrong");
        b = w.bar("hel", null, null);
        same(b.slots, new String[] {"hel", "hellcat", "help"}, "Completion bar wrong");   // the kept hellcat ranks first
        check(b.literal == 0, "Typed word not marked");
        b = w.bar("", null, null);
        same(b.slots, new String[3], "Empty word filled the bar");
    }

    private static void bundledListWorks() throws Exception {
        WordSuggest w;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                new FileInputStream("app/assets/words_en.txt"), StandardCharsets.UTF_8))) {
            w = WordSuggest.read(in);
        }
        check(w.size() > 50000, "Bundled list too small: " + w.size());
        check(w.known("the") && w.known("receive") && w.known("Monday"), "Common words missing");
        check(!w.known("teh") && !w.known("recieve"), "Misspellings in the list");
        check(w.complete("th", 1)[0].equals("the"), "th does not complete to the");
        long t = System.nanoTime();
        for (int i = 0; i < 200; i++) w.complete("s", 3);
        double ms = (System.nanoTime() - t) / 200e6;
        check(ms < 20, "Completing one letter is slow: " + ms + " ms");
    }

    private static void same(String[] a, String[] b, String message) {
        check(java.util.Arrays.equals(a, b), message + ": got " + java.util.Arrays.toString(a)
                + ", expected " + java.util.Arrays.toString(b));
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
}
