package in.dainwi.hum;

import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A panel that rises from the bottom: a title, a line of help and a few things to choose from. */
final class Sheet extends FrameLayout {
    private final Look look;
    private final View behind;
    private final ScrollView panel;
    private final LinearLayout lines;
    private EditText field;
    private boolean open;

    Sheet(Look look, View behind) {
        super(look.context);
        this.look = look;
        this.behind = behind;
        setVisibility(GONE);
        setBackgroundColor(look.shade);
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                close();
            }
        });

        lines = new LinearLayout(look.context);
        lines.setOrientation(LinearLayout.VERTICAL);
        panel = new ScrollView(look.context);
        panel.setVerticalScrollBarEnabled(false);
        panel.addView(lines, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        GradientDrawable card = look.shape(look.card, 0);
        float round = look.dp(24);
        card.setCornerRadii(new float[] {round, round, round, round, 0, 0, 0, 0});
        panel.setBackground(card);

        LayoutParams low = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        low.topMargin = look.dp(96);
        addView(panel, low);
    }

    boolean isOpen() {
        return open;
    }

    /** Opens the panel with this title, or swaps what an open panel shows. */
    void open(String title, String help) {
        animate().cancel();
        panel.animate().cancel();
        hideKeyboard();
        lines.removeAllViews();
        panel.scrollTo(0, 0);
        TextView heading = look.text(28, look.ink);
        heading.setText(title);
        heading.setPadding(look.dp(Look.MARGIN), look.dp(30), look.dp(Look.MARGIN), look.dp(help == null ? 12 : 8));
        heading.setAccessibilityHeading(true);
        lines.addView(heading);
        if (help != null) note(help);
        setAccessibilityPaneTitle(title);
        behind.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setVisibility(VISIBLE);
        if (!open) {
            setAlpha(0);
            panel.setTranslationY(look.dp(64));
        }
        open = true;
        animate().alpha(1).setDuration(160);
        panel.animate().translationY(0).setDuration(220).setInterpolator(Stage.EASE);
    }

    void close() {
        if (!open) return;
        open = false;
        hideKeyboard();
        behind.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        animate().cancel();
        panel.animate().cancel();
        animate().alpha(0).setDuration(120).withEndAction(new Runnable() {
            @Override public void run() {
                setVisibility(GONE);
                lines.removeAllViews();
            }
        });
    }

    /** A line of help that can't be tapped. */
    void note(String text) {
        TextView note = look.text(18, look.soft);
        note.setText(text);
        note.setLineSpacing(0, 1.3f);
        note.setPadding(look.dp(Look.MARGIN), look.dp(4), look.dp(Look.MARGIN), look.dp(16));
        lines.addView(note);
    }

    /** Something to choose. The panel closes first, then the action runs. */
    void choice(String label, int color, final Runnable action) {
        TextView choice = look.word(23, color);
        choice.setText(label);
        choice.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                close();
                action.run();
            }
        });
        lines.addView(choice);
    }

    /** A line to type in. The keyboard opens with it, and its Done key does the same as the button. */
    EditText field(int hint, int button, final Runnable done) {
        field = new EditText(look.context);
        look.dress(field, 23, look.ink);
        field.setHint(hint);
        field.setHintTextColor(look.soft);
        field.setBackground(null);
        field.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setMinHeight(look.dp(60));
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView view, int action, KeyEvent key) {
                if (key == null || key.getAction() == KeyEvent.ACTION_DOWN) done.run();
                return true;
            }
        });
        lines.addView(field);
        TextView confirm = look.word(23, look.clayText);
        confirm.setText(button);
        confirm.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                done.run();
            }
        });
        lines.addView(confirm);
        final EditText typing = field;
        typing.post(new Runnable() {
            @Override public void run() {
                typing.requestFocus();
                keyboard().showSoftInput(typing, 0);
            }
        });
        return field;
    }

    private void hideKeyboard() {
        if (field == null) return;
        keyboard().hideSoftInputFromWindow(field.getWindowToken(), 0);
        field.clearFocus();
        field = null;
    }

    private InputMethodManager keyboard() {
        return look.context.getSystemService(InputMethodManager.class);
    }

    /** Keeps the last line clear of the navigation bar or the keyboard. */
    void fit(int bottom) {
        lines.setPadding(0, 0, 0, bottom + look.dp(12));
    }
}
