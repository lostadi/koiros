package org.ostadix.koilife;

/** The keyboard corrects clear slips and leaves everything else as typed. */
public final class SpellFixTest {
    private static int checks;
    private static final int TYPO = SpellFix.LOOKS_LIKE_TYPO;
    private static final int SURE = SpellFix.LOOKS_LIKE_TYPO | SpellFix.HAS_RECOMMENDED_SUGGESTIONS;

    public static void main(String[] args) {
        findsTheFinishedWord();
        leavesAddressesCodeAndAcronymsAlone();
        correctsClearSlips();
        leavesKnownAndUnsureWordsAlone();
        keepsTheTypedCase();
        countsSwapsAsOneEdit();
        System.out.println("SpellFixTest passed: " + checks + " checks");
    }

    private static void findsTheFinishedWord() {
        word("I think teh ", "teh", " ");
        word("teh,", "teh", ",");
        word("hello\n", "hello", "\n");
        word("so dont.", "dont", ".");
        word("(recieve)", "recieve", ")");
        word("“qoute ", "qoute", " ");
        word("the dogs' ", "dogs", " ");
        word("she said 'helo' ", "helo", " ");
        word("cafe ", "cafe", " ");
        none("teh", "No separator yet, but a word was taken");
        none("hello -", "A word was taken from before a non-trigger");
        none(" a ", "A one-letter word was checked");
        none("", "Empty text gave a word");
        none(new String(new char[40]).replace('\0', 'x') + " ", "A 40-letter run was checked");
    }

    private static void leavesAddressesCodeAndAcronymsAlone() {
        none("abc123 ", "A word with digits was checked");
        none("@lostadi ", "A handle was checked");
        none("#hastag ", "A hashtag was checked");
        none("example.com ", "A web address part was checked");
        none("~/work/koiros ", "A path was checked");
        none("self-awarness ", "Half of a hyphenated word was checked");
        none("NASA ", "An acronym was checked");
        none("iPhone ", "camelCase was checked");
        none("snake_cas ", "Part of an identifier was checked");
    }

    private static void correctsClearSlips() {
        fix("teh", SURE, new String[] {"the", "ten"}, "the");
        fix("teh", TYPO, new String[] {"the"}, "the");
        fix("recieve", TYPO, new String[] {"receive"}, "receive");
        fix("dont", SURE, new String[] {"don't"}, "don't");
        fix("im", SURE, new String[] {"I'm"}, "I'm");
        fix("alot", SURE, new String[] {"a lot"}, "a lot");
        fix("definately", SURE, new String[] {"definitely"}, "definitely");
        fix("accomodation", SURE, new String[] {"accommodation"}, "accommodation");
    }

    private static void leavesKnownAndUnsureWordsAlone() {
        fix("the", SpellFix.IN_THE_DICTIONARY, new String[] {"then"}, null);
        fix("koiros", 0, new String[] {"kairos"}, null);
        fix("hte", TYPO, new String[] {"the", "hate"}, null);                // two as close, checker unsure
        fix("ot", TYPO, new String[] {"to"}, null);                       // two letters: only when the checker is sure
        fix("bst", TYPO, new String[] {"best", "bat"}, null);             // two as close: ambiguous
        fix("alot", TYPO, new String[] {"a lot"}, null);                  // a split only when sure
        fix("ostadix", SURE, new String[] {"stadium"}, null);             // too far to be a slip
        fix("Teh", SURE, new String[] {"teh"}, null);                     // only the case differs
        fix("teh", SURE, new String[0], null);
        fix("teh", SURE, null, null);
        fix("teh", SURE, new String[] {""}, null);
    }

    private static void keepsTheTypedCase() {
        fix("Teh", SURE, new String[] {"the"}, "The");
        fix("monday", SURE, new String[] {"Monday"}, "Monday");
        fix("im", SURE, new String[] {"I'm"}, "I'm");
        equal(SpellFix.matchCase("Recieve", "receive"), "Receive", "Capital not kept");
        equal(SpellFix.matchCase("recieve", "receive"), "receive", "Lower case changed");
    }

    private static void countsSwapsAsOneEdit() {
        equal(SpellFix.distance("teh", "the"), 1, "A swap is not one edit");
        equal(SpellFix.distance("recieve", "receive"), 1, "A swap is not one edit");
        equal(SpellFix.distance("kitten", "sitting"), 3, "Edit distance is wrong");
        equal(SpellFix.distance("", "abc"), 3, "Insertions are not counted");
        equal(SpellFix.distance("same", "same"), 0, "Equal words differ");
    }

    private static void word(String before, String word, String separator) {
        SpellFix.Word w = SpellFix.finishedWord(before);
        check(w != null, "No word found in \"" + before + "\"");
        equal(w.word, word, "Wrong word in \"" + before + "\"");
        equal(w.separator, separator, "Wrong separator in \"" + before + "\"");
    }

    private static void none(String before, String message) {
        check(SpellFix.finishedWord(before) == null, message + ": \"" + before + "\"");
    }

    private static void fix(String word, int attributes, String[] suggestions, String expected) {
        equal(SpellFix.correction(word, attributes, suggestions), expected,
                "Wrong correction for \"" + word + "\"");
    }

    private static void equal(Object actual, Object expected, String message) {
        check(expected == null ? actual == null : expected.equals(actual),
                message + ": got " + actual + ", expected " + expected);
    }

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
}
