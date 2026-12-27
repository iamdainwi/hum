package in.dainwi.hum;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes the names of downloaded files readable. Anything that isn't clearly clutter is left alone.
 * Patterns are slow on a phone and there may be thousands of songs, so each is tried only when the name has a letter or sign it needs.
 */
final class Tidy {
    private static final String SITE = "(?:www\\.)?[\\p{L}0-9-]{2,}\\.(?:com|in|net|org|info|co|pk|se|mobi|cc|xyz|pro|live|online|guru|vip|im)(?:\\.[a-z]{2})?";
    private static final String RATES = "(?:48|64|70|96|128|160|192|256|320)";
    private static final String RATE = "(?:(?:mp3|m4a|aac|opus)\\s*)?(?:\\d{2,3}\\s?kbps|" + RATES + "k)";
    private static final String GAPS = "-\u2013_|,:";
    private static final String GAP = "[\\s\\-\u2013_|,:]";
    private static final String LABEL = "(?:official|full|lyrical|lyrics?|audio|video|music|song|hd|4k|visuali[sz]er)";

    private static final Pattern FILE_TYPE = pattern("\\.(?:mp3|m4a|aac|wav|flac|ogg|opus|wma)$");
    private static final Pattern COPY = pattern("\\s*\\(\\d\\)$");
    private static final Pattern SITE_IN_BRACKETS = pattern("[(\\[{][^()\\[\\]{}]*(?:" + SITE + "|" + RATE + ")[^()\\[\\]{}]*[)\\]}]");
    private static final Pattern LABEL_IN_BRACKETS = pattern("[(\\[](?:\\s*" + LABEL + ")+\\s*[)\\]]");
    private static final Pattern RATE_ANYWHERE = pattern("\\b" + RATE + "\\b");
    private static final Pattern RATE_IN_FRONT = pattern("^" + RATES + "\\s*-\\s*");
    private static final Pattern RATE_BEFORE_SITE = pattern("\\s+" + RATES + "(?=\\s*[(\\[{][^()\\[\\]{}]*" + SITE + ")");
    private static final Pattern SITE_IN_FRONT = pattern("^\\s*" + SITE + "(?:" + GAP + "+|$)");
    private static final Pattern SITE_AT_END = pattern(GAP + "+" + SITE + "\\s*$");
    private static final Pattern TRACK_NUMBER = pattern("^(?:\\d{1,2}\\s+-\\s+|\\d{1,3}[.)]\\s+)(?=\\S)");
    private static final Pattern TAG_IN_FRONT = pattern("^\\s*#(?:" + LABEL + "|live)(?:\\s+" + LABEL + ")*\\b" + GAP + "*");
    private static final Pattern LABEL_IN_FRONT = pattern("^\\s*(?:(?:" + LABEL + "\\s+)*(?:lyrical|lyrics?|audio|video)\\s*:|(?:" + LABEL + "\\s+)+" + LABEL + "\\s*(?::|\\s-\\s))\\s*(?=\\S)");
    private static final Pattern TAGS_AT_END = pattern("\\s+#(?=\\p{L}).*$");
    private static final Pattern ONLY_LABELS = pattern("(?:" + GAP + "*#?(?:" + LABEL + "|live|new|latest|superhit|hit|songs|videos|bhojpuri|hindi|punjabi|haryanvi|20\\d\\d)\\b)+" + GAP + "*");
    private static final Pattern BETWEEN_SINGERS = pattern("\\s*(?:;|,(?!\\s*the\\b)|[(\\[]?\\b(?:feat|ft|featuring)\\b\\.?)\\s*");
    private static final Pattern AND = pattern("\\s+&\\s+");

    private static Pattern pattern(String text) {
        return Pattern.compile(text, Pattern.CASE_INSENSITIVE);
    }

