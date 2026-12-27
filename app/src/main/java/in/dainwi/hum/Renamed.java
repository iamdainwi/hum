package in.dainwi.hum;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The names the user gave to songs, by where each file is kept. A change makes a copy, so reading it in the background is safe. */
final class Renamed {
    /** Android allows 255 bytes and may add a number to keep two files apart. */
    private static final int MOST_BYTES = 240;
    private static final String FORBIDDEN = "\\/:*?\"<>|\u007F";

    private final Map<String, String> names;

    private Renamed(Map<String, String> names) {
        this.names = names;
    }

    /** Each line has the place of a file, a tab and its name. */
    static Renamed read(String saved) {
        Map<String, String> names = new HashMap<String, String>();
        for (String line : saved.split("\n")) {
            int tab = line.indexOf('\t');
            if (tab > 0) names.put(line.substring(0, tab), line.substring(tab + 1));
        }
        return new Renamed(names);
    }

    String write() {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, String> name : names.entrySet()) text.append(name.getKey()).append('\t').append(name.getValue()).append('\n');
        return text.toString();
    }

    /** Null when the user hasn't renamed this song. */
    String of(String key) {
        return names.get(key);
    }

    Renamed with(String key, String name) {
        Map<String, String> next = new HashMap<String, String>(names);
        next.put(key, Playlists.clean(name));
        return new Renamed(next);
    }

    Renamed without(String key) {
        Map<String, String> next = new HashMap<String, String>(names);
        next.remove(key);
        return new Renamed(next);
    }

    /** What the file is called after a song gets this name. It keeps its type, such as .mp3. */
    static String file(String name, String old) {
        int dot = old.lastIndexOf('.');
        String type = dot > 0 ? old.substring(dot) : "";
        String wanted = name.trim();
        if (!type.isEmpty() && wanted.toLowerCase(Locale.ROOT).endsWith(type.toLowerCase(Locale.ROOT))) {
            wanted = wanted.substring(0, wanted.length() - type.length());
        }
        StringBuilder allowed = new StringBuilder();
        int room = MOST_BYTES - type.length();
        for (int i = 0; i < wanted.length(); ) {
            int letter = wanted.codePointAt(i);
            i += Character.charCount(letter);
            if (letter < ' ' || FORBIDDEN.indexOf(letter) >= 0) letter = ' ';
            room -= letter < 0x80 ? 1 : letter < 0x800 ? 2 : letter < 0x10000 ? 3 : 4;
            if (room < 0) break;
            // A dot in front would hide the file from every app.
            if (allowed.length() > 0 || letter != '.' && letter != ' ') allowed.appendCodePoint(letter);
        }
        String clean = Playlists.clean(allowed.toString());
        return (clean.isEmpty() ? "Song" : clean) + type;
    }
}
