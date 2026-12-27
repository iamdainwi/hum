package in.dainwi.hum;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The songs being played: the list as it was chosen, and the order it is played in. */
final class Queue {
    private final Random random;
    private List<Song> songs = new ArrayList<Song>();
    private List<Integer> order = new ArrayList<Integer>();
    private int at;
    private boolean shuffle;
    private int version;

    Queue(Random random) {
        this.random = random;
    }

    void set(List<Song> chosen, int start) {
        songs = new ArrayList<Song>(chosen);
        at = songs.isEmpty() ? 0 : Math.max(0, Math.min(start, songs.size() - 1));
        order = inOrder(songs.size());
        if (shuffle) mix();
        version++;
    }

    private static List<Integer> inOrder(int size) {
        List<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < size; i++) order.add(i);
        return order;
    }

    /** The current song first, then every other song once in a random order. */
    private void mix() {
        if (songs.isEmpty()) return;
        Integer now = order.get(at);
        order = inOrder(songs.size());
        order.remove(now);
        Collections.shuffle(order, random);
        order.add(0, now);
        at = 0;
    }

    boolean isShuffled() {
        return shuffle;
    }

    void setShuffle(boolean on) {
        if (on == shuffle) return;
        shuffle = on;
        version++;
        if (songs.isEmpty()) return;
        if (on) {
            mix();
        } else {
            at = order.get(at);
            order = inOrder(songs.size());
        }
    }

    int size() {
        return songs.size();
    }

    Song current() {
        return songs.isEmpty() ? null : songs.get(order.get(at));
    }

    /** Moves on and returns the new song, or returns null at the end unless it may go round again. */
    Song next(boolean round) {
        return step(1, round);
    }

    Song previous(boolean round) {
        return step(-1, round);
    }

    private Song step(int by, boolean round) {
        int to = at + by;
        if (songs.isEmpty() || !round && (to < 0 || to >= order.size())) return null;
        at = (to + order.size()) % order.size();
        return current();
    }

    void playNext(Song song) {
        version++;
        if (songs.isEmpty()) {
            songs.add(song);
            order.add(0);
            at = 0;
            return;
        }
        int place = order.get(at) + 1;
        songs.add(place, song);
        for (int i = 0; i < order.size(); i++) if (order.get(i) >= place) order.set(i, order.get(i) + 1);
        order.add(at + 1, place);
    }

    /** The songs after this one, each of them once. When the list goes round, its start follows its end. */
    List<Song> upcoming(int most, boolean round) {
        List<Song> next = new ArrayList<Song>();
        int end = round ? at + order.size() : order.size();
        for (int i = at + 1; i < end && next.size() < most; i++) next.add(songs.get(order.get(i % order.size())));
        return next;
    }

    /** Skips ahead to one of the upcoming songs, counted from zero. */
    void jump(int upcoming) {
        if (!order.isEmpty()) at = (at + 1 + upcoming) % order.size();
    }

    /** Picks up a new read of the phone. Returns true when the current song had to change. */
    boolean refresh(Library library) {
        List<Song> now = new ArrayList<Song>();
        for (Song song : songs) now.add(library.same(song));
        return keep(now);
    }

    /** Replaces the songs and closes the gaps where one is missing. */
    private boolean keep(List<Song> found) {
        boolean lost = !order.isEmpty() && found.get(order.get(at)) == null;
        for (int i = 0; i < songs.size(); i++) {
            if (found.get(i) != null && found.get(i).key.equals(songs.get(i).key)) continue;
            version++;
            break;
        }
        int[] places = new int[found.size()];
        List<Song> kept = new ArrayList<Song>();
        for (int i = 0; i < places.length; i++) {
            places[i] = found.get(i) == null ? -1 : kept.size();
            if (found.get(i) != null) kept.add(found.get(i));
        }
        List<Integer> newOrder = new ArrayList<Integer>();
        int newAt = 0;
        for (int i = 0; i < order.size(); i++) {
            int place = places[order.get(i)];
            if (place < 0) continue;
            if (i < at) newAt++;
            newOrder.add(place);
        }
        songs = kept;
        order = newOrder;
        at = Math.max(0, Math.min(newAt, order.size() - 1));
        return lost;
    }

    /** Shuffle and place on the first line, then a song on each line, then the order they play in. */
    String write() {
        StringBuilder text = new StringBuilder();
        text.append(shuffle ? 1 : 0).append('\t').append(at);
        for (Song song : songs) text.append('\n').append(song.key);
        text.append('\n');
        for (int i = 0; i < order.size(); i++) text.append(i > 0 ? " " : "").append(order.get(i));
        return text.toString();
    }

    /** The song that Next would give, or null when that is this one again. */
    Song following() {
        return songs.size() < 2 ? null : songs.get(order.get((at + 1) % order.size()));
    }

    /** Grows when the list or its order changes, but not while moving along it. The list is long, so it is saved only then. */
    int version() {
        return version;
    }

    int place() {
        return at;
    }

    /** The place is saved apart from the list because it changes with every song. Minus one means the one in the list. */
    void read(String saved, Library library, int savedPlace) {
        try {
            List<String> lines = Arrays.asList(saved.split("\n", -1));
            String[] head = lines.get(0).split("\t");
            List<Song> found = new ArrayList<Song>();
            for (String key : lines.subList(1, lines.size() - 1)) found.add(library.song(key));
            List<Integer> places = new ArrayList<Integer>();
            for (String place : lines.get(lines.size() - 1).split(" ")) places.add(Integer.parseInt(place));
            List<Integer> sorted = new ArrayList<Integer>(places);
            Collections.sort(sorted);
            int place = savedPlace >= 0 && savedPlace < places.size() ? savedPlace : Integer.parseInt(head[1]);
            if (!sorted.equals(inOrder(found.size())) || place < 0 || place >= places.size()) throw new IllegalArgumentException();
            shuffle = head[0].equals("1");
            order = places;
            at = place;
            songs = found;
            keep(found);
        } catch (RuntimeException damaged) {
            songs = new ArrayList<Song>();
            order = new ArrayList<Integer>();
            at = 0;
        }
    }
}
