/*
 * Koiros: spelling correction for the keyboard. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import java.util.Locale;

/**
 * Decides when the Koiros keyboard corrects a word. When a word is finished
 * (space or punctuation), the keyboard asks Android's spell checker about it
 * and this class decides whether to swap in the checker's first suggestion.
 * It errs towards leaving words alone: names, handles, code and slang it does
 * not know are better kept than "corrected". No Android types: the same code
 * runs in the tests.
 */
public final class SpellFix {
    private SpellFix() { }

    // The values of android.view.textservice.SuggestionsInfo's result flags.
    public static final int IN_THE_DICTIONARY = 0x0001;
    public static final int LOOKS_LIKE_TYPO = 0x0002;
    public static final int HAS_RECOMMENDED_SUGGESTIONS = 0x0004;

    public static final int MAX_WORD = 32;

    /** A finished word just before the cursor, and the separator typed after it. */
    public static final class Word {
        public final String word;
        public final String separator;
        Word(String word, String separator) { this.word = word; this.separator = separator; }
    }

    /** The characters that finish a word and start a check. */
    public static boolean triggers(int codePoint) {
        switch (codePoint) {
            case ' ': case '\n': case '.': case ',': case '!': case '?': case ';': case ':':
            case ')': case '"':
                return true;
            default:
                return false;
        }
    }

    /**
     * The word that the separator at the end of {@code before} has just
     * finished, or null when there is none worth checking: numbers, handles,
     * paths, web addresses, hyphenated or dotted parts, acronyms and camelCase
     * are left alone.
     */
    public static Word finishedWord(CharSequence before) {
        if (before == null || before.length() < 2) return null;
        int end = before.length();
        int sep = Character.codePointBefore(before, end);
        if (!triggers(sep)) return null;
        int wordEnd = end - Character.charCount(sep);
        int start = wordEnd;
        while (start > 0) {
            int c = Character.codePointBefore(before, start);
            if (Character.isLetter(c) || isApostrophe(c)) start -= Character.charCount(c);
            else break;
        }
        int outer = start;
        // Trim apostrophes at either end ('quoted', dogs').
        while (start < wordEnd && isApostrophe(before.charAt(start))) start++;
        int stop = wordEnd;
        while (stop > start && isApostrophe(before.charAt(stop - 1))) stop--;
        if (stop - start < 2 || stop - start > MAX_WORD) return null;
        if (outer > 0) {
            int prev = Character.codePointBefore(before, outer);
            if (!Character.isWhitespace(prev) && "([{\"“‘".indexOf(prev) < 0) return null;
        }
        String word = before.subSequence(start, stop).toString();
        for (int i = 1; i < word.length(); i++) {
            if (Character.isUpperCase(word.charAt(i))) return null;   // ACRONYM, camelCase
        }
        return new Word(word, before.subSequence(wordEnd, end).toString());
    }

    /**
     * The replacement for {@code word}, or null to leave it as typed.
     *
     * @param attributes the spell checker's result flags for the word
     * @param suggestions its suggestions, best first
     */
    public static String correction(String word, int attributes, String[] suggestions) {
        if (word == null || suggestions == null || suggestions.length == 0) return null;
        if ((attributes & IN_THE_DICTIONARY) != 0) return null;
        if ((attributes & LOOKS_LIKE_TYPO) == 0) return null;
        String top = suggestions[0];
        if (top == null || top.isEmpty()) return null;
        boolean recommended = (attributes & HAS_RECOMMENDED_SUGGESTIONS) != 0;
        String w = word.toLowerCase(Locale.ROOT), t = top.toLowerCase(Locale.ROOT);
        if (w.equals(t)) {
            // Only the case differs: take it when the checker capitalises a name (monday -> Monday).
            for (int i = 0; i < top.length() && i < word.length(); i++) {
                if (Character.isUpperCase(top.charAt(i)) && Character.isLowerCase(word.charAt(i))) return top;
            }
            return null;
        }
        if (top.indexOf(' ') >= 0 && !recommended) return null;           // "alot" -> "a lot" only when sure
        int d = distance(w, t);
        if (recommended) {
            if (d > (w.length() >= 8 ? 3 : 2)) return null;
        } else {
            // Without the checker's own confidence: one slip, a long enough word, and no rival as close.
            if (d > 1 || w.length() < 3) return null;
            for (int i = 1; i < suggestions.length; i++) {
                String s = suggestions[i];
                if (s != null && !s.isEmpty()
                        && distance(w, s.toLowerCase(Locale.ROOT)) <= d
                        && !s.toLowerCase(Locale.ROOT).equals(t)) {
                    return null;
                }
            }
        }
        return matchCase(word, top);
    }

    /** The suggestion in the typed word's case: a capital first letter stays capital. */
    public static String matchCase(String typed, String suggestion) {
        if (typed.isEmpty() || suggestion.isEmpty()) return suggestion;
        if (Character.isUpperCase(typed.charAt(0)) && Character.isLowerCase(suggestion.charAt(0))) {
            return suggestion.substring(0, 1).toUpperCase(Locale.ROOT) + suggestion.substring(1);
        }
        return suggestion;
    }

    /** Edits between two words, a swap of neighbouring letters counting as one (Damerau). */
    public static int distance(String a, String b) {
        int n = a.length(), m = b.length();
        int[][] d = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) d[i][0] = i;
        for (int j = 0; j <= m; j++) d[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    v = Math.min(v, d[i - 2][j - 2] + 1);
                }
                d[i][j] = v;
            }
        }
        return d[n][m];
    }

    static boolean isApostrophe(int c) {
        return c == '\'' || c == '’';
    }
}
