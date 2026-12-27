package in.dainwi.hum;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.PowerManager;
import java.io.IOException;

/** Plays one file at a time through Android's own player, and keeps the next one open so it can start without a wait. */
final class Disc implements Playback.Speaker, MediaPlayer.OnPreparedListener, MediaPlayer.OnCompletionListener,
        MediaPlayer.OnErrorListener {
    interface Listener {
        void onReady();

        void onFinished();

        void onFailed();
    }

    static final AudioAttributes MUSIC = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();
    /** Longer than any file on the phone needs to load. */
    private static final long LOADING = 30_000;

    private final Context context;
    private final Handler handler;
    private final Listener listener;
    /** Android's player keeps the phone awake only while it sounds. This covers the moments between two songs. */
    private final PowerManager.WakeLock awake;

    private MediaPlayer player;
    private boolean ready;
    private boolean wanted;
    private int startAt;

    private MediaPlayer ahead;
    private String aheadKey;
    private boolean aheadReady;

    Disc(Context context, Handler handler, Listener listener) {
        this.context = context;
        this.handler = handler;
        this.listener = listener;
        awake = context.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hum:loading");
        awake.setReferenceCounted(false);
    }

    @Override public void load(Song song, int position) {
        close();
        awake.acquire(LOADING);
        startAt = position;
        wanted = false;
        if (ahead != null && position == 0 && song.key.equals(aheadKey)) {
            player = ahead;
            ready = aheadReady;
            ahead = null;
            aheadReady = false;
            if (ready) sayReady(player);
        } else {
            closeAhead();
            player = open(song);
        }
    }

    private void sayReady(final MediaPlayer opened) {
        handler.post(new Runnable() {
            @Override public void run() {
                if (opened == player) listener.onReady();
            }
        });
    }

    @Override public void expect(Song song) {
        if (ahead != null && song != null && song.key.equals(aheadKey)) return;
        closeAhead();
        if (song == null) return;
        aheadKey = song.key;
        ahead = open(song);
    }

    /** Starts opening a file. The answer comes a little later, to onPrepared or onError. */
    private MediaPlayer open(Song song) {
        MediaPlayer file = new MediaPlayer();
        file.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
        file.setAudioAttributes(MUSIC);
        file.setOnPreparedListener(this);
        file.setOnCompletionListener(this);
        file.setOnErrorListener(this);
        try {
            file.setDataSource(context, Storage.uri(song.id));
            file.prepareAsync();
        } catch (IOException | RuntimeException unreadable) {
            onError(file, 0, 0);
        }
        return file;
    }

    @Override public void play() {
        wanted = true;
        if (!ready) return;
        player.start();
        awake.release();
    }

    @Override public void pause() {
        wanted = false;
        if (ready && player.isPlaying()) player.pause();
        awake.release();
    }

    @Override public void seek(int position) {
        if (ready) player.seekTo(position); else startAt = position;
    }

    @Override public int position() {
        return ready ? player.getCurrentPosition() : startAt;
    }

    /** Lets go of every file. */
    void release() {
        close();
        closeAhead();
        awake.release();
    }

    private void close() {
        if (player != null) player.release();
        player = null;
        ready = false;
    }

    private void closeAhead() {
        if (ahead != null) ahead.release();
        ahead = null;
        aheadReady = false;
    }

    @Override public void onPrepared(MediaPlayer opened) {
        if (opened == ahead) aheadReady = true;
        if (opened != player) return;
        ready = true;
        if (startAt > 0) player.seekTo(startAt);
        if (wanted) player.start();
        awake.release();
        listener.onReady();
    }

    /** Android lets the phone sleep right after this returns, even if the song was started again, so what follows waits a moment. */
    @Override public void onCompletion(final MediaPlayer done) {
        if (done != player || !ready) return;
        awake.acquire(LOADING);
        handler.post(new Runnable() {
            @Override public void run() {
                if (done == player) listener.onFinished();
            }
        });
    }

    /** Reported a moment later, so a long run of broken files can't pile up inside one call. */
    @Override public boolean onError(final MediaPlayer broken, int what, int extra) {
        if (broken == player) ready = false;
        handler.post(new Runnable() {
            @Override public void run() {
                if (broken == ahead) {
                    // Its turn may never come. If it does, it is tried again and then reported.
                    closeAhead();
                } else if (broken == player) {
                    release();
                    listener.onFailed();
                }
            }
        });
        return true;
    }
}
