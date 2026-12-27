package in.dainwi.hum;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The music itself: what plays, the library, and everything Android needs to know about it. One lives as long as the app's
 * process, whether or not a screen is open. Use it only from the main thread.
 */
final class Player implements Playback.Host, Disc.Listener, AudioManager.OnAudioFocusChangeListener {
    interface Listener {
        void onPlayerChanged();

        void onLibraryChanged();
    }

    /** Android 13 gave music a permission of its own. */
    static final String PERMISSION = Build.VERSION.SDK_INT >= 33
            ? "android.permission.READ_MEDIA_AUDIO" : Manifest.permission.READ_EXTERNAL_STORAGE;
    static final int NOTE = 1;
    static final String PREVIOUS = "previous";
    static final String TOGGLE = "toggle";
    static final String NEXT = "next";
    static final String STOP = "stop";
    static final String SHOW_SONG = "song";

    private static final String CHANNEL = "playing";
    private static final long REST_AFTER = 10 * 60_000;
    private static final long KEEP_PLACE_EVERY = 20_000;
    private static final long FILES_SETTLE = 800;

    private static Player only;

    private final Context context;
    private final Saved saved;
    private final Storage storage;
    private final AudioManager audio;
    private final NotificationManager notes;
    private final AudioFocusRequest focus;
    private final Disc disc;
    private final Playback playback;
    private final Playlists playlists;
    private final Covers covers;
    private final MediaSession session;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final AtomicBoolean readWaiting = new AtomicBoolean();
    private final List<Listener> listeners = new ArrayList<Listener>();

    private Library library;
    private PlayerService service;
    private boolean waitingForService;
    private boolean playWhenRead;
    /** Replaced as a whole, so the reader in the background always sees a complete one. */
    private volatile Renamed names;
    private Song shown;
    private Bitmap cover;
    private int keptVersion;
    private String noteShown;
    private long sleepAt;

    static Player get(Context context) {
        if (only == null) only = new Player(context.getApplicationContext());
        return only;
    }

    private Player(Context context) {
        this.context = context;
        saved = new Saved(context);
        storage = new Storage(context);
        playlists = saved.playlists();
        names = saved.names();
        covers = new Covers(storage, worker, handler, new Runnable() {
            @Override public void run() {
                if (shown == null || cover != null) return;
                cover = covers.of(shown);
                if (cover == null) return;
                describe();
                changed();
            }
        });
        audio = context.getSystemService(AudioManager.class);
        notes = context.getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL, context.getString(R.string.channel), NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        notes.createNotificationChannel(channel);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(Disc.MUSIC)
                .setOnAudioFocusChangeListener(this, handler)
                .build();
        session = new MediaSession(context, "Hum");
        session.setCallback(new Controls(), handler);
        session.setSessionActivity(openSong());
        session.setMediaButtonBroadcastReceiver(new ComponentName(context, ButtonReceiver.class));
        disc = new Disc(context, handler, this);
        playback = new Playback(new Queue(new Random()), disc, this);
        playback.setRepeat(saved.repeat());
    }

    void listen(Listener listener) {
        listeners.add(listener);
    }

    void stopListening(Listener listener) {
        listeners.remove(listener);
    }

    // The library

    boolean mayRead() {
        return context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED;
    }

    /** Null until the first read is done. */
    Library library() {
        return library;
    }

    /** Reads the songs in the background. Many requests in a row share one read. */
    void read() {
        if (!mayRead() || !readWaiting.compareAndSet(false, true)) return;
        worker.execute(new Runnable() {
            @Override public void run() {
                readWaiting.set(false);
                Library found;
                try {
                    found = new Library(storage.songs(names));
                } catch (RuntimeException unavailable) {
                    found = null;
                }
                final Library next = found;
                handler.post(new Runnable() {
                    @Override public void run() {
                        readDone(next);
                    }
                });
            }
        });
    }

