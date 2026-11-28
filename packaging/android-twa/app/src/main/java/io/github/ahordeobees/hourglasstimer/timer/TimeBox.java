package io.github.ahordeobees.hourglasstimer.timer;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.EditText;

/**
 * One of the three boxes a time is typed into on the widget's settings screen: two digits. It behaves as
 * the boxes for a date do in Time Alive. Typing the second digit moves on to the next box, and
 * backspace in an empty box goes back to the one before, so a whole time can be typed and corrected
 * without touching the screen between boxes.
 *
 * Going back needs care. A keyboard on screen does not have to send a key press for backspace: many
 * ask the box to delete a character instead, and in an empty box that request changes nothing, so
 * nothing would be told. Both ways are caught here: the key press, and the request to delete.
 */
public class TimeBox extends EditText {
    private TimeBox before, after;

    public TimeBox(Context context, AttributeSet attrs) { super(context, attrs); }

    /** Joins this box to its neighbours; either may be null. */
    void between(TimeBox before, TimeBox after) { this.before = before; this.after = after; }

    @Override
    protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter);
        // the second digit has just been typed here: on to the next box, with what is in it ready to be typed over
        if (after != null && isFocused() && lengthAfter > lengthBefore && text.length() >= 2 && getSelectionEnd() >= 2) {
            after.requestFocus();
            after.selectAll();
        }
    }

    /** Backspace in an empty box: back to the box before, at the end of what is in it. True if it went. */
    boolean back() {
        if (before == null || length() > 0) return false;
        before.requestFocus();
        before.setSelection(before.length());
        return true;
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_DEL && back()) return true;
        return super.onKeyDown(code, event);
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo info) {
        InputConnection real = super.onCreateInputConnection(info);
        if (real == null) return null;
        return new InputConnectionWrapper(real, true) {
            @Override public boolean deleteSurroundingText(int beforeLength, int afterLength) {
                if (beforeLength > 0 && back()) return true;
                return super.deleteSurroundingText(beforeLength, afterLength);
            }
            @Override public boolean sendKeyEvent(KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_DEL && back()) return true;
                return super.sendKeyEvent(event);
            }
        };
    }
}
