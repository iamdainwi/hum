package in.dainwi.hum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class PlaybackTest {
    private final Song a = LibraryTest.song("A"), b = LibraryTest.song("B"), c = LibraryTest.song("C");
    private final List<String> heard = new ArrayList<String>();
    private boolean grant = true;
    private boolean sounding;
    private int at;
    private String ahead = "nothing yet";

    private final Playback.Speaker speaker = new Playback.Speaker() {
        @Override public void load(Song song, int startAt) { heard.add("load " + song.title + (startAt > 0 ? "@" + startAt : "")); at = startAt; sounding = false; }
        @Override public void expect(Song song) { ahead = song == null ? "nothing" : song.title; }
        @Override public void play() { sounding = true; }
        @Override public void pause() { sounding = false; }
        @Override public void seek(int position) { at = position; }
        @Override public int position() { return at; }
    };
    private final Playback.Host host = new Playback.Host() {
        @Override public void askForSound() { if (grant) playback.soundGranted(); else playback.soundRefused(); }
        @Override public void giveUpSound() { heard.add("quiet"); }
        @Override public void changed() { }
        @Override public void cannotPlay(Song song) { heard.add("broken " + song.title); }
    };
    private final Playback playback = new Playback(new Queue(new Random(1)), speaker, host);

    private void start() {
        playback.playFrom(Arrays.asList(a, b, c), 0);
        heard.clear();
    }

    private String now() {
        return playback.current().title + (playback.isPlaying() ? " playing" : " paused");
    }

    @Test public void theNextSongIsMadeReadyOnceThisOnePlays() {
        start();
        assertEquals("nothing yet", ahead);
        playback.ready();
        assertEquals("B", ahead);
        playback.playNext(c);
        assertEquals("C", ahead);
        playback.next();
        playback.ready();
        assertEquals("B", ahead);
        playback.refresh(new Library(Arrays.asList(a, c)));
        assertEquals("C", ahead);
    }

    @Test public void nothingIsMadeReadyWhileNothingIsOpenOrNothingFollows() {
        playback.playNext(b);
        assertEquals("nothing yet", ahead);
        playback.playFrom(Arrays.asList(a), 0);
        playback.ready();
        assertEquals("nothing", ahead);
    }

    @Test public void upNextGoesRoundOnlyWhenTheListRepeats() {
        playback.playFrom(Arrays.asList(a, b, c), 2);
        assertEquals(0, playback.upcoming(9).size());
        playback.setRepeat(Playback.REPEAT_ALL);
        assertEquals(Arrays.asList("A", "B"), LibraryTest.titles(playback.upcoming(9)));
        playback.jump(0);
        assertEquals("A playing", now());
    }

    @Test public void choosingASongPlaysIt() {
        playback.playFrom(Arrays.asList(a, b, c), 1);
        assertEquals(Arrays.asList("load B"), heard);
        assertTrue(sounding);
        assertEquals("B playing", now());
    }

    @Test public void nothingPlaysDuringAPhoneCall() {
        grant = false;
        playback.playFrom(Arrays.asList(a), 0);
        assertFalse(sounding);
        assertEquals("A paused", now());
    }

    @Test public void theNextSongFollows() {
        start();
        playback.finished();
        assertEquals("B playing", now());
        assertTrue(sounding);
    }

    @Test public void theMusicStopsAfterTheLastSong() {
        start();
        playback.next();
        playback.next();
        playback.finished();
        assertEquals("C paused", now());
        assertFalse(sounding);
        assertTrue(heard.contains("quiet"));
        playback.play();
        assertTrue(sounding);
    }

    @Test public void repeatAllGoesRound() {
        start();
        playback.setRepeat(Playback.REPEAT_ALL);
        playback.next();
        playback.next();
        playback.finished();
        assertEquals("A playing", now());
    }

    @Test public void repeatOneRepeatsUntilTheUserMovesOn() {
        start();
        playback.setRepeat(Playback.REPEAT_ONE);
        at = 200_000;
        sounding = false;
        playback.finished();
        assertEquals("A playing", now());
        assertEquals("the file is still open, so it only goes back", 0, heard.size());
        assertEquals(0, at);
        assertTrue(sounding);
        playback.next();
        assertEquals("B playing", now());
    }

    @Test public void nextOnTheLastSongGoesToTheFirstAndStaysPausedIfPaused() {
        start();
        playback.next();
        playback.next();
        playback.pause();
        playback.next();
        assertEquals("A paused", now());
        assertFalse(sounding);
    }

    @Test public void backRestartsASongThatHasBeenPlayingAWhile() {
        start();
        playback.next();
        at = 9_000;
        playback.previous();
        assertEquals("B playing", now());
        assertEquals(0, at);
        at = 2_000;
        playback.previous();
        assertEquals("A playing", now());
    }

    @Test public void aShortInterruptionPausesAndComesBack() {
        start();
        playback.soundLost(true);
        assertFalse(sounding);
        playback.soundGranted();
        assertTrue(sounding);
    }

    @Test public void musicPausedByHandDuringAnInterruptionStaysPaused() {
        start();
        playback.soundLost(true);
        playback.pause();
        playback.soundGranted();
        assertFalse(sounding);
        assertEquals("A paused", now());
    }

    @Test public void anotherPlayerTakingOverIsFinal() {
        start();
        playback.soundLost(false);
        assertEquals("A paused", now());
        playback.play();
        assertTrue(sounding);
    }

    @Test public void aBrokenFileIsSkippedWithAMessage() {
        start();
        playback.failed();
        assertEquals("B playing", now());
        assertEquals(Arrays.asList("broken A", "load B"), heard);
    }

    @Test public void aListOfBrokenFilesDoesNotLoopForever() {
        start();
        playback.setRepeat(Playback.REPEAT_ALL);
        int tries = 0;
        while (playback.isPlaying() && tries++ < 50) playback.failed();
        assertEquals(3, tries);
        assertFalse(sounding);
    }

    @Test public void oneGoodSongForgivesEarlierBrokenOnes() {
        start();
        playback.setRepeat(Playback.REPEAT_ALL);
        for (int i = 0; i < 10; i++) {
            playback.failed();
            playback.finished();
        }
        assertTrue(playback.isPlaying());
    }

    @Test public void aSongThatStartsForgivesEarlierBrokenOnes() {
        start();
        playback.setRepeat(Playback.REPEAT_ALL);
        for (int i = 0; i < 10; i++) {
            playback.failed();
            playback.ready();
        }
        assertTrue(playback.isPlaying());
    }

    @Test public void theSleepTimerCanWaitForTheSongToEnd() {
        start();
        playback.setSleepAtEnd(true);
        playback.finished();
        assertEquals("B paused", now());
        assertFalse(sounding);
        assertFalse(playback.isSleepAtEnd());
    }

    @Test public void seekingStaysInsideTheSong() {
        start();
        playback.seek(-5);
        assertEquals(0, at);
        playback.seek(999_999_999);
        assertEquals(a.duration, at);
    }

    @Test public void aRestoredSongWaitsAndThenContinuesWhereItWas() {
        playback.restore(new Library(Arrays.asList(a, b, c)), "0\t1\n" + a.key + "\n" + b.key + "\n" + c.key + "\n0 1 2", -1, 42_000);
        assertEquals("B paused", now());
        assertEquals(42_000, playback.position());
        assertEquals(0, heard.size());
        playback.play();
        assertEquals(Arrays.asList("load B@42000"), heard);
        assertTrue(sounding);
    }

    @Test public void afterARestTheSongLoadsAgainWhereItWas() {
        start();
        at = 55_000;
        playback.rest();
        assertEquals("A paused", now());
        assertFalse(sounding);
        assertEquals(55_000, playback.position());
        heard.clear();
        playback.play();
        assertEquals(Arrays.asList("load A@55000"), heard);
        assertTrue(sounding);
    }

    @Test public void theLastDeletedSongEndsTheMusic() {
        start();
        playback.refresh(new Library(new ArrayList<Song>()));
        assertFalse(playback.isPlaying());
        assertFalse(sounding);
        assertEquals(null, playback.current());
    }

    @Test public void deletingAnotherSongDoesNotDisturbThisOne() {
        start();
        playback.refresh(new Library(Arrays.asList(a, c)));
        assertEquals(0, heard.size());
        assertTrue(sounding);
        playback.finished();
        assertEquals("C playing", now());
    }
}
