package in.dainwi.hum;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Size;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the songs and covers saved on the phone. It is slow, so it is only used away from the main thread. */
final class Storage {
    static final Uri SONGS = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

    /** Anything shorter is a ringtone, a voice note or a clip. */
    private static final int SHORTEST = 30_000;
    private static final String WANTED = MediaStore.Audio.Media.IS_MUSIC + " != 0 AND " + MediaStore.Audio.Media.DURATION + " >= " + SHORTEST;
    private static final String[] COLUMNS = {
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DISPLAY_NAME};

    private final Context context;
    private final ContentResolver resolver;
    private final Map<String, String> artists = new HashMap<String, String>();
    private final Map<String, String> albums = new HashMap<String, String>();

    Storage(Context context) {
        this.context = context;
        resolver = context.getContentResolver();
    }

    static Uri uri(long song) {
        return ContentUris.withAppendedId(SONGS, song);
    }

    /** Every song on the phone. A name the user chose wins over the one in the file. */
    List<Song> songs(Renamed names) {
        List<Song> songs = new ArrayList<Song>();
        Cursor found = resolver.query(SONGS, COLUMNS, WANTED, null, null);
        if (found == null) return songs;
        try {
            while (found.moveToNext()) {
                String key = found.getString(8) + found.getString(9);
                String chosen = names.of(key);
                songs.add(new Song(found.getLong(0), key, chosen != null ? chosen : Tidy.title(found.getString(1)),
                        artist(found.getString(2)), album(found.getString(3)),
                        found.getLong(4), found.getInt(5), found.getInt(6), found.getLong(7)));
            }
        } finally {
            found.close();
        }
        return songs;
    }

    /** Many songs share an artist or an album, so each is tidied only once. */
    private String artist(String messy) {
        String tidy = artists.get(messy);
        if (tidy == null) artists.put(messy, tidy = Tidy.artist(messy));
        return tidy;
    }

    private String album(String messy) {
        String tidy = albums.get(messy);
        if (tidy == null) albums.put(messy, tidy = Tidy.album(messy));
        return tidy;
    }

    /** Gives a file a new name, once the user has allowed it. Returns where it is now: its old place if Android refused, or null if it is gone. */
    String rename(long song, String key, String name) {
        if (name.equals(Song.file(key))) return key;
        ContentValues change = new ContentValues();
        change.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
        try {
            if (resolver.update(uri(song), change, null, null) == 0) return null;
            // Android adds a number when another file already has this name, so ask what it became.
            Cursor now = resolver.query(uri(song), new String[] {MediaStore.Audio.Media.RELATIVE_PATH, MediaStore.Audio.Media.DISPLAY_NAME}, null, null, null);
            if (now == null) return key;
            try {
                return now.moveToNext() ? now.getString(0) + now.getString(1) : null;
            } finally {
                now.close();
            }
        } catch (RuntimeException refused) {
            return key;
        }
    }

    /** The cover inside the file, or a picture kept beside it, or null. */
    Bitmap cover(Song song, int size) {
        Uri uri = uri(song.id);
        byte[] inside = pictureInside(uri);
        Bitmap cover = inside == null ? null : decode(inside, size);
        if (cover != null) return cover;
        try {
            return resolver.loadThumbnail(uri, new Size(size, size), null);
        } catch (IOException | RuntimeException none) {
            return null;
        }
    }

    private byte[] pictureInside(Uri uri) {
        MediaMetadataRetriever file = new MediaMetadataRetriever();
        try {
            file.setDataSource(context, uri);
            return file.getEmbeddedPicture();
        } catch (RuntimeException unreadable) {
            return null;
        } finally {
            try {
                file.release();
            } catch (Exception alreadyClosed) {
                // Nothing is left to close.
            }
        }
    }

    /** Covers can be huge, so read only as many dots as the screen will show. */
    private static Bitmap decode(byte[] picture, int size) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        int shorter = Math.min(options.outWidth, options.outHeight);
        while (shorter / (options.inSampleSize * 2) >= size) options.inSampleSize *= 2;
        return BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
    }
}
