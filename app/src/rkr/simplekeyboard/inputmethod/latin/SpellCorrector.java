/*
 * Koiros: spelling correction for the keyboard. GPL-3.0-or-later; see LICENSE.
 */
package rkr.simplekeyboard.inputmethod.latin;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.view.textservice.SentenceSuggestionsInfo;
import android.view.textservice.SpellCheckerSession;
import android.view.textservice.SuggestionsInfo;
import android.view.textservice.TextInfo;
import android.view.textservice.TextServicesManager;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.ostadix.koilife.SpellFix;
import org.ostadix.koilife.WordSuggest;

import rkr.simplekeyboard.inputmethod.compat.PreferenceManagerCompat;
import rkr.simplekeyboard.inputmethod.latin.settings.SettingsValues;

/**
 * Corrects a word as it is finished. When a space or punctuation ends a word,
 * the word goes to Android's spell checker (the one chosen under Settings,
 * System, Languages, Spell checker); {@link SpellFix} decides whether its first
 * suggestion replaces the word. One backspace straight after a correction puts
 * the typed word back, and that word is then never corrected again.
 */
public final class SpellCorrector implements SpellCheckerSession.SpellCheckerSessionListener {
    private static final String TAG = "KoirosSpell";
    private static final String PREF_KEEP = "spell_keep_words";
    private static final int SUGGESTIONS = 4;

    private final LatinIME mIme;
    private SpellCheckerSession mSession;
    private Locale mSessionLocale;
    private boolean mActive;
    private Set<String> mKeep;

    private int mSequence;
    private int mPendingSequence = -1;
    private SpellFix.Word mPending;

    private String mUndoCorrected;   // the correction and its separator, as now in the text
    private String mUndoTyped;       // what was typed, with the same separator

    private WordSuggest mWords;      // the bundled word list, once loaded (English only)
    private String mLookUp;          // the word the suggestion bar asked about
    private int mLookUpSequence = -1;

    SpellCorrector(final LatinIME ime) {
        mIme = ime;
    }

    /** The word list has loaded: the owner's kept words join it. */
    void setWords(final WordSuggest words) {
        mWords = words;
        if (words != null) for (final String w : keep()) words.keep(w);
    }

    WordSuggest words() { return mWords; }

    /** Whether words in this field are checked (the suggestion bar shows only then). */
    boolean isActive() { return mActive; }

    /** A text field opened or the language changed: decide whether to correct in it. */
    void start(final SettingsValues settings, final Locale locale) {
        forget();
        final InputAttributes field = settings.mInputAttributes;
        mActive = settings.mSpellCorrect && field != null && !field.mIsPasswordField
                && field.mShouldShowSuggestions && !field.mInputTypeNoAutoCorrect;
        if (!mActive) return;
        if (mSession != null && locale != null && locale.equals(mSessionLocale)) return;
        close();
        try {
            final TextServicesManager tsm = (TextServicesManager)
                    mIme.getSystemService(Context.TEXT_SERVICES_MANAGER_SERVICE);
            if (tsm == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !tsm.isSpellCheckerEnabled()) return;
            mSession = tsm.newSpellCheckerSession(null, locale, this, false);
            mSessionLocale = locale;
        } catch (RuntimeException e) {
            Log.w(TAG, "No spell checker: " + e);
            mSession = null;
        }
    }

    /** The keyboard was hidden or a field closed: drop any check in flight and the undo. */
    void forget() {
        mPending = null;
        mPendingSequence = -1;
        mUndoCorrected = null;
        mUndoTyped = null;
    }

    void close() {
        if (mSession != null) {
            try { mSession.close(); } catch (RuntimeException ignored) { }
        }
        mSession = null;
        mSessionLocale = null;
    }

    /** A word separator was just typed: check the word it finished. */
    public void onSeparator(final RichInputConnection connection) {
        mUndoCorrected = null;
        if (!mActive || mSession == null) return;
        final SpellFix.Word word = SpellFix.finishedWord(connection.getTextBeforeCursor(SpellFix.MAX_WORD + 4));
        if (word == null || keep().contains(word.word.toLowerCase(Locale.ROOT))) return;
        if (mWords != null && mWords.known(word.word)) return;   // a listed word needs no check
        mPending = word;
        mPendingSequence = ++mSequence;
        try {
            mSession.getSentenceSuggestions(
                    new TextInfo[] {new TextInfo(word.word, 0, mPendingSequence)}, SUGGESTIONS);
        } catch (RuntimeException e) {
            Log.w(TAG, "Spell check failed: " + e);
            mPending = null;
        }
    }

