package in.dainwi.hum;

import java.text.CollationKey;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Named things from A to Z, with search and the letters shown in the margin. */
final class Shelf<T> {
    private static final int NOT_FOUND = 8;

    interface Label<T> {
        String name(T item);

        /** Other names that should also find this item. */
        String[] more(T item);
    }

    private final List<T> items;
    private final List<Name> names = new ArrayList<Name>();
    private final List<Name[]> more = new ArrayList<Name[]>();
    private final List<String> letters = new ArrayList<String>();
    private final List<Integer> firsts = new ArrayList<Integer>();

    /** Names already taken apart can be shared between shelves, because songs share their artists and albums. */
    Shelf(List<T> unsorted, Label<T> label, Map<String, Name> known) {
        // Comparing names letter by letter is slow in an app, so each is turned into a key that sorts by itself.
        Collator order = Collator.getInstance();
        List<Entry<T>> entries = new ArrayList<Entry<T>>(unsorted.size());
        for (T item : unsorted) entries.add(new Entry<T>(item, order.getCollationKey(label.name(item))));
        Collections.sort(entries);
        List<T> sorted = new ArrayList<T>(entries.size());
        for (Entry<T> entry : entries) sorted.add(entry.item);
        items = Collections.unmodifiableList(sorted);
        for (T item : sorted) {
            Name name = known(label.name(item), known);
            String letter = name.letter();
            if (letters.isEmpty() || !letters.get(letters.size() - 1).equals(letter)) {
                letters.add(letter);
                firsts.add(names.size());
            }
            names.add(name);
            String[] others = label.more(item);
            Name[] also = new Name[others.length];
            for (int i = 0; i < others.length; i++) also[i] = known(others[i], known);
            more.add(also);
        }
    }

    static Name known(String label, Map<String, Name> known) {
        Name name = known.get(label);
        if (name == null) known.put(label, name = new Name(label));
        return name;
    }

    private static final class Entry<T> implements Comparable<Entry<T>> {
        final T item;
        final CollationKey key;

        Entry(T item, CollationKey key) {
            this.item = item;
            this.key = key;
        }

        @Override public int compareTo(Entry<T> other) {
            return key.compareTo(other.key);
        }
    }

    List<T> all() {
        return items;
    }

    /** Beginnings beat letters in the middle, and within each the name beats the rest. An empty search returns everything. */
    List<T> search(String query) {
        if (query.trim().isEmpty()) return items;
        String wanted = new Name(query).text;
        List<T> found = new ArrayList<T>();
        if (wanted.isEmpty()) return found;
        int[] ranks = new int[items.size()];
        for (int i = 0; i < ranks.length; i++) {
            ranks[i] = order(names.get(i).rank(wanted), 0);
            for (Name other : more.get(i)) ranks[i] = Math.min(ranks[i], order(other.rank(wanted), 1));
        }
        for (int rank = 0; rank < NOT_FOUND; rank++) {
            for (int i = 0; i < ranks.length; i++) if (ranks[i] == rank) found.add(items.get(i));
        }
        return found;
    }

    /** Beginnings of the name are 0 to 2 and of the rest 3 to 5. The middle of the name is 6 and of the rest 7. */
    private static int order(int rank, int other) {
        if (rank == Name.NO_MATCH) return NOT_FOUND;
        return rank == Name.MIDDLE ? 6 + other : rank + 3 * other;
    }

    /** The letter beside an item, or nothing when the one above has the same letter. */
    String letterAt(int position) {
        int section = sectionAt(position);
        return firsts.get(section) == position ? letters.get(section) : "";
    }

    String[] letters() {
        return letters.toArray(new String[0]);
    }

    int positionOf(int section) {
        if (firsts.isEmpty()) return 0;
        return firsts.get(Math.max(0, Math.min(section, firsts.size() - 1)));
    }

    int sectionAt(int position) {
        int section = 0;
        while (section + 1 < firsts.size() && firsts.get(section + 1) <= position) section++;
        return section;
    }
}
