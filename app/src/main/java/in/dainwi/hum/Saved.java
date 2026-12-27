package in.dainwi.hum;

import android.content.Context;
import android.content.SharedPreferences;

/** What is remembered between visits. Android writes a whole file for every change, so what is long and what changes often are kept apart. */
final class Saved {
    private final SharedPreferences store;
    private final SharedPreferences line;
    private final SharedPreferences place;

    Saved(Context context) {
        store = context.getSharedPreferences("hum", Context.MODE_PRIVATE);
        line = context.getSharedPreferences("queue", Context.MODE_PRIVATE);
        place = context.getSharedPreferences("place", Context.MODE_PRIVATE);
    }

    /** Version 1.0 kept the list in the main file. */
    String queue() {
        return line.getString("list", store.getString("queue", ""));
    }

    void keepQueue(String list) {
        line.edit().putString("list", list).apply();
        if (store.contains("queue")) store.edit().remove("queue").apply();
    }

    /** Where the current song is in the list, or minus one when only the list knows. */
    int place() {
        return place.getInt("place", -1);
    }

    int position() {
        return place.getInt("position", 0);
    }

    void keepPlace(int at, int position) {
        place.edit().putInt("place", at).putInt("position", position).apply();
    }

    int repeat() {
        return store.getInt("repeat", Playback.REPEAT_OFF);
    }

    void keepRepeat(int mode) {
        if (mode != repeat()) store.edit().putInt("repeat", mode).apply();
    }

    Playlists playlists() {
        return Playlists.read(store.getString("playlists", ""));
    }

    void keepPlaylists(Playlists playlists) {
        store.edit().putString("playlists", playlists.write()).apply();
    }

    Renamed names() {
        return Renamed.read(store.getString("names", ""));
    }

    void keepNames(Renamed names) {
        store.edit().putString("names", names.write()).apply();
    }
}
