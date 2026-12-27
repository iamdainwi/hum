package in.dainwi.hum;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.graphics.text.LineBreaker;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** The page of the current song: its cover, its name and everything to control it. */
final class PlayingPage extends LinearLayout {
    private final Look look;
    private final Player player;
    private final ImageView cover;
    private final TextView title;
    private final TextView artist;
    private final SeekBar place;
    private final TextView elapsed;
    private final TextView length;
    private final ImageView shuffle;
    private final ImageView toggle;
    private final ImageView repeat;
    private final TextView favourite;
    private final TextView sleep;
    private Bitmap picture;
    private boolean dragging;

    PlayingPage(final MusicActivity host, Look look, final Player player) {
        super(host);
        this.look = look;
        this.player = player;
        final Playback playback = player.playback();
        setOrientation(VERTICAL);
        setBackgroundColor(look.paper);
        // Without this, a tap on an empty part would fall through to the library underneath.
        setClickable(true);

        ImageView close = look.button(R.drawable.down, R.string.close, look.soft);
        ImageView more = look.button(R.drawable.more, R.string.more, look.soft);
        cover = new Square(look);
        title = look.text(30, look.ink);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
        artist = look.line(20, look.soft);
        artist.setPadding(0, look.dp(8), 0, 0);

        FrameLayout sleeve = new FrameLayout(host);
        sleeve.addView(cover, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.BOTTOM));

