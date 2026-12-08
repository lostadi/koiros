/*
 * Koiros: word suggestions for the keyboard's suggestion bar. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The words shown in the keyboard's suggestion bar. Completions come from an
 * English word list with frequencies (sorted by lower-cased word, so a prefix
 * is a binary search away) plus the words the owner keeps; corrections come
 * from Android's spell checker through {@link SpellFix}. No Android types: the
 * same code runs in the tests.
 */
public final class WordSuggest {
    /** Frequency given to the owner's own words (the list runs 0 to 255; "the" is 222). */
    static final int OWN_WORD = 160;

    private final String[] words;
    private final String[] keys;
    private final byte[] freq;
    private final Map<String, String> own = new HashMap<>();   // lower case -> as kept

    private WordSuggest(String[] words, byte[] freq) {
        this.words = words;
        this.freq = freq;
        keys = new String[words.length];
        for (int i = 0; i < words.length; i++) keys[i] = words[i].toLowerCase(Locale.ROOT);
    }

    /** Reads "word TAB frequency" lines, in any order. */
    public static WordSuggest read(BufferedReader in) throws IOException {
        List<String> w = new ArrayList<>();
        List<Integer> f = new ArrayList<>();
        for (String line; (line = in.readLine()) != null; ) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            w.add(line.substring(0, tab));
            try { f.add(Integer.parseInt(line.substring(tab + 1).trim())); }
            catch (NumberFormatException e) { f.add(0); }
        }
        // Sorted by lower-cased word, whatever order the lines came in.
        Integer[] order = new Integer[w.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        final List<String> words = w;
        Arrays.sort(order, (a, b) -> {
            int c = words.get(a).toLowerCase(Locale.ROOT).compareTo(words.get(b).toLowerCase(Locale.ROOT));
            return c != 0 ? c : words.get(a).compareTo(words.get(b));
        });
        String[] ws = new String[order.length];
        byte[] fb = new byte[order.length];
        for (int i = 0; i < order.length; i++) {
            ws[i] = w.get(order[i]);
            fb[i] = (byte) Math.max(0, Math.min(255, f.get(order[i])));
        }
        return new WordSuggest(ws, fb);
    }

    public int size() { return words.length; }

    /** Adds one of the owner's words (kept from a correction, or picked from the bar). */
    public void keep(String word) {
        if (word != null && word.length() > 1) own.put(word.toLowerCase(Locale.ROOT), word);
    }

    /** Whether the word is in the list or one of the owner's, in any case. */
    public boolean known(String word) {
        String k = word.toLowerCase(Locale.ROOT);
        return own.containsKey(k) || find(k) >= 0;
    }

    private int find(String key) {
        int i = lowerBound(key);
        return i < keys.length && keys[i].equals(key) ? i : -1;
    }

    private int lowerBound(String key) {
        int lo = 0, hi = keys.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (keys[mid].compareTo(key) < 0) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    /** Up to {@code n} words starting with the prefix, most frequent first, in the prefix's case. */
    public String[] complete(String prefix, int n) {
        if (prefix == null || prefix.isEmpty() || n <= 0) return new String[0];
        String key = prefix.toLowerCase(Locale.ROOT);
        String[] best = new String[n];
        int[] score = new int[n];
        Arrays.fill(score, -1);
        for (Map.Entry<String, String> e : own.entrySet()) {
            if (e.getKey().startsWith(key)) offer(best, score, e.getValue(), OWN_WORD);
        }
        for (int i = lowerBound(key); i < keys.length && keys[i].startsWith(key); i++) {
            offer(best, score, words[i], freq[i] & 0xFF);
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n && best[i] != null; i++) out.add(SpellFix.matchCase(prefix, best[i]));
        return out.toArray(new String[0]);
    }

    private static void offer(String[] best, int[] score, String word, int s) {
        String k = word.toLowerCase(Locale.ROOT);
        for (int i = 0; i < best.length; i++) {
            if (best[i] != null && best[i].toLowerCase(Locale.ROOT).equals(k)) {
                if (s <= score[i]) return;
                remove(best, score, i);
                break;
            }
        }
        for (int i = 0; i < best.length; i++) {
            if (s > score[i]) {
                for (int j = best.length - 1; j > i; j--) { best[j] = best[j - 1]; score[j] = score[j - 1]; }
                best[i] = word;
                score[i] = s;
                return;
            }
        }
    }

    private static void remove(String[] best, int[] score, int i) {
        for (int j = i; j < best.length - 1; j++) { best[j] = best[j + 1]; score[j] = score[j + 1]; }
        best[best.length - 1] = null;
        score[best.length - 1] = -1;
    }

    /**
     * The bar's three slots, left, middle and right (null for an empty slot),
     * and which slot is the typed word kept as typed.
     *
     * @param typed       the word being typed, up to the cursor
     * @param correction  what a space will change it to, or null
     * @param checker     the spell checker's suggestions, or null before it answers
     */
    public Bar bar(String typed, String correction, String[] checker) {
        String[] slot = new String[3];
        int literal = -1;
        if (typed == null || typed.isEmpty()) return new Bar(slot, literal, false);
        List<String> pool = new ArrayList<>();
        boolean typedKnown = known(typed);
        if (correction != null) {
            slot[1] = correction;
            slot[0] = typed;
            literal = 0;
        } else if (typedKnown) {
            slot[1] = typed;
        } else {
            slot[0] = typed;
            literal = 0;
        }
        if (checker != null && !typedKnown) pool.addAll(Arrays.asList(checker));
        pool.addAll(Arrays.asList(complete(typed, 4)));
        if (checker != null && typedKnown) pool.addAll(Arrays.asList(checker));
        int[] order = {1, 2, 0};
        for (String s : pool) {
            if (s == null || s.isEmpty() || contains(slot, s)) continue;
            for (int i : order) {
                if (slot[i] == null) { slot[i] = s; break; }
            }
            if (slot[0] != null && slot[1] != null && slot[2] != null) break;
        }
        return new Bar(slot, literal, correction != null);
    }

    /** A bar with these slots, for when the word list is not loaded. */
    public static Bar barOf(String[] slots, int literal, boolean autoCorrects) {
        return new Bar(slots, literal, autoCorrects);
    }

    private static boolean contains(String[] slot, String s) {
        for (String x : slot) if (x != null && x.equals(s)) return true;
        return false;
    }

    /** What the suggestion bar shows. */
    public static final class Bar {
        public final String[] slots;
        /** The slot holding the typed word as typed, or -1. */
        public final int literal;
        /** Whether the middle slot is what a space will put in (drawn bold). */
        public final boolean autoCorrects;
        Bar(String[] slots, int literal, boolean autoCorrects) {
            this.slots = slots;
            this.literal = literal;
            this.autoCorrects = autoCorrects;
        }
    }
}
