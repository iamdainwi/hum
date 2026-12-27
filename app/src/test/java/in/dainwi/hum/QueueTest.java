package in.dainwi.hum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class QueueTest {
    private final Song a = LibraryTest.song("A"), b = LibraryTest.song("B"), c = LibraryTest.song("C"), d = LibraryTest.song("D");
    private final Queue queue = new Queue(new Random(7));

    private void fill(int start) {
        queue.set(Arrays.asList(a, b, c, d), start);
    }

    private List<String> rest() {
        return LibraryTest.titles(queue.upcoming(99, false));
    }

    @Test public void itStartsWhereAsked() {
        fill(2);
        assertEquals("C", queue.current().title);
        assertEquals(Arrays.asList("D"), rest());
    }

    @Test public void itMovesForwardAndEnds() {
        fill(2);
        assertEquals("D", queue.next(false).title);
        assertNull(queue.next(false));
        assertEquals("D", queue.current().title);
    }

    @Test public void itCanGoRoundAgain() {
        fill(3);
        assertEquals("A", queue.next(true).title);
        assertEquals("D", queue.previous(true).title);
    }

    @Test public void goingBackStopsAtTheFirstSong() {
        fill(1);
        assertEquals("A", queue.previous(false).title);
        assertNull(queue.previous(false));
    }

    @Test public void shufflePlaysEverySongOnceStartingWithTheCurrentOne() {
        fill(2);
        queue.setShuffle(true);
        List<String> heard = new ArrayList<String>();
        heard.add(queue.current().title);
        for (Song song = queue.next(false); song != null; song = queue.next(false)) heard.add(song.title);
        assertEquals("C", heard.get(0));
        Collections.sort(heard);
        assertEquals(Arrays.asList("A", "B", "C", "D"), heard);
    }

    @Test public void turningShuffleOffReturnsToTheListOrder() {
        fill(0);
        queue.setShuffle(true);
        queue.next(false);
        Song now = queue.current();
        queue.setShuffle(false);
        assertEquals(now, queue.current());
        List<String> all = Arrays.asList("A", "B", "C", "D");
        assertEquals(all.subList(all.indexOf(now.title) + 1, 4), rest());
    }

    @Test public void aNewListRespectsShuffle() {
        queue.setShuffle(true);
        fill(1);
        assertEquals("B", queue.current().title);
        assertEquals(3, rest().size());
    }

    @Test public void playNextJumpsTheLine() {
        fill(0);
        queue.playNext(d);
        assertEquals(Arrays.asList("D", "B", "C", "D"), rest());
    }

    @Test public void playNextSurvivesTurningShuffleOff() {
        fill(0);
        queue.setShuffle(true);
        Song extra = LibraryTest.song("Extra");
        queue.playNext(extra);
        assertEquals("Extra", rest().get(0));
        queue.setShuffle(false);
        assertEquals(Arrays.asList("Extra", "B", "C", "D"), rest());
    }

    @Test public void playNextOnAnEmptyQueueStartsIt() {
        queue.playNext(a);
        assertEquals("A", queue.current().title);
    }

    @Test public void anUpcomingSongCanBeChosen() {
        fill(0);
        queue.jump(1);
        assertEquals("C", queue.current().title);
        assertEquals(Arrays.asList("D"), rest());
    }

    @Test public void whenTheListRepeatsItsStartFollowsItsEnd() {
        fill(2);
        assertEquals(Arrays.asList("D", "A", "B"), LibraryTest.titles(queue.upcoming(99, true)));
        assertEquals(Arrays.asList("D", "A"), LibraryTest.titles(queue.upcoming(2, true)));
        queue.jump(1);
        assertEquals("A", queue.current().title);
    }

    @Test public void nothingFollowsInAnEmptyQueue() {
        assertEquals(0, queue.upcoming(99, true).size());
        queue.jump(0);
        assertNull(queue.current());
    }

    @Test public void itKnowsWhichSongNextWouldGive() {
        fill(2);
        assertEquals("D", queue.following().title);
        queue.next(true);
        assertEquals("A", queue.following().title);
        queue.set(Arrays.asList(a), 0);
        assertNull(queue.following());
        queue.set(Collections.<Song>emptyList(), 0);
        assertNull(queue.following());
    }

    @Test public void aRenamedSongKeepsItsPlace() {
        fill(1);
        Song renamed = new Song(b.id, "Music/Bee.mp3", "Bee", b.artist, b.album, b.albumId, 0, b.duration, b.added);
        assertEquals(false, queue.refresh(new Library(Arrays.asList(a, renamed, c, d))));
        assertEquals("Bee", queue.current().title);
        assertEquals(Arrays.asList("C", "D"), rest());
    }

    @Test public void movingAlongIsNotAChangeOfTheList() {
        fill(0);
        int before = queue.version();
        queue.next(true);
        queue.jump(0);
        queue.previous(true);
        assertEquals(before, queue.version());
        queue.playNext(d);
        assertTrue(queue.version() != before);
        before = queue.version();
        queue.setShuffle(true);
        assertTrue(queue.version() != before);
        before = queue.version();
        queue.refresh(new Library(Arrays.asList(a, b, c, d)));
        assertEquals(before, queue.version());
        queue.refresh(new Library(Arrays.asList(a, b, c)));
        assertTrue(queue.version() != before);
    }

    @Test public void thePlaceCanBeSavedOnItsOwn() {
        fill(0);
        String list = queue.write();
        queue.next(true);
        Queue back = new Queue(new Random());
        back.read(list, new Library(Arrays.asList(a, b, c, d)), queue.place());
        assertEquals("B", back.current().title);
        back.read(list, new Library(Arrays.asList(a, b, c, d)), 99);
        assertEquals("A", back.current().title);
    }

    @Test public void deletedSongsLeaveTheQueue() {
        fill(1);
        queue.refresh(new Library(Arrays.asList(a, b, d)));
        assertEquals("B", queue.current().title);
        assertEquals(Arrays.asList("D"), rest());
    }

    @Test public void ifTheCurrentSongIsDeletedTheNextOneTakesItsPlace() {
        fill(1);
        assertTrue(queue.refresh(new Library(Arrays.asList(a, c, d))));
        assertEquals("C", queue.current().title);
        queue.refresh(new Library(Collections.<Song>emptyList()));
        assertNull(queue.current());
    }

    @Test public void itCanBeSavedAndBroughtBackInTheSameOrder() {
        fill(0);
        queue.setShuffle(true);
        queue.next(false);
        Queue back = new Queue(new Random());
        back.read(queue.write(), new Library(Arrays.asList(a, b, c, d)), -1);
        assertEquals(queue.current().key, back.current().key);
        assertEquals(rest(), LibraryTest.titles(back.upcoming(99, false)));
        assertTrue(back.isShuffled());
        back.setShuffle(false);
        assertEquals(LibraryTest.titles(Arrays.asList(a, b, c, d)).size() - 1 - Arrays.asList("A", "B", "C", "D").indexOf(back.current().title), back.upcoming(99, false).size());
    }

    @Test public void aDamagedSaveIsAnEmptyQueue() {
        queue.read("rubbish\n\n5\tx", new Library(Arrays.asList(a)), -1);
        assertNull(queue.current());
    }
}