    /** Asks the spell checker about the word being typed, for the suggestion bar. */
    void lookUp(final String word) {
        mLookUp = null;
        if (!mActive || mSession == null || word == null || word.length() < 2) return;
        mLookUp = word;
        mLookUpSequence = ++mSequence;
        try {
            mSession.getSentenceSuggestions(
                    new TextInfo[] {new TextInfo(word, 0, mLookUpSequence)}, SUGGESTIONS);
        } catch (RuntimeException e) {
            mLookUp = null;
        }
    }

    /** Anything typed other than a separator: a backspace now deletes normally. */
    public void onOtherInput() {
        mUndoCorrected = null;
    }

    /**
     * Backspace: straight after a correction, put the typed word back and keep
     * it from now on.
     *
     * @return whether the backspace was used up
     */
    public boolean undo(final RichInputConnection connection) {
        final String corrected = mUndoCorrected, typed = mUndoTyped;
        mUndoCorrected = null;
        if (corrected == null || typed == null) return false;
        if (!connection.replaceTextBeforeCursor(corrected, typed)) return false;
        final String word = SpellFix.finishedWord(typed) != null
                ? SpellFix.finishedWord(typed).word : typed.trim();
        keepWord(word);
        return true;
    }

    @Override
    public void onGetSentenceSuggestions(final SentenceSuggestionsInfo[] results) {
        if (results == null) return;
        for (final SentenceSuggestionsInfo sentence : results) {
            if (sentence == null) continue;
            for (int i = 0; i < sentence.getSuggestionsCount(); i++) {
                handle(sentence.getSuggestionsInfoAt(i));
            }
        }
    }

    @Override
    public void onGetSuggestions(final SuggestionsInfo[] results) {
        if (results == null) return;
        for (final SuggestionsInfo info : results) handle(info);
    }

    private void handle(final SuggestionsInfo info) {
        if (info != null && mLookUp != null && info.getSequence() == mLookUpSequence) {
            final String typed = mLookUp;
            mLookUp = null;
            final String[] found = suggestions(info);
            mIme.onCheckerSuggestions(typed,
                    SpellFix.correction(typed, info.getSuggestionsAttributes(), found), found);
            return;
        }
        final SpellFix.Word word = mPending;
        if (info == null || word == null || info.getSequence() != mPendingSequence) return;
        mPending = null;
        final String[] suggestions = suggestions(info);
        final String fix = SpellFix.correction(word.word, info.getSuggestionsAttributes(), suggestions);
        if (fix == null) return;
        final String typed = word.word + word.separator, corrected = fix + word.separator;
        // Only if the word and its separator are still right before the cursor.
        if (mIme.mInputLogic.mConnection.replaceTextBeforeCursor(typed, corrected)) {
            mUndoTyped = typed;
            mUndoCorrected = corrected;
        }
    }

    private static String[] suggestions(final SuggestionsInfo info) {
        final int count = Math.max(0, info.getSuggestionsCount());
        final String[] out = new String[count];
        for (int i = 0; i < count; i++) out[i] = info.getSuggestionAt(i);
        return out;
    }

    /** Keeps a word as the owner spells it: never corrected, and offered in the bar. */
    void keepWord(final String word) {
        if (word == null || word.isEmpty()) return;
        remember(word.toLowerCase(Locale.ROOT));
        if (mWords != null) mWords.keep(word);
    }

    private Set<String> keep() {
        if (mKeep == null) {
            final SharedPreferences prefs = PreferenceManagerCompat.getDeviceSharedPreferences(mIme);
            mKeep = new HashSet<>(prefs.getStringSet(PREF_KEEP, new HashSet<String>()));
        }
        return mKeep;
    }

    private void remember(final String word) {
        if (word.isEmpty() || !keep().add(word)) return;
        PreferenceManagerCompat.getDeviceSharedPreferences(mIme).edit()
                .putStringSet(PREF_KEEP, new HashSet<>(mKeep)).apply();
    }
}
