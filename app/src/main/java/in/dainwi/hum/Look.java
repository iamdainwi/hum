package in.dainwi.hum;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;

/** The player's type, colours and sizes in one place. They match Quiet. */
final class Look {
    /** Every name starts this far from the left edge, on every page. */
    static final int MARGIN = 32;
    /** The height of a line you can tap. */
    static final int ROW = 54;

    final Context context;
    final Typeface serif;
    final int paper;
    final int card;
    final int ink;
    final int soft;
    final int line;
    final int clay;
    final int clayText;
    final int clayDown;
    final int onClay;
    final int shade;
    /** Rows ask for the same few colours again and again while a list moves. */
    private final Map<Integer, ColorStateList> touchables = new HashMap<Integer, ColorStateList>();

    Look(Context context) {
        this.context = context;
        serif = font(R.font.serif);
        paper = context.getColor(R.color.paper);
        card = context.getColor(R.color.card);
        ink = context.getColor(R.color.ink);
        soft = context.getColor(R.color.soft);
        line = context.getColor(R.color.line);
        clay = context.getColor(R.color.clay);
        clayText = context.getColor(R.color.clay_text);
        clayDown = context.getColor(R.color.clay_down);
        onClay = context.getColor(R.color.on_clay);
        shade = context.getColor(R.color.shade);
    }

    private Typeface font(int id) {
        try {
            return context.getResources().getFont(id);
        } catch (Resources.NotFoundException unreadable) {
            return Typeface.SERIF;
        }
    }

    int dp(float size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    TextView text(float size, int color) {
        TextView view = new TextView(context);
        dress(view, size, color);
        return view;
    }

    void dress(TextView view, float size, int color) {
        view.setTypeface(serif);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
    }

    /** Android measures a label again whenever it is set, so it is only set when the words change. */
    static void say(TextView view, String words) {
        if (!words.contentEquals(view.getText())) view.setText(words);
    }

    /** Text on one line. Long names end in three dots. */
    TextView line(float size, int color) {
        TextView view = text(size, color);
        view.setSingleLine();
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    /** For words that share a line. They are large already and keep that size, so a larger text setting can't push one out. */
    TextView sharing(float size, int color) {
        TextView view = word(size, color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        view.setPadding(0, 0, 0, 0);
        return view;
    }

    /** A line to tap. It turns clay under the finger. */
    TextView word(float size, int color) {
        TextView view = line(size, color);
        view.setTextColor(touchable(color));
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(dp(MARGIN), 0, dp(MARGIN), 0);
        view.setMinHeight(dp(ROW));
        return view;
    }

    /** A picture to tap, with words for screen readers. */
    ImageView button(int picture, int description, int color) {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setImageResource(picture);
        view.setImageTintList(touchable(color));
        view.setContentDescription(context.getString(description));
        return view;
    }

    GradientDrawable shape(int color, float round) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(round));
        return shape;
    }

    /** Clay marks what is being touched. Things that are already clay turn to ink instead. */
    ColorStateList touchable(int color) {
        ColorStateList made = touchables.get(color);
        if (made == null) touchables.put(color, made = pressed(color, color == clay || color == clayText ? ink : clay));
        return made;
    }

    static ColorStateList pressed(int color, int down) {
        return new ColorStateList(
                new int[][] {{android.R.attr.state_pressed}, {android.R.attr.state_focused}, {android.R.attr.state_selected}, {}},
                new int[] {down, down, down, color});
    }
}