        place = new SeekBar(host);
        place.setProgressTintList(ColorStateList.valueOf(look.clay));
        place.setProgressBackgroundTintList(ColorStateList.valueOf(look.soft));
        place.setThumbTintList(ColorStateList.valueOf(look.clay));
        place.setPadding(look.dp(Look.MARGIN), look.dp(14), look.dp(Look.MARGIN), look.dp(14));
        place.setContentDescription(host.getString(R.string.place));
        elapsed = look.line(16, look.soft);
        length = look.line(16, look.soft);
        LinearLayout times = new LinearLayout(host);
        times.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        times.addView(elapsed, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        times.addView(length, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        shuffle = look.button(R.drawable.shuffle, R.string.shuffle_off, look.soft);
        ImageView previous = look.button(R.drawable.previous, R.string.previous, look.ink);
        toggle = look.button(R.drawable.play_large, R.string.play, look.onClay);
        toggle.setImageTintList(ColorStateList.valueOf(look.onClay));
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(Look.pressed(look.clay, look.clayDown));
        toggle.setBackground(round);
        ImageView next = look.button(R.drawable.next, R.string.next, look.ink);
        repeat = look.button(R.drawable.repeat, R.string.repeat_off, look.soft);
        LinearLayout buttons = new LinearLayout(host);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        // The outer pictures line up with the margin; their touch areas reach past it.
        buttons.setPadding(look.dp(Look.MARGIN - 20), 0, look.dp(Look.MARGIN - 20), 0);
        for (ImageView button : new ImageView[] {shuffle, previous, toggle, next, repeat}) {
            FrameLayout place = new FrameLayout(host);
            int size = look.dp(button == toggle ? 76 : 56);
            int side = button == shuffle ? Gravity.START : button == repeat ? Gravity.END : Gravity.CENTER_HORIZONTAL;
            place.addView(button, new FrameLayout.LayoutParams(size, size, side | Gravity.CENTER_VERTICAL));
            buttons.addView(place, new LayoutParams(0, look.dp(80), button == toggle ? 1.3f : 1));
        }

        favourite = look.sharing(17, look.ink);
        TextView upNext = look.sharing(17, look.ink);
        upNext.setText(R.string.up_next);
        sleep = look.sharing(17, look.ink);
        sleep.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        LinearLayout words = new LinearLayout(host);
        words.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        // Equal sides keep the middle word in the middle when the others change.
        words.addView(favourite, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        words.addView(upNext, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        words.addView(sleep, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        // Both pictures line up with the margins; their touch areas reach past them.
        FrameLayout corners = new FrameLayout(host);
        corners.addView(close, new FrameLayout.LayoutParams(look.dp(56), look.dp(56), Gravity.START));
        corners.addView(more, new FrameLayout.LayoutParams(look.dp(56), look.dp(56), Gravity.END));
        corners.setPadding(look.dp(Look.MARGIN - 22), 0, look.dp(Look.MARGIN - 26), 0);
        addView(corners);
        LayoutParams room = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1);
        room.setMargins(look.dp(Look.MARGIN), look.dp(4), look.dp(Look.MARGIN), 0);
        addView(sleeve, room);
        addView(title, inside(24));
        addView(artist, inside(0));
        LayoutParams wide = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        wide.topMargin = look.dp(14);
        addView(place, wide);
        addView(times);
        LayoutParams spaced = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        spaced.topMargin = look.dp(12);
        addView(buttons, spaced);
        LayoutParams last = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        last.topMargin = look.dp(8);
        addView(words, last);

        close.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                host.closeSong();
            }
        });
        more.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                if (playback.current() != null) host.showSongOptions(playback.current(), null);
            }
        });
        toggle.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                player.toggle();
            }
        });
        previous.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                playback.previous();
            }
        });
        next.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                playback.next();
            }
        });
        shuffle.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                playback.setShuffle(!playback.isShuffled());
            }
        });
        repeat.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                playback.setRepeat((playback.repeat() + 1) % 3);
            }
        });
        favourite.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                if (playback.current() != null) player.toggleFavourite(playback.current());
            }
        });
        upNext.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                host.showUpNext();
            }
        });
        sleep.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                host.showSleep();
            }
        });
        place.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int position, boolean byFinger) {
                if (dragging) Look.say(elapsed, Times.clock(position));
                else if (byFinger) playback.seek(position); // A screen reader or a keyboard moves the line without dragging it.
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {
                dragging = true;
            }

            @Override public void onStopTrackingTouch(SeekBar bar) {
                dragging = false;
                playback.seek(bar.getProgress());
            }
        });
    }

    private LayoutParams inside(float top) {
        LayoutParams inside = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        inside.setMargins(look.dp(Look.MARGIN), look.dp(top), look.dp(Look.MARGIN), 0);
        return inside;
    }

    void refresh() {
        Playback playback = player.playback();
        Song song = playback.current();
        if (song == null) return;
        Look.say(title, song.title);
        Look.say(artist, song.artist);
        // Until the new cover has been found, the last one stays.
        if (player.cover() != null && player.cover() != picture) {
            picture = player.cover();
            cover.setImageBitmap(picture);
        }
        place.setMax(song.duration);
        Look.say(length, Times.clock(song.duration));
        boolean playing = playback.isPlaying();
        toggle.setImageResource(playing ? R.drawable.pause_large : R.drawable.play_large);
        toggle.setContentDescription(look.context.getString(playing ? R.string.pause : R.string.play));
        mark(shuffle, playback.isShuffled(), playback.isShuffled() ? R.string.shuffle_on : R.string.shuffle_off);
        repeat.setImageResource(playback.repeat() == Playback.REPEAT_ONE ? R.drawable.repeat_one : R.drawable.repeat);
        mark(repeat, playback.repeat() != Playback.REPEAT_OFF, playback.repeat() == Playback.REPEAT_OFF ? R.string.repeat_off
                : playback.repeat() == Playback.REPEAT_ALL ? R.string.repeat_all : R.string.repeat_one);
        boolean loved = player.isFavourite(song);
        favourite.setText(loved ? R.string.favourite_on : R.string.favourite);
        favourite.setTextColor(look.touchable(loved ? look.clayText : look.ink));
        tick();
    }

    private void mark(ImageView button, boolean on, int description) {
        button.setImageTintList(look.touchable(on ? look.clay : look.soft));
        button.setContentDescription(look.context.getString(description));
    }

    /** Moves the time along. It is called twice a second while the page can be seen. */
    void tick() {
        Playback playback = player.playback();
        if (!dragging) {
            place.setProgress(playback.position());
            Look.say(elapsed, Times.clock(playback.position()));
        }
        int minutes = player.sleepLeft();
        boolean on = minutes > 0 || playback.isSleepAtEnd();
        String words = minutes > 0 ? look.context.getString(R.string.sleep_left, minutes)
                : look.context.getString(on ? R.string.sleep_end : R.string.sleep);
        if (words.contentEquals(sleep.getText())) return;
        sleep.setText(words);
        sleep.setTextColor(look.touchable(on ? look.clayText : look.ink));
    }

    /** Keeps the page between the status bar and the navigation bar. */
    void fit(int left, int top, int right, int bottom) {
        setPadding(left, top, right, bottom + look.dp(8));
    }

    /** A cover as large as its space allows, always square, with soft corners. */
    private static final class Square extends ImageView {
        Square(Look look) {
            super(look.context);
            setScaleType(ScaleType.CENTER_CROP);
            setBackground(look.shape(look.line, 10));
            setClipToOutline(true);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int side = Math.min(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
            setMeasuredDimension(side, side);
        }
    }
}
