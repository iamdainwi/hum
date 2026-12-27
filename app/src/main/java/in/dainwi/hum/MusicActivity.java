package in.dainwi.hum;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentSender;
import android.graphics.Insets;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.util.Collections;
import java.util.List;

/** The one screen of the app. It joins the library, the page of the current song and the panels. */
public final class MusicActivity extends Activity implements Player.Listener {
    private static final int ASK_TO_READ = 1;
    private static final int DELETE = 2;
    private static final int RENAME = 3;
    private static final long TICK = 500;
    private static final int UP_NEXT = 40;
    private static final String TAB = "tab";
    private static final String ASKED = "asked";
    private static final String ID = "id";
    private static final String KEY = "key";
    private static final String TITLE = "title";
    private static final String NAME = "name";

    private final Handler ticker = new Handler(Looper.getMainLooper());

    private Look look;
    private Player player;
    private LibraryPage library;
    private PlayingPage song;
    private Stage stage;
    private Sheet sheet;
    private boolean refused;
    /** The song Android is asking the user about. It outlives this screen, which may be made again before the answer comes. */
    private Bundle asked = new Bundle();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setDecorFitsSystemWindows(false);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        look = new Look(this);
        player = Player.get(this);
        library = new LibraryPage(this, look, player);
        song = new PlayingPage(this, look, player);
        stage = new Stage(this, library, song);
        sheet = new Sheet(look, stage);

