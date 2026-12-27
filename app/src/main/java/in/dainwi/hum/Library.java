package in.dainwi.hum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every song on the phone, also arranged as albums and artists. It never changes; a new read makes a new one. */
final class Library {
    private static final int RECENT = 100;

    final Shelf<Song> songs;
    final Shelf<Group> albums;
    final Shelf<Group> artists;

    private final Map<String, Song> byKey = new HashMap<String, Song>();
    private final Map<Long, Song> byId = new HashMap<Long, Song>();
    private final List<Song> recent;

    Library(List<Song> found) {
        Map<String, Name> known = new HashMap<String, Name>();
        songs = new Shelf<Song>(found, new Shelf.Label<Song>() {
            @Override public String name(Song song) {
                return song.title;
            }

            @Override public String[] more(Song song) {
                return new String[] {song.artist, song.album};
            }
        }, known);
        Map<String, List<String>> bands = new HashMap<String, List<String>>();
        Map<String, List<Song>> albumSongs = new LinkedHashMap<String, List<Song>>();
        Map<String, List<Song>> singerSongs = new LinkedHashMap<String, List<Song>>();
        Map<String, String> singers = new HashMap<String, String>();
        for (Song song : songs.all()) {
            byKey.put(song.key, song);
            byId.put(song.id, song);
            put(albumSongs, song.albumId + " " + Shelf.known(song.album, known).text, song);
            List<String> band = bands.get(song.artist);
            if (band == null) bands.put(song.artist, band = Tidy.singers(song.artist));
            for (String singer : band) {
                String plain = Shelf.known(singer, known).text;
                if (!singers.containsKey(plain)) singers.put(plain, singer);
                put(singerSongs, plain, song);
            }
        }
        albums = new Shelf<Group>(albumGroups(albumSongs, bands, known), new GroupLabel(), known);
        artists = new Shelf<Group>(artistGroups(singerSongs, singers), new GroupLabel(), known);
        List<Song> newest = new ArrayList<Song>(songs.all());
        Collections.sort(newest, new Comparator<Song>() {
            @Override public int compare(Song a, Song b) {
                return Long.compare(b.added, a.added);
            }
        });
        recent = Collections.unmodifiableList(newest.subList(0, Math.min(RECENT, newest.size())));
    }

    private static void put(Map<String, List<Song>> groups, String key, Song song) {
        List<Song> group = groups.get(key);
        if (group == null) {
            group = new ArrayList<Song>();
            groups.put(key, group);
        }
        group.add(song);
    }

    private static List<Group> albumGroups(Map<String, List<Song>> found, Map<String, List<String>> bands, Map<String, Name> known) {
        List<Group> groups = new ArrayList<Group>();
        for (List<Song> songs : found.values()) {
            Collections.sort(songs, new Comparator<Song>() {
                @Override public int compare(Song a, Song b) {
                    return a.track - b.track;
                }
            });
            groups.add(new Group(songs.get(0).album, throughout(songs, bands, known), songs));
        }
        return groups;
    }

    /** Whoever sings on every one of these songs. */
    private static String throughout(List<Song> songs, Map<String, List<String>> bands, Map<String, Name> known) {
        List<String> singers = new ArrayList<String>(bands.get(songs.get(0).artist));
        for (Song song : songs) {
            Set<String> here = new HashSet<String>();
            for (String singer : bands.get(song.artist)) here.add(Shelf.known(singer, known).text);
            for (String singer : new ArrayList<String>(singers)) if (!here.contains(Shelf.known(singer, known).text)) singers.remove(singer);
        }
        return singers.isEmpty() ? "Various artists" : String.join(", ", singers);
    }

    private static List<Group> artistGroups(Map<String, List<Song>> found, Map<String, String> singers) {
        List<Group> groups = new ArrayList<Group>();
        for (Map.Entry<String, List<Song>> singer : found.entrySet()) {
            groups.add(new Group(singers.get(singer.getKey()), Times.songs(singer.getValue().size()), singer.getValue()));
        }
        return groups;
    }

    /** The newest songs first. */
    List<Song> recent() {
        return recent;
    }

    /** The song at this place on the phone, or null when it has been deleted. */
    Song song(String key) {
        return byKey.get(key);
    }

    /** This song in a new read, also when its file has been renamed since, or null when it has been deleted. */
    Song same(Song old) {
        Song kept = byKey.get(old.key);
        if (kept != null) return kept;
        Song renamed = byId.get(old.id);
        return renamed != null && renamed.duration == old.duration ? renamed : null;
    }

    List<Song> find(List<String> keys) {
        List<Song> found = new ArrayList<Song>();
        for (String key : keys) if (byKey.containsKey(key)) found.add(byKey.get(key));
        return found;
    }

    /** The albums or artists that have this song. */
    static List<Group> holding(Shelf<Group> shelf, String key) {
        List<Group> holding = new ArrayList<Group>();
        for (Group group : shelf.all()) {
            for (Song song : group.songs) {
                if (!song.key.equals(key)) continue;
                holding.add(group);
                break;
            }
        }
        return holding;
    }

    private static final class GroupLabel implements Shelf.Label<Group> {
        @Override public String name(Group group) {
            return group.name;
        }

        @Override public String[] more(Group group) {
            return new String[] {group.detail};
        }
    }
}
