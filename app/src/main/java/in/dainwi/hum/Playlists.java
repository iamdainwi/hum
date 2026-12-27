package in.dainwi.hum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The user's playlists. Each one remembers where its songs are kept on the phone. */
final class Playlists {
    static final String FAVOURITES = "Favourites";

    private final Map<String, List<String>> lists = new LinkedHashMap<String, List<String>>();

    Playlists() {
        lists.put(FAVOURITES, new ArrayList<String>());
    }

    /** The playlists the user made, oldest first. Favourites is always there, so it isn't included. */
    List<String> names() {
        List<String> names = new ArrayList<String>(lists.keySet());
        names.remove(FAVOURITES);
        return names;
    }

    /** Returns false when the name is empty or already used. */
    boolean create(String wanted) {
        String name = clean(wanted);
        if (name.isEmpty()) return false;
        for (String used : lists.keySet()) if (used.equalsIgnoreCase(name)) return false;
        lists.put(name, new ArrayList<String>());
        return true;
    }

    static String clean(String name) {
        return name.replaceAll("\\s+", " ").trim();
    }

    void delete(String name) {
        lists.remove(name);
        if (name.equals(FAVOURITES)) lists.put(name, new ArrayList<String>());
    }

    List<String> keys(String name) {
        return lists.containsKey(name) ? Collections.unmodifiableList(lists.get(name)) : Collections.<String>emptyList();
    }

    boolean has(String name, String key) {
        return keys(name).contains(key);
    }

    /** Returns false when the song is already there. */
    boolean add(String name, String key) {
        if (!lists.containsKey(name) || has(name, key)) return false;
        lists.get(name).add(key);
        return true;
    }

    void remove(String name, String key) {
        if (lists.containsKey(name)) lists.get(name).remove(key);
    }

    /** A renamed file keeps its place in every playlist. */
    void move(String from, String to) {
        for (List<String> keys : lists.values()) if (keys.contains(from)) keys.set(keys.indexOf(from), to);
    }

    /** A deleted file leaves every playlist. */
    void forget(String key) {
        for (List<String> keys : lists.values()) keys.remove(key);
    }

    void toggle(String name, String key) {
        if (!add(name, key)) remove(name, key);
    }

    /** A line starting with > names a playlist. The lines after it, starting with a space, are its songs. */
    String write() {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, List<String>> list : lists.entrySet()) {
            text.append('>').append(list.getKey()).append('\n');
            for (String key : list.getValue()) text.append(' ').append(key).append('\n');
        }
        return text.toString();
    }

    static Playlists read(String saved) {
        Playlists read = new Playlists();
        String name = null;
        for (String line : saved.split("\n")) {
            if (line.startsWith(">")) {
                name = line.substring(1);
                if (!read.lists.containsKey(name)) read.lists.put(name, new ArrayList<String>());
            } else if (line.startsWith(" ") && name != null) {
                read.add(name, line.substring(1));
            }
        }
        return read;
    }
}
