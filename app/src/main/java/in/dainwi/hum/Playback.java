package in.dainwi.hum;

import java.util.List;

/** Decides what plays and when. It knows nothing about Android: a speaker makes the sound and a host asks for permission to. */
final class Playback {
    static final int REPEAT_OFF = 0;
    static final int REPEAT_ALL = 1;
    static final int REPEAT_ONE = 2;

    /** Going back after this long restarts the song instead. */
    private static final int RESTART_AFTER = 3_000;
    /** After this many broken files in a row the music stops. */
    private static final int MOST_FAILURES = 8;

    interface Speaker {
        /** Gets a song ready at this point. It stays silent until play is called. */
        void load(Song song, int startAt);

        /** This song would follow, so it can be made ready in silence. Null when nothing would. */
        void expect(Song song);

        void play();

        void pause();

        void seek(int position);

        int position();
    }

    interface Host {
        /** Answered with soundGranted or soundRefused, now or a little later. */
        void askForSound();

        void giveUpSound();

        void changed();

        void cannotPlay(Song song);
    }

    private final Queue queue;
    private final Speaker speaker;
    private final Host host;

    private int repeat;
    private boolean wanted;
    private boolean sound;
    private boolean interrupted;
    private boolean loaded;
    private boolean sleepAtEnd;
    private int startAt;
    private int failures;

    Playback(Queue queue, Speaker speaker, Host host) {
        this.queue = queue;
        this.speaker = speaker;
        this.host = host;
    }

    // What is happening

    Song current() {
        return queue.current();
    }

    boolean isPlaying() {
        return wanted;
    }

    int position() {
        return loaded ? speaker.position() : startAt;
    }

    int repeat() {
        return repeat;
    }

    boolean isShuffled() {
        return queue.isShuffled();
    }

    boolean isSleepAtEnd() {
        return sleepAtEnd;
    }

    List<Song> upcoming(int most) {
        return queue.upcoming(most, repeat == REPEAT_ALL);
    }

    Song following() {
        return queue.following();
    }

    String write() {
        return queue.write();
    }

    int version() {
        return queue.version();
    }

    int place() {
        return queue.place();
    }

    // What the user asks for

    void playFrom(List<Song> songs, int start) {
        queue.set(songs, start);
        cue(0);
        play();
    }

    void play() {
        if (current() == null) return;
        wanted = true;
        interrupted = false;
        if (sound) start(); else host.askForSound();
        host.changed();
    }

    void pause() {
        wanted = false;
        interrupted = false;
        speaker.pause();
        host.changed();
    }

    void next() {
        failures = 0;
        if (queue.next(true) != null) moveTo();
    }

    void previous() {
        failures = 0;
        if (position() > RESTART_AFTER || queue.previous(repeat == REPEAT_ALL) == null) seek(0);
        else moveTo();
    }

    void jump(int upcoming) {
        queue.jump(upcoming);
        cue(0);
        play();
    }

    void seek(int position) {
        Song song = current();
        if (song == null) return;
        int inside = Math.max(0, Math.min(position, song.duration));
        if (loaded) speaker.seek(inside); else startAt = inside;
        host.changed();
    }

    void playNext(Song song) {
        queue.playNext(song);
        lookAhead();
        host.changed();
    }

    void setShuffle(boolean on) {
        queue.setShuffle(on);
        lookAhead();
        host.changed();
    }

    void setRepeat(int mode) {
        repeat = mode;
        host.changed();
    }

    void setSleepAtEnd(boolean on) {
        sleepAtEnd = on;
        host.changed();
    }

    /** Brings back the last session, paused where it was. */
    void restore(Library library, String saved, int place, int position) {
        queue.read(saved, library, place);
        cue(current() == null ? 0 : position);
        host.changed();
    }

    /** Lets go of the sound and the file, but keeps the place. */
    void rest() {
        int place = position();
        wanted = false;
        sound = false;
        interrupted = false;
        speaker.pause();
        cue(place);
        host.giveUpSound();
        host.changed();
    }

    /** Picks up a new read of the phone. Songs that were deleted leave the queue. */
    void refresh(Library library) {
        if (queue.refresh(library)) {
            if (current() == null) stop(); else moveTo();
        }
        lookAhead();
        host.changed();
    }

    // What the phone reports

    void soundGranted() {
        sound = true;
        if (interrupted) {
            interrupted = false;
            wanted = true;
        }
        if (wanted) start();
        host.changed();
    }

    void soundRefused() {
        sound = false;
        wanted = false;
        host.changed();
    }

    /** Another app needs the sound: a call for a moment, or another player for good. */
    void soundLost(boolean forAMoment) {
        interrupted = forAMoment && (wanted || interrupted);
        wanted = false;
        sound = false;
        speaker.pause();
        if (!forAMoment) host.giveUpSound();
        host.changed();
    }

    /** The song has loaded properly. */
    void ready() {
        failures = 0;
        lookAhead();
    }

    void finished() {
        failures = 0;
        Song next = repeat == REPEAT_ONE ? current() : queue.next(repeat == REPEAT_ALL);
        if (next == null || sleepAtEnd) {
            sleepAtEnd = false;
            stop();
        } else if (repeat == REPEAT_ONE) {
            // The file is still open, so it only has to go back to its start.
            speaker.seek(0);
            if (wanted) speaker.play();
            host.changed();
        } else {
            moveTo();
        }
    }

    void failed() {
        Song broken = current();
        if (broken == null) return;
        host.cannotPlay(broken);
        failures++;
        if (failures >= Math.min(queue.size(), MOST_FAILURES) || queue.next(repeat != REPEAT_OFF) == null) stop();
        else moveTo();
    }

    // How it is done

    /** Gets the next song ready while this one plays, so there is no wait between them. */
    private void lookAhead() {
        if (loaded) speaker.expect(queue.following());
    }

    private void cue(int position) {
        loaded = false;
        startAt = position;
    }

    private void moveTo() {
        cue(0);
        if (wanted) start(); else speaker.pause();
        host.changed();
    }

    private void start() {
        if (!sound) return;
        if (!loaded) {
            loaded = true;
            speaker.load(current(), startAt);
        }
        speaker.play();
    }

    private void stop() {
        wanted = false;
        sound = false;
        speaker.pause();
        cue(0);
        host.giveUpSound();
        host.changed();
    }
}
