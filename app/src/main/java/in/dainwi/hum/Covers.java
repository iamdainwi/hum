package in.dainwi.hum;

import android.graphics.Bitmap;
import android.os.Handler;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** Finds covers in the background and keeps the last few, so going back and forth shows them at once. Use it only from the main thread. */
final class Covers {
    private static final int SIZE = 1000;
    /** The last song, this one and the next. */
    private static final int KEPT = 3;

    private final Storage storage;
    private final ExecutorService worker;
    private final Handler handler;
    private final Runnable found;
    private final Set<Long> looking = new HashSet<Long>();
    private final Map<Long, Bitmap> kept = new LinkedHashMap<Long, Bitmap>(8, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Bitmap> eldest) {
            return size() > KEPT;
        }
    };

    Covers(Storage storage, ExecutorService worker, Handler handler, Runnable found) {
        this.storage = storage;
        this.worker = worker;
        this.handler = handler;
        this.found = found;
    }

    /** Covers are the largest things in memory, so they go when the music has ended. */
    void forget() {
        kept.clear();
    }

    /** The song's own cover or a drawn one. Null while it is being looked for; found is called when it is there. */
    Bitmap of(final Song song) {
        Bitmap cover = kept.get(song.id);
        if (cover != null || !looking.add(song.id)) return cover;
        worker.execute(new Runnable() {
            @Override public void run() {
                Bitmap own = storage.cover(song, SIZE);
                final Bitmap cover = own != null ? own : Sleeve.draw(song.id, SIZE);
                handler.post(new Runnable() {
                    @Override public void run() {
                        looking.remove(song.id);
                        kept.put(song.id, cover);
                        found.run();
                    }
                });
            }
        });
        return null;
    }
}
