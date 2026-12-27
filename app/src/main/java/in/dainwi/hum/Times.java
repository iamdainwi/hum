package in.dainwi.hum;

/** Lengths and counts in words people read. */
final class Times {
    static String clock(int milliseconds) {
        int seconds = Math.max(0, milliseconds) / 1000;
        int hours = seconds / 3600;
        String minutes = String.valueOf(seconds / 60 % 60);
        if (hours > 0 && minutes.length() < 2) minutes = "0" + minutes;
        return (hours > 0 ? hours + ":" : "") + minutes + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    static String songs(int count) {
        return count == 0 ? "No songs" : count == 1 ? "1 song" : count + " songs";
    }
}