    private void readDone(Library next) {
        boolean first = library == null;
        if (next == null && !first) return;
        library = next == null ? new Library(Collections.<Song>emptyList()) : next;
        if (first) {
            keptVersion = playback.version();
            playback.restore(library, saved.queue(), saved.place(), saved.position());
            context.getContentResolver().registerContentObserver(Storage.SONGS, true, new ContentObserver(handler) {
                @Override public void onChange(boolean self) {
                    handler.removeCallbacks(readAgain);
                    handler.postDelayed(readAgain, FILES_SETTLE);
                }
            });
        } else {
            playback.refresh(library);
        }
        tellLibrary();
        if (playWhenRead) {
            playWhenRead = false;
            if (playback.current() == null) leave(); else playback.play();
        }
    }

    private final Runnable readAgain = new Runnable() {
        @Override public void run() {
            read();
        }
    };

    private void tellLibrary() {
        for (Listener listener : new ArrayList<Listener>(listeners)) listener.onLibraryChanged();
    }

    // Playlists

    List<String> playlistNames() {
        return playlists.names();
    }

    /** Favourites and the newest songs first, then the user's own. */
    List<Group> playlistGroups() {
        List<Group> groups = new ArrayList<Group>();
        groups.add(playlist(Playlists.FAVOURITES));
        groups.add(new Group(context.getString(R.string.recent), Times.songs(library.recent().size()), library.recent()));
        for (String name : playlists.names()) groups.add(playlist(name));
        return groups;
    }

    Group playlist(String name) {
        List<Song> songs = library.find(playlists.keys(name));
        return new Group(name, Times.songs(songs.size()), songs);
    }

    boolean isFavourite(Song song) {
        return playlists.has(Playlists.FAVOURITES, song.key);
    }

    void toggleFavourite(Song song) {
        playlists.toggle(Playlists.FAVOURITES, song.key);
        playlistsChanged();
    }

    boolean createPlaylist(String name) {
        boolean made = playlists.create(name);
        if (made) playlistsChanged();
        return made;
    }

    boolean addTo(String name, Song song) {
        boolean added = playlists.add(name, song.key);
        if (added) playlistsChanged();
        return added;
    }

    void removeFrom(String name, Song song) {
        playlists.remove(name, song.key);
        playlistsChanged();
    }

    void deletePlaylist(String name) {
        playlists.delete(name);
        playlistsChanged();
    }

    private void playlistsChanged() {
        saved.keepPlaylists(playlists);
        tellLibrary();
    }

    // Changing files. Android asks the user first, on the screen, and these follow after a yes.

    /** The file is gone for good. */
    void deleted(String key) {
        names = names.without(key);
        playlists.forget(key);
        saved.keepNames(names);
        saved.keepPlaylists(playlists);
        read();
    }

