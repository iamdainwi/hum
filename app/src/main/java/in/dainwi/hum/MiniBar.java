package in.dainwi.hum;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The current song at the bottom of the library. Its top edge fills with clay as the song goes on. */
final class MiniBar extends LinearLayout {
    private final Look look;
    private final Player player;
    private final View progress;
    private final TextView title;
    private final TextView artist;
    private final ImageView toggle;

    MiniBar(final MusicActivity host, Look look, final Player player) {
        super(host);
        this.look = look;
        this.player = player;
        setOrientation(VERTICAL);

        FrameLayout edge = new FrameLayout(host);
        edge.setBackgroundColor(look.line);
        progress = new View(host);
        progress.setBackgroundColor(look.clay);
        progress.setPivotX(0);
        progress.setScaleX(0);
        edge.addView(progress);

        title = look.line(20, look.ink);
        artist = look.line(16, look.soft);
        artist.setPadding(0, look.dp(4), 0, 0);
        LinearLayout names = new LinearLayout(host);
        names.setOrientation(VERTICAL);
        names.setPadding(look.dp(Look.MARGIN), 0, look.dp(8), 0);
        names.addView(title);
        names.addView(artist);
        toggle = look.button(R.drawable.play, R.string.play, look.ink);
        ImageView next = look.button(R.drawable.next, R.string.next, look.ink);

        LinearLayout line = new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, 0, look.dp(12), 0);
        line.addView(names, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        line.addView(toggle, new LayoutParams(look.dp(56), look.dp(56)));
        line.addView(next, new LayoutParams(look.dp(56), look.dp(56)));
        addView(edge, new LayoutParams(LayoutParams.MATCH_PARENT, look.dp(2)));
        addView(line, new LayoutParams(LayoutParams.MATCH_PARENT, look.dp(72)));

        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                host.openSong();
            }
        });
        toggle.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                player.toggle();
            }
        });
        next.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                player.playback().next();
            }
        });
    }

    void refresh() {
        Song song = player.playback().current();
        if (song == null) return;
        boolean playing = player.playback().isPlaying();
        Look.say(title, song.title);
        Look.say(artist, song.artist);
        toggle.setImageResource(playing ? R.drawable.pause : R.drawable.play);
        toggle.setContentDescription(look.context.getString(playing ? R.string.pause : R.string.play));
        tick();
    }

    void tick() {
        Song song = player.playback().current();
        if (song != null && song.duration > 0) progress.setScaleX(Math.min(1, player.playback().position() / (float) song.duration));
    }
}
