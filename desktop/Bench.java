package in.dainwi.hum;

import java.util.*;
import sim.*;

/** Measures the player with a large, messy library: reading it, and the work done while music plays. */
public final class Bench {
    static final String[] HINDI = {"आज", "मिलन", "सोना", "सजना", "लाल", "घाघरा", "नथुनिया", "दिलवा", "राजा", "करिया", "मरदा", "पियवा", "कमरिया", "रात", "सावन", "बदरा", "जिया", "मोहे", "रंग", "चुनरी"};
    static final String[] LATIN = {"Tum", "Hi", "Ho", "Kesariya", "Raag", "Yaman", "Dil", "Se", "Kabhi", "Jo", "Main", "Raat", "Saath", "Pyaar", "Ishq", "Mohabbat", "Chand", "Taare", "Safar", "Zindagi"};
    static final String[] SINGERS = {"Pawan Singh", "Khesari Lal Yadav", "Shilpi Raj", "Arijit Singh", "Shreya Ghoshal", "Sonu Nigam", "Alka Yagnik", "Kumar Sanu", "Neha Raj", "Anuv Jain"};
    static String words(Random r, String[] from) { StringBuilder s = new StringBuilder(); for (int i = 0, n = 2 + r.nextInt(4); i < n; i++) s.append(i > 0 ? " " : "").append(from[r.nextInt(from.length)]); return s.toString(); }
    static void fill(int songs) { World.files.clear(); Random r = new Random(5); for (int i = 1; i <= songs; i++) { String one = SINGERS[r.nextInt(10)], h = words(r, HINDI), l = words(r, LATIN), t;
            switch (r.nextInt(6)) { case 0: t = "#Live " + h + " #" + one + " #" + SINGERS[r.nextInt(10)] + " #" + l + "(0)"; break; case 1: t = "#Video | " + h + " | #" + one + " | " + l + " | New Bhojpuri Song 2022(MP3_160K)"; break; case 2: t = l + " (Official Video) 320Kbps"; break; case 3: t = "0" + (1 + r.nextInt(9)) + " - " + l; break; case 4: t = l.replace(' ', '_') + "_(SomeSite.com)"; break; default: t = l; }
            World.File f = new World.File(i, t, r.nextInt(10) < 6 ? "<unknown>" : one + (r.nextInt(3) == 0 ? ", " + SINGERS[r.nextInt(10)] : ""), r.nextInt(2) == 0 ? "Download" : words(r, LATIN), i % 12, 180_000 + r.nextInt(120_000)); f.file = i + " " + t + ".mp3"; World.files.add(f); } }
    static double best(Runnable run, int times) { long best = Long.MAX_VALUE; for (int i = 0; i < times; i++) { long at = System.nanoTime(); run.run(); best = Math.min(best, System.nanoTime() - at); } return best / 1e6; }
    static android.widget.ListView list(android.view.View v) { if (v instanceof android.widget.ListView) return (android.widget.ListView) v; if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) { android.widget.ListView l = list(((android.view.ViewGroup) v).getChildAt(i)); if (l != null) return l; } return null; }

    public static void main(String[] args) throws Exception {
        Sim.res = new java.io.File(args[0]); World.mayRead = true; int songs = 3000; fill(songs);
        Storage storage = new Storage(World.app); long cold = System.nanoTime(); new Library(storage.songs(Renamed.read(""))); cold = System.nanoTime() - cold;
        System.out.printf("reading %d songs: %.0f ms the first time, %.0f ms when warm%n", songs, cold / 1e6, best(() -> new Library(storage.songs(Renamed.read(""))), 25));
        fill(300); World.start(); Player player = Player.get(World.app); List<Song> all = player.library().songs.all(); android.widget.ListView rows = list(Sim.root);
        player.playback().playFrom(all, 10); Sim.pass(3_000);
        rows.made = rows.recycled = 0; android.widget.TextView.sets = 0; World.writes = 0; World.written = 0; long silent = 0;
        player.playback().next(); while (android.media.MediaPlayer.sounding == null) { Sim.pass(1); silent++; } Sim.pass(1_500);
        System.out.printf("next song: silent for %d ms, %d rows filled again, %d bytes saved%n", silent, rows.made + rows.recycled, World.written);
        silent = 0; Sim.pass(170_000); World.File now = android.media.MediaPlayer.sounding.file; while (android.media.MediaPlayer.sounding != null && android.media.MediaPlayer.sounding.file == now) Sim.pass(1); while (android.media.MediaPlayer.sounding == null) { Sim.pass(1); silent++; }
        System.out.printf("one song after another: silent for %d ms%n", silent);
        World.activity.arrive(World.note.tap.intent); Sim.pass(2_000); android.widget.TextView.sets = 0; World.written = 0; rows.made = rows.recycled = 0; Sim.pass(60_000);
        System.out.printf("a minute on the song page: %d labels set, %d rows filled again, %d bytes saved%n", android.widget.TextView.sets, rows.made + rows.recycled, World.written); System.exit(0);
    }
}