    /** Renames the file. The song keeps its playlists, its place in the line and, if it is playing, its sound. */
    void rename(final long id, final String key, final String old, final String name) {
        worker.execute(new Runnable() {
            @Override public void run() {
                final String wanted = Renamed.file(name, Song.file(key));
                final String now = storage.rename(id, key, wanted);
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (now == null) {
                            say(context.getString(R.string.cannot_rename, old));
                            return;
                        }
                        if (now.equals(key) && !wanted.equals(Song.file(key))) say(context.getString(R.string.kept_file));
                        names = names.without(key).with(now, name);
                        playlists.move(key, now);
                        saved.keepNames(names);
                        saved.keepPlaylists(playlists);
                        read();
                    }
                });
            }
        });
    }

    // What is playing

    Playback playback() {
        return playback;
    }

    void toggle() {
        if (playback.isPlaying()) playback.pause(); else playback.play();
    }

    void shuffle(List<Song> songs) {
        if (songs.isEmpty()) return;
        playback.setShuffle(true);
        playback.playFrom(songs, new Random().nextInt(songs.size()));
    }

    /** Null while the current song's cover is still being looked for. */
    Bitmap cover() {
        return cover;
    }

    // Sleep

    /** Stops the music after this many minutes. Zero turns the timer off. */
    void sleepIn(int minutes) {
        handler.removeCallbacks(sleep);
        sleepAt = minutes == 0 ? 0 : SystemClock.uptimeMillis() + minutes * 60_000L;
        if (minutes > 0) handler.postDelayed(sleep, minutes * 60_000L);
        playback.setSleepAtEnd(false);
    }

    void sleepAfterSong() {
        sleepIn(0);
        playback.setSleepAtEnd(true);
    }

    /** Minutes left, rounded up, or zero when the timer is off. */
    int sleepLeft() {
        return sleepAt == 0 ? 0 : (int) Math.max(1, (sleepAt - SystemClock.uptimeMillis() + 59_999) / 60_000);
    }

    private final Runnable sleep = new Runnable() {
        @Override public void run() {
            sleepAt = 0;
            playback.pause();
        }
    };

    // Playback.Host: sound

    /** Android lets an app make sound for long only from a foreground service, so that has to be running first. */
    @Override public void askForSound() {
        if (service != null) {
            requestFocus();
            return;
        }
        waitingForService = startService();
        if (!waitingForService) playback.soundRefused();
    }

    private boolean startService() {
        try {
            context.startForegroundService(new Intent(context, PlayerService.class));
            return true;
        } catch (IllegalStateException refused) {
            // Android doesn't allow a start from the background right now.
            return false;
        }
    }

    void serviceStarted(PlayerService started) {
        if (service == null) context.registerReceiver(unplugged, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        service = started;
        session.setActive(true);
        if (waitingForService) {
            waitingForService = false;
            requestFocus();
        } else if (!playWhenRead && !playback.isPlaying()) {
            leave();
        }
    }

    private void requestFocus() {
        if (audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) playback.soundGranted();
        else playback.soundRefused();
    }

    @Override public void giveUpSound() {
        audio.abandonAudioFocusRequest(focus);
    }

    @Override public void onAudioFocusChange(int change) {
        if (change == AudioManager.AUDIOFOCUS_GAIN) playback.soundGranted();
        else if (change == AudioManager.AUDIOFOCUS_LOSS) playback.soundLost(false);
        else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) playback.soundLost(true);
        // For a short beep Android turns the music down by itself.
    }

    private final BroadcastReceiver unplugged = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            playback.pause();
        }
    };

    @Override public void onReady() {
        playback.ready();
        Song next = playback.following();
        if (next != null) covers.of(next);
        changed();
    }

    @Override public void onFinished() {
        playback.finished();
    }

    @Override public void onFailed() {
        playback.failed();
    }

    @Override public void cannotPlay(Song song) {
        say(context.getString(R.string.cannot_play, song.title));
    }

    private void say(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    // Ending

    /** After a long pause, or when asked: no service, no notification, nothing listening. The place in the song is kept. */
    void leave() {
        if (service == null) return;
        PlayerService ending = service;
        serviceEnded(ending);
        ending.stopForeground(Service.STOP_FOREGROUND_REMOVE);
        ending.stopSelf();
    }

    void serviceEnded(PlayerService ended) {
        if (service != ended) return;
        service = null;
        noteShown = null;
        handler.removeCallbacks(leaveLater);
        context.unregisterReceiver(unplugged);
        playback.rest();
        disc.release();
        covers.forget();
        session.setActive(false);
        keep.run();
    }

    private final Runnable leaveLater = new Runnable() {
        @Override public void run() {
            leave();
        }
    };

    void appSwipedAway() {
        if (!playback.isPlaying()) leave();
    }

    /** Play was pressed on the earphones while the app wasn't running. */
    void playLast() {
        if (library != null) {
            playback.play();
        } else if (mayRead() && startService()) {
            playWhenRead = true;
            read();
        }
    }

    void command(String action) {
        if (PREVIOUS.equals(action)) playback.previous();
        else if (NEXT.equals(action)) playback.next();
        else if (TOGGLE.equals(action)) toggle();
        else if (STOP.equals(action)) leave();
    }

    // Playback.Host: telling everyone

    @Override public void changed() {
        if (playback == null) return;
        Song song = playback.current();
        if (song != shown) newSong(song);
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP
                | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO;
        boolean playing = playback.isPlaying();
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(actions)
                .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, playback.position(), playing ? 1 : 0)
                .build());
        handler.removeCallbacks(leaveLater);
        if (service != null && !playing) handler.postDelayed(leaveLater, REST_AFTER);
        handler.removeCallbacks(keep);
        handler.postDelayed(keep, 300);
        showNote();
        for (Listener listener : new ArrayList<Listener>(listeners)) listener.onPlayerChanged();
    }

    /** Saves the queue and the place in the song, and keeps doing so while the music plays. */
    private final Runnable keep = new Runnable() {
        @Override public void run() {
            handler.removeCallbacks(this);
            // An empty library usually means the phone wasn't ready, so don't forget the queue because of it.
            if (library == null || library.songs.all().isEmpty()) return;
            if (keptVersion != playback.version()) {
                keptVersion = playback.version();
                saved.keepQueue(playback.write());
            }
            saved.keepRepeat(playback.repeat());
            saved.keepPlace(playback.place(), playback.position());
            if (playback.isPlaying()) handler.postDelayed(this, KEEP_PLACE_EVERY);
        }
    };

    /** Another song, or the same one after a new read of the phone. */
    private void newSong(Song song) {
        shown = song;
        cover = song == null ? null : covers.of(song);
        describe();
    }

    /** What the lock screen, the car and the earphones show. */
    private void describe() {
        MediaMetadata.Builder about = new MediaMetadata.Builder();
        if (shown != null) {
            about.putString(MediaMetadata.METADATA_KEY_TITLE, shown.title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, shown.artist)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, shown.album)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, shown.duration);
        }
        if (cover != null) about.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, cover);
        session.setMetadata(about.build());
    }

    private void showNote() {
        if (service == null) return;
        String now = (shown == null ? "" : shown.id + shown.title + shown.artist) + playback.isPlaying() + (cover != null);
        if (now.equals(noteShown)) return;
        noteShown = now;
        notes.notify(NOTE, note());
    }

    Notification note() {
        boolean playing = playback.isPlaying();
        Notification.Builder note = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.small)
                .setContentTitle(shown == null ? context.getString(R.string.app_name) : shown.title)
                .setContentText(shown == null ? "" : shown.artist)
                .setContentIntent(openSong())
                .setDeleteIntent(send(STOP, 4))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                .setColor(context.getColor(R.color.clay))
                .setOngoing(playing)
                .setShowWhen(false)
                .addAction(button(R.drawable.previous, R.string.previous, PREVIOUS, 1))
                .addAction(button(playing ? R.drawable.pause : R.drawable.play, playing ? R.string.pause : R.string.play, TOGGLE, 2))
                .addAction(button(R.drawable.next, R.string.next, NEXT, 3))
                .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1, 2));
        if (cover != null) note.setLargeIcon(cover);
        return note.build();
    }

    private Notification.Action button(int icon, int name, String action, int code) {
        return new Notification.Action.Builder(Icon.createWithResource(context, icon), context.getString(name), send(action, code)).build();
    }

    private PendingIntent send(String action, int code) {
        return PendingIntent.getService(context, code, new Intent(context, PlayerService.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private PendingIntent openSong() {
        return PendingIntent.getActivity(context, 0, new Intent(context, MusicActivity.class).putExtra(SHOW_SONG, true),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** The lock screen, the notification, a car or earphones. */
    private final class Controls extends MediaSession.Callback {
        @Override public void onPlay() {
            playback.play();
        }

        @Override public void onPause() {
            playback.pause();
        }

        @Override public void onStop() {
            leave();
        }

        @Override public void onSkipToNext() {
            playback.next();
        }

        @Override public void onSkipToPrevious() {
            playback.previous();
        }

        @Override public void onSeekTo(long position) {
            playback.seek((int) position);
        }
    }
}