        FrameLayout pages = new FrameLayout(this);
        pages.addView(stage);
        pages.addView(sheet);
        pages.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                fit(insets);
                return WindowInsets.CONSUMED;
            }
        });
        setContentView(pages);
        // Android makes the screen again when dark mode comes on, and hands back what was open.
        if (state != null) {
            library.openTab(state.getInt(TAB));
            if (state.getBundle(ASKED) != null) asked = state.getBundle(ASKED);
        }
        boolean songOpen = state != null ? state.getBoolean(Player.SHOW_SONG) : getIntent().getBooleanExtra(Player.SHOW_SONG, false);
        if (songOpen && player.playback().current() != null) stage.show(true, false);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(TAB, library.tab());
        state.putBoolean(Player.SHOW_SONG, stage.isSongOpen());
        state.putBundle(ASKED, asked);
    }

    private void fit(WindowInsets insets) {
        Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        int keyboard = insets.getInsets(WindowInsets.Type.ime()).bottom;
        library.fit(bars.left, bars.top, bars.right, bars.bottom, keyboard);
        song.fit(bars.left, bars.top, bars.right, bars.bottom);
        sheet.fit(Math.max(bars.bottom, keyboard));
    }

    @Override protected void onStart() {
        super.onStart();
        player.listen(this);
        // Permission may have been given or taken away in Settings since the last visit.
        if (player.library() == null) player.read();
        onLibraryChanged();
    }

    @Override protected void onStop() {
        super.onStop();
        player.stopListening(this);
        ticker.removeCallbacks(tick);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra(Player.SHOW_SONG, false) && player.playback().current() != null) openSong();
    }

    @Override public void onBackPressed() {
        if (sheet.isOpen()) sheet.close();
        else if (stage.isSongOpen()) closeSong();
        else if (!library.goBack()) super.onBackPressed();
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            ticker.removeCallbacks(this);
            if (stage.isSongOpen()) song.tick(); else library.tick();
            // While the music is paused nothing on the screen moves, so nothing has to run either.
            if (player.playback().isPlaying() || player.sleepLeft() > 0 || player.library() == null && player.mayRead()) ticker.postDelayed(this, TICK);
        }
    };

    @Override public void onPlayerChanged() {
        if (player.playback().current() == null) stage.show(false, true);
        library.refreshSong();
        song.refresh();
        tick.run();
    }

    @Override public void onLibraryChanged() {
        library.refresh();
        onPlayerChanged();
    }

    // Permission

    boolean isRefused() {
        return refused;
    }

    void askToRead() {
        if (refused) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        } else {
            requestPermissions(new String[] {Player.PERMISSION}, ASK_TO_READ);
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        // Android stops asking after the second refusal, so the button has to lead to Settings instead.
        refused = !player.mayRead() && !shouldShowRequestPermissionRationale(Player.PERMISSION);
        player.read();
        onLibraryChanged();
    }

    // Changing files

    /** Android shows its own question before an app may delete or change a file it didn't make. */
    private void askAndroid(int what, Song song, String name) {
        asked.putLong(ID, song.id);
        asked.putString(KEY, song.key);
        asked.putString(TITLE, song.title);
        asked.putString(NAME, name);
        List<Uri> file = Collections.singletonList(Storage.uri(song.id));
        try {
            PendingIntent question = what == DELETE ? MediaStore.createDeleteRequest(getContentResolver(), file)
                    : MediaStore.createWriteRequest(getContentResolver(), file);
            startIntentSenderForResult(question.getIntentSender(), what, null, 0, 0, 0, Newer.mayOpen());
        } catch (IntentSender.SendIntentException | RuntimeException unavailable) {
            say(getString(what == DELETE ? R.string.cannot_delete : R.string.cannot_rename, song.title));
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK) return;
        String key = asked.getString(KEY);
        String title = asked.getString(TITLE);
        if (request == DELETE) {
            player.deleted(key);
            say(getString(R.string.deleted, title));
        } else if (request == RENAME) {
            player.rename(asked.getLong(ID), key, title, asked.getString(NAME));
        }
    }

    // Pages

    void openSong() {
        song.refresh();
        stage.show(true, true);
    }

    void closeSong() {
        stage.show(false, true);
    }

    private void say(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    // Panels

    /** Options for a song. The playlist is given when the song was held inside one the user can change. */
    void showSongOptions(final Song chosen, final String playlist) {
        Song current = player.playback().current();
        sheet.open(chosen.title, chosen.artist);
        if (current == null || !current.key.equals(chosen.key)) {
            sheet.choice(getString(R.string.play_next), look.ink, new Runnable() {
                @Override public void run() {
                    player.playback().playNext(chosen);
                    say(getString(R.string.plays_next, chosen.title));
                }
            });
        }
        if (!Playlists.FAVOURITES.equals(playlist)) {
            sheet.choice(getString(player.isFavourite(chosen) ? R.string.remove_favourite : R.string.add_favourite), look.ink, new Runnable() {
                @Override public void run() {
                    player.toggleFavourite(chosen);
                }
            });
        }
        sheet.choice(getString(R.string.add), look.ink, new Runnable() {
            @Override public void run() {
                showPlaylists(chosen);
            }
        });
        if (playlist != null) {
            sheet.choice(getString(R.string.remove), look.ink, new Runnable() {
                @Override public void run() {
                    player.removeFrom(playlist, chosen);
                }
            });
        }
        sheet.choice(getString(R.string.go_album), look.ink, new Runnable() {
            @Override public void run() {
                closeSong();
                for (Group album : Library.holding(player.library().albums, chosen.key)) library.showAlbum(album);
            }
        });
        sheet.choice(getString(R.string.go_artist), look.ink, new Runnable() {
            @Override public void run() {
                showArtists(chosen);
            }
        });
        sheet.choice(getString(R.string.rename), look.ink, new Runnable() {
            @Override public void run() {
                showRename(chosen);
            }
        });
        sheet.choice(getString(R.string.delete_song), look.ink, new Runnable() {
            @Override public void run() {
                askAndroid(DELETE, chosen, null);
            }
        });
    }

    private void showRename(final Song chosen) {
        sheet.open(getString(R.string.rename), null);
        final EditText[] field = new EditText[1];
        field[0] = sheet.field(R.string.song_name, R.string.save, new Runnable() {
            @Override public void run() {
                String name = Playlists.clean(field[0].getText().toString());
                if (name.isEmpty()) {
                    say(getString(R.string.name_empty));
                    return;
                }
                sheet.close();
                if (name.equals(chosen.title)) return;
                boolean sameFile = Renamed.file(name, Song.file(chosen.key)).equals(Song.file(chosen.key));
                if (sameFile) player.rename(chosen.id, chosen.key, chosen.title, name); else askAndroid(RENAME, chosen, name);
            }
        });
        field[0].setText(chosen.title);
        field[0].setSelectAllOnFocus(true);
    }

    /** Opens the artist, or asks which one when several sing together. */
    private void showArtists(Song chosen) {
        List<Group> artists = Library.holding(player.library().artists, chosen.key);
        if (artists.size() == 1) showArtist(artists.get(0));
        if (artists.size() < 2) return;
        sheet.open(getString(R.string.go_artist), chosen.title);
        for (final Group artist : artists) {
            sheet.choice(artist.name, look.ink, new Runnable() {
                @Override public void run() {
                    showArtist(artist);
                }
            });
        }
    }

    private void showArtist(Group artist) {
        closeSong();
        library.showArtist(artist);
    }

    private void showPlaylists(final Song chosen) {
        sheet.open(getString(R.string.add), chosen.title);
        for (final String name : player.playlistNames()) {
            sheet.choice(name, look.ink, new Runnable() {
                @Override public void run() {
                    addTo(name, chosen);
                }
            });
        }
        sheet.choice(getString(R.string.new_playlist), look.clayText, new Runnable() {
            @Override public void run() {
                showNewPlaylist(chosen);
            }
        });
    }

    private void addTo(String name, Song chosen) {
        say(getString(player.addTo(name, chosen) ? R.string.added : R.string.already, chosen.title, name));
    }

    /** Asks for a name. When a song is given, it goes straight into the new playlist. */
    void showNewPlaylist(final Song first) {
        sheet.open(getString(R.string.new_playlist), null);
        final EditText[] field = new EditText[1];
        field[0] = sheet.field(R.string.playlist_name, R.string.create, new Runnable() {
            @Override public void run() {
                String name = Playlists.clean(field[0].getText().toString());
                if (name.isEmpty()) {
                    say(getString(R.string.name_empty));
                } else if (!player.createPlaylist(name)) {
                    say(getString(R.string.name_taken));
                } else {
                    sheet.close();
                    if (first != null) addTo(name, first);
                }
            }
        });
    }

    void showPlaylistOptions(final String name) {
        sheet.open(name, null);
        sheet.choice(getString(R.string.delete_playlist), look.ink, new Runnable() {
            @Override public void run() {
                sheet.open(name, getString(R.string.delete_help));
                sheet.choice(getString(R.string.delete), look.clayText, new Runnable() {
                    @Override public void run() {
                        player.deletePlaylist(name);
                    }
                });
                sheet.choice(getString(R.string.keep), look.ink, new Runnable() {
                    @Override public void run() {
                    }
                });
            }
        });
    }

    void showUpNext() {
        List<Song> next = player.playback().upcoming(UP_NEXT);
        sheet.open(getString(R.string.up_next), next.isEmpty() ? getString(R.string.up_next_empty) : null);
        for (int i = 0; i < next.size(); i++) {
            final int place = i;
            sheet.choice(next.get(i).title, look.ink, new Runnable() {
                @Override public void run() {
                    player.playback().jump(place);
                }
            });
        }
    }

    void showSleep() {
        sheet.open(getString(R.string.sleep), getString(R.string.sleep_help));
        int[] names = {R.string.sleep_15, R.string.sleep_30, R.string.sleep_60};
        final int[] minutes = {15, 30, 60};
        for (int i = 0; i < names.length; i++) {
            final int choice = minutes[i];
            sheet.choice(getString(names[i]), look.ink, new Runnable() {
                @Override public void run() {
                    player.sleepIn(choice);
                }
            });
        }
        sheet.choice(getString(R.string.sleep_song), look.ink, new Runnable() {
            @Override public void run() {
                player.sleepAfterSong();
            }
        });
        if (player.sleepLeft() > 0 || player.playback().isSleepAtEnd()) {
            sheet.choice(getString(R.string.sleep_off), look.clayText, new Runnable() {
                @Override public void run() {
                    player.sleepIn(0);
                }
            });
        }
    }
}