    static String title(String messy) {
        if (messy == null || messy.trim().isEmpty()) return "Untitled";
        String name = messy.trim().replace('_', ' ');
        if (has(name, ".")) name = without(FILE_TYPE, name);
        if (has(name, "([{")) {
            name = without(COPY, name);
            name = without(LABEL_IN_BRACKETS, without(SITE_IN_BRACKETS, without(RATE_BEFORE_SITE, name)));
        }
        if (has(name, "kK") && has(name, "0123456789")) {
            Matcher rate = RATE_ANYWHERE.matcher(name);
            if (rate.find()) name = without(RATE_IN_FRONT, rate.replaceAll(" ").trim());
        }
        if (has(name, ".")) name = without(SITE_AT_END, without(SITE_IN_FRONT, name)).trim();
        if (has(name, "#|\uFF5C:-")) name = named(name);
        name = edges(name);
        if (!name.isEmpty() && Character.isDigit(name.charAt(0))) name = edges(without(TRACK_NUMBER, name));
        return name.isEmpty() ? messy.trim() : name;
    }

    /** Video titles often read "label | name | singers", with hashtags in front of the name or after it. */
    private static String named(String name) {
        String tagged = null;
        for (String part : name.replace('\uFF5C', '|').split("\\|")) {
            String text = has(part, "#") ? without(TAG_IN_FRONT, part) : part;
            if (has(text, ":-")) text = without(LABEL_IN_FRONT, text);
            text = edges(text);
            if (text.length() < 2 || ONLY_LABELS.matcher(text).matches()) continue;
            if (text.charAt(0) != '#') return has(text, "#") ? without(TAGS_AT_END, text) : text;
            if (tagged == null) tagged = text;
        }
        return tagged == null ? name : tagged;
    }

    static String artist(String messy) {
        return known(messy, "Unknown artist");
    }

    static String album(String messy) {
        return known(messy, "Unknown album");
    }

    private static String known(String messy, String unknown) {
        if (messy == null || messy.trim().equalsIgnoreCase("<unknown>") || messy.trim().equalsIgnoreCase(unknown)) return unknown;
        String name = messy;
        if (has(name, "([{")) name = without(SITE_IN_BRACKETS, name);
        if (has(name, ".")) name = without(SITE_AT_END, without(SITE_IN_FRONT, name));
        name = edges(name);
        return name.isEmpty() ? unknown : name;
    }

    /** The people in a list such as "Arijit Singh, Palak Muchhal" or "Badshah ft. Aastha Gill". */
    static List<String> singers(String artist) {
        List<String> singers = new ArrayList<String>();
        String small = artist.toLowerCase(Locale.ROOT);
        if (has(artist, ",;") || small.contains("ft") || small.contains("feat")) {
            // "A, B & C" is a list. "Vishal & Shekhar" is a name.
            String list = has(artist, ",") && has(artist, "&") ? AND.matcher(artist).replaceAll("; ") : artist;
            for (String part : BETWEEN_SINGERS.split(list)) {
                String name = (has(part, "([") ? part : part.replace(")", "").replace("]", "")).trim();
                if (!name.isEmpty() && !singers.contains(name)) singers.add(name);
            }
        }
        if (singers.isEmpty()) singers.add(artist);
        return singers;
    }

    private static boolean has(String name, String signs) {
        for (int i = 0; i < name.length(); i++) if (signs.indexOf(name.charAt(i)) >= 0) return true;
        return false;
    }

    private static String without(Pattern clutter, String name) {
        return clutter.matcher(name).replaceAll("");
    }

    /** Takes gaps off both ends and leaves single spaces inside. */
    private static String edges(String name) {
        StringBuilder tidy = new StringBuilder(name.length());
        int end = name.length();
        while (end > 0 && isGap(name.charAt(end - 1))) end--;
        for (int i = 0; i < end; i++) {
            char c = name.charAt(i);
            if (tidy.length() == 0 && isGap(c)) continue;
            if (!isSpace(c)) tidy.append(c);
            else if (tidy.charAt(tidy.length() - 1) != ' ') tidy.append(' ');
        }
        return tidy.toString();
    }

    private static boolean isGap(char c) {
        return isSpace(c) || GAPS.indexOf(c) >= 0;
    }

    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }
}
