package in.dainwi.hum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class PlaylistsTest {
    private final Playlists lists = new Playlists();

    @Test public void favouritesAreAlwaysThereAndToggle() {
        assertFalse(lists.has(Playlists.FAVOURITES, "k"));
        lists.toggle(Playlists.FAVOURITES, "k");
        assertTrue(lists.has(Playlists.FAVOURITES, "k"));
        lists.toggle(Playlists.FAVOURITES, "k");
        assertFalse(lists.has(Playlists.FAVOURITES, "k"));
    }

    @Test public void aPlaylistNeedsANewName() {
        assertTrue(lists.create(" Study "));
        assertFalse(lists.create("study"));
        assertFalse(lists.create("   "));
        assertFalse(lists.create("favourites"));
        assertEquals(Arrays.asList("Study"), lists.names());
    }

    @Test public void aSongIsAddedOnceAndKeepsItsPlace() {
        lists.create("Study");
        assertTrue(lists.add("Study", "one"));
        assertTrue(lists.add("Study", "two"));
        assertFalse(lists.add("Study", "one"));
        assertEquals(Arrays.asList("one", "two"), lists.keys("Study"));
    }

    @Test public void playlistsSurviveBeingSaved() {
        lists.create("Study\tnight\n");
        lists.add("Study night", "Music/a b.mp3");
        lists.toggle(Playlists.FAVOURITES, "Music/हम.mp3");
        Playlists back = Playlists.read(lists.write());
        assertEquals(Arrays.asList("Study night"), back.names());
        assertEquals(Arrays.asList("Music/a b.mp3"), back.keys("Study night"));
        assertTrue(back.has(Playlists.FAVOURITES, "Music/हम.mp3"));
        assertEquals(0, Playlists.read("").names().size());
    }

    @Test public void aDeletedPlaylistIsGone() {
        lists.create("Study");
        lists.delete("Study");
        assertEquals(0, lists.names().size());
        assertEquals(0, lists.keys("Study").size());
    }

    @Test public void aRenamedFileKeepsItsPlaceInEveryPlaylist() {
        lists.create("Study");
        lists.add("Study", "one");
        lists.add("Study", "two");
        lists.toggle(Playlists.FAVOURITES, "one");
        lists.move("one", "uno");
        assertEquals(Arrays.asList("uno", "two"), lists.keys("Study"));
        assertTrue(lists.has(Playlists.FAVOURITES, "uno"));
        assertFalse(lists.has(Playlists.FAVOURITES, "one"));
    }

    @Test public void aDeletedFileLeavesEveryPlaylist() {
        lists.create("Study");
        lists.add("Study", "one");
        lists.add("Study", "two");
        lists.toggle(Playlists.FAVOURITES, "one");
        lists.forget("one");
        assertEquals(Arrays.asList("two"), lists.keys("Study"));
        assertFalse(lists.has(Playlists.FAVOURITES, "one"));
    }
}
