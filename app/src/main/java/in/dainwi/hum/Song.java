package in.dainwi.hum;

/** One audio file. The key is its place on the phone, which stays the same when Android renumbers its files. */
final class Song {
    final long id;
    final String key;
    final String title;
    final String artist;
    final String album;
    final long albumId;
    final int track;
    final int duration;
    final long added;

    Song(long id, String key, String title, String artist, String album, long albumId, int track, int duration, long added) {
        this.id = id;
        this.key = key;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.albumId = albumId;
        this.track = track;
        this.duration = duration;
        this.added = added;
    }

    /** The name of the file at the end of a key. */
    static String file(String key) {
        return key.substring(key.lastIndexOf('/') + 1);
    }
}
