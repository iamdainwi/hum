package in.dainwi.hum;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A name reduced to its plain lower-case letters and digits, remembering where each word starts. */
final class Name {
    static final int MIDDLE = 3;
    static final int NO_MATCH = 4;

    final String text;
    private final List<Integer> words = new ArrayList<Integer>();

    Name(String label) {
        String plain = isEnglish(label) ? label : withoutAccents(label);
        StringBuilder kept = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) {
            char c = plain.charAt(i);
            if (!inWord(c)) continue;
            char before = i > 0 ? plain.charAt(i - 1) : ' ';
            char after = i + 1 < plain.length() ? plain.charAt(i + 1) : ' ';
            boolean capital = Character.isUpperCase(c) && (!Character.isUpperCase(before) || Character.isLowerCase(after));
            boolean digitEdge = Character.isDigit(c) != Character.isDigit(before);
            if (!inWord(before) || capital || digitEdge) words.add(kept.length());
            kept.append(c);
        }
        text = kept.toString().toLowerCase(Locale.ROOT);
    }

    /** Most names need no more than this quick look. */
    private static boolean isEnglish(String label) {
        for (int i = 0; i < label.length(); i++) if (label.charAt(i) > 127) return false;
        return true;
    }

    /** Takes letters apart and drops the accents, so "beyonce" finds Beyoncé. */
    private static String withoutAccents(String label) {
        String apart = Normalizer.normalize(label, Normalizer.Form.NFD);
        StringBuilder plain = new StringBuilder(apart.length());
        for (int i = 0; i < apart.length(); i++) {
            char c = apart.charAt(i);
            if (c < 0x300 || c > 0x36F) plain.append(c);
        }
        return plain.toString();
    }

    /** Vowel signs count as part of a word, so names in Hindi and other Indic scripts stay whole. */
    private static boolean inWord(char c) {
        int type = Character.getType(c);
        return Character.isLetterOrDigit(c) || type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK;
    }

    String letter() {
        if (text.isEmpty() || !Character.isLetter(text.charAt(0))) return "#";
        return text.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    /** Zero is best: the name starts with the search, then a later word does, then its initials, then the middle. */
    int rank(String wanted) {
        if (text.startsWith(wanted)) return 0;
        for (int start : words) if (text.startsWith(wanted, start)) return 1;
        if (initials(wanted, 0, 0)) return 2;
        if (wanted.length() > 1 && text.contains(wanted)) return MIDDLE;
        return NO_MATCH;
    }

    /** True when the search strings together the beginnings of the first words: "thh" for Tum Hi Ho. */
    private boolean initials(String wanted, int at, int word) {
        if (at == wanted.length()) return true;
        if (word == words.size()) return false;
        int from = words.get(word);
        int to = word + 1 < words.size() ? words.get(word + 1) : text.length();
        for (int n = 0; from + n < to && at + n < wanted.length(); n++) {
            if (text.charAt(from + n) != wanted.charAt(at + n)) return false;
            if (initials(wanted, at + n + 1, word + 1)) return true;
        }
        return false;
    }
}
