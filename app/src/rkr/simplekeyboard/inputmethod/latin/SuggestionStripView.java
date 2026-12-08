/*
 * Koiros: the keyboard's suggestion bar. GPL-3.0-or-later; see LICENSE.
 */
package rkr.simplekeyboard.inputmethod.latin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import org.ostadix.koilife.KoirosKeys;
import org.ostadix.koilife.WordSuggest;

/**
 * Three suggested words above the keys: the best in the middle, the typed word
 * (in quotes, kept as typed) or the next best on the left, another on the
 * right. Each word is drawn in the lattice's flowing colour for where it sits
 * across the keyboard, the same colour as the letters on the keys below it,
 * and flows with them while the keyboard is on screen. A correction that the
 * next space will make is drawn bold.
 */
public final class SuggestionStripView extends View {
    /** A word was picked from the bar. */
    public interface Listener {
        void onPick(String word, boolean asTyped);
    }

    private static final int FALLBACK_TEXT = 0xFFE6E6E6;
    private static final int FALLBACK_BACKGROUND = 0xFF101014;

    private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPress = new Paint();
    private final float mDensity;
    private WordSuggest.Bar mBar;
    private Listener mListener;
    private int mPressed = -1;
    private boolean mFlowing;

    public SuggestionStripView(final Context context, final AttributeSet attrs) {
        super(context, attrs);
        mDensity = getResources().getDisplayMetrics().density;
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTextSize(17 * getResources().getDisplayMetrics().scaledDensity);
        mLine.setStrokeWidth(Math.max(1, mDensity));
    }

    public void setListener(final Listener listener) { mListener = listener; }

    /** Shows these words (null or an empty bar clears it). */
    public void show(final WordSuggest.Bar bar) {
        mBar = bar;
        mPressed = -1;
        invalidate();
    }

    @Override
    protected void onMeasure(final int widthSpec, final int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(44 * mDensity));
    }

    @Override
    protected void onDraw(final Canvas canvas) {
        final Context c = getContext();
        canvas.drawColor(KoirosKeys.background(c, FALLBACK_BACKGROUND));
        final float w = getWidth(), h = getHeight(), slot = w / 3;
        for (int i = 0; i < 3; i++) {
            final float position = (i + .5f) / 3;
            final int colour = KoirosKeys.letter(c, position, FALLBACK_TEXT);
            if (i > 0) {
                mLine.setColor(colour & 0x00FFFFFF | 0x40000000);
                canvas.drawLine(i * slot, h * .25f, i * slot, h * .75f, mLine);
            }
            final String word = mBar == null ? null : mBar.slots[i];
            if (word == null) continue;
            if (i == mPressed) {
                mPress.setColor(colour & 0x00FFFFFF | 0x26000000);
                canvas.drawRect(i * slot, 0, (i + 1) * slot, h, mPress);
            }
            final boolean bold = i == 1 && mBar.autoCorrects;
            mText.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            mText.setColor(i == mBar.literal ? colour & 0x00FFFFFF | 0xC0000000 : colour);
            final String label = i == mBar.literal ? "“" + word + "”" : word;
            final CharSequence fitted = TextUtils.ellipsize(label, mText, slot - 12 * mDensity,
                    TextUtils.TruncateAt.END);
            final float y = h / 2 - (mText.descent() + mText.ascent()) / 2;
            canvas.drawText(fitted, 0, fitted.length(), i * slot + slot / 2, y, mText);
        }
    }

    @Override
    public boolean onTouchEvent(final MotionEvent e) {
        final int slot = Math.max(0, Math.min(2, (int) (e.getX() * 3 / Math.max(1, getWidth()))));
        final String word = mBar == null ? null : mBar.slots[slot];
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mPressed = word == null ? -1 : slot;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                final boolean hit = mPressed == slot && word != null;
                mPressed = -1;
                invalidate();
                if (hit && mListener != null) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    mListener.onPick(word, slot == mBar.literal);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                mPressed = -1;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    // The words flow with the keys' colours while the bar is on screen, as the keys do.
    private final Runnable mRedraw = new Runnable() {
        @Override public void run() { invalidate(); }
    };
    private final Runnable mFlow = new Runnable() {
        @Override public void run() {
            if (!isShown() || !KoirosKeys.flows(getContext())) {
                mFlowing = false;
                return;
            }
            invalidate();
            postOnAnimationDelayed(this, 2 * KoirosKeys.frameMillis(getContext()));
        }
    };

    private void flow() {
        if (mFlowing || !isAttachedToWindow() || !isShown() || !KoirosKeys.flows(getContext())) return;
        mFlowing = true;
        postOnAnimation(mFlow);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        KoirosKeys.listen(mRedraw);
        flow();
    }

    @Override
    protected void onDetachedFromWindow() {
        KoirosKeys.unlisten(mRedraw);
        removeCallbacks(mFlow);
        mFlowing = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(final View changedView, final int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        flow();
    }
}
