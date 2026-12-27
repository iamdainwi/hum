package in.dainwi.hum;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class LibraryTest {
    private static long ids;

    static Song song(String title, String artist, String album, int track) {
        long id = ++ids;
        return new Song(id, "Music/" + title + ".mp3", title, artist, album, album.hashCode(), track, 200_000, id);
    }

    static Song song(String title) {
        return song(title, "Someone", "Some album", 0);
    }

    static List<String> titles(List<Song> songs) {
        List<String> titles = new ArrayList<String>();
        for (Song song : songs) titles.add(song.title);
        return titles;
    }

    private static List<String> names(List<Group> groups) {
        List<String> names = new ArrayList<String>();
        for (Group group : groups) names.add(group.name + " / " + group.detail);
        return names;
    }

    private final Library library = new Library(Arrays.asList(
            song("Tum Hi Ho", "Arijit Singh", "Aashiqui 2", 1),
            song("Chahun Main Ya Naa", "Arijit Singh, Palak Muchhal", "Aashiqui 2", 2),
            song("Kesariya", "Arijit Singh", "Brahmastra", 1),
            song("Raag Yaman", "Unknown artist", "Download", 0),
            song("bol na halke", "Rahat Fateh Ali Khan", "Jhoom", 4)));

    @Test public void songsRunFromAToZIgnoringCase() {
        assertEquals(Arrays.asList("bol na halke", "Chahun Main Ya Naa", "Kesariya", "Raag Yaman", "Tum Hi Ho"), titles(library.songs.all()));
    }

    @Test public void searchFindsTitlesFirstThenArtistsAndAlbums() {
        assertEquals(Arrays.asList("Kesariya"), titles(library.songs.search("kes")));
        assertEquals(Arrays.asList("Chahun Main Ya Naa", "Kesariya", "Tum Hi Ho"), titles(library.songs.search("arijit")));
        assertEquals(Arrays.asList("Chahun Main Ya Naa", "Tum Hi Ho"), titles(library.songs.search("aashiqui")));
        assertEquals("Raag Yaman", titles(library.songs.search("ra")).get(0));
    }

    @Test public void anArtistWhoseNameStartsWithTheSearchBeatsLettersInsideATitle() {
        Library mixed = new Library(Arrays.asList(song("Baarishein", "Anuv Jain", "x", 0), song("Kesariya", "Arijit Singh", "y", 0), song("Aaraam", "Someone", "z", 0), song("Arz Kiya Hai", "Someone", "z", 0)));
        assertEquals(Arrays.asList("Arz Kiya Hai", "Kesariya", "Aaraam", "Baarishein"), titles(mixed.songs.search("ar")));
    }

    @Test public void initialsAndMissingSpacesStillMatch() {
        assertEquals(Arrays.asList("Tum Hi Ho"), titles(library.songs.search("thh")));
        assertEquals(Arrays.asList("Tum Hi Ho"), titles(library.songs.search("tumhi")));
    }

    @Test public void albumsKeepTheirTrackOrderAndNameTheirArtist() {
        assertEquals(Arrays.asList("Aashiqui 2 / Arijit Singh", "Brahmastra / Arijit Singh", "Download / Unknown artist", "Jhoom / Rahat Fateh Ali Khan"), names(library.albums.all()));
        assertEquals(Arrays.asList("Tum Hi Ho", "Chahun Main Ya Naa"), titles(library.albums.all().get(0).songs));
    }

    @Test public void twoAlbumsWithTheSameNameStayApart() {
        Song a = new Song(901, "a", "A", "X", "Greatest Hits", 1, 1, 1000, 1), b = new Song(902, "b", "B", "Y", "Greatest Hits", 2, 1, 1000, 1);
        assertEquals(2, new Library(Arrays.asList(a, b)).albums.all().size());
    }

    @Test public void artistsAreCountedOnceWhateverTheCapitals() {
        Library mixed = new Library(Arrays.asList(song("A", "Prateek Kuhad", "x", 0), song("B", "prateek kuhad", "y", 0), song("C", "Anuv Jain", "z", 0)));
        assertEquals(Arrays.asList("Anuv Jain / 1 song", "Prateek Kuhad / 2 songs"), names(mixed.artists.all()));
    }

    @Test public void aSongByTwoSingersIsUnderBoth() {
        assertEquals(Arrays.asList("Arijit Singh / 3 songs", "Palak Muchhal / 1 song", "Rahat Fateh Ali Khan / 1 song", "Unknown artist / 1 song"), names(library.artists.all()));
        assertEquals(Arrays.asList("Chahun Main Ya Naa", "Kesariya", "Tum Hi Ho"), titles(library.artists.all().get(0).songs));
    }

    @Test public void anAlbumWithoutOneSingerThroughoutHasVariousArtists() {
        Library film = new Library(Arrays.asList(song("A", "Arijit Singh, Shreya Ghoshal", "Film", 1), song("B", "Shreya Ghoshal", "Film", 2), song("C", "Sonu Nigam", "Other", 1), song("D", "Mohit Chauhan", "Other", 2)));
        assertEquals(Arrays.asList("Film / Shreya Ghoshal", "Other / Various artists"), names(film.albums.all()));
    }

    @Test public void aSongKnowsItsAlbumAndSingersEvenAfterANewRead() {
        assertEquals(Arrays.asList("Aashiqui 2 / Arijit Singh"), names(Library.holding(library.albums, "Music/Chahun Main Ya Naa.mp3")));
        assertEquals(Arrays.asList("Arijit Singh / 3 songs", "Palak Muchhal / 1 song"), names(Library.holding(library.artists, "Music/Chahun Main Ya Naa.mp3")));
    }

    @Test public void aSongWhoseFileWasRenamedIsStillFound() {
        Song before = library.songs.all().get(2);
        Song after = new Song(before.id, "Music/New name.mp3", "New name", before.artist, before.album, before.albumId, 1, before.duration, before.added);
        Library now = new Library(Arrays.asList(after, song("Other")));
        assertEquals("New name", now.same(before).title);
        assertEquals(null, now.same(library.songs.all().get(0)));
    }

    @Test public void theNewestSongsComeFirstInRecentlyAdded() {
        assertEquals("bol na halke", library.recent().get(0).title);
        assertEquals("Tum Hi Ho", library.recent().get(4).title);
    }

    @Test public void savedKeysFindTheirSongsAndSkipDeletedOnes() {
        assertEquals(Arrays.asList("Kesariya", "Tum Hi Ho"), titles(library.find(Arrays.asList("Music/Kesariya.mp3", "Music/Gone.mp3", "Music/Tum Hi Ho.mp3"))));
    }

    @Test public void lettersMarkTheFirstSongOfEachGroup() {
        assertEquals("B", library.songs.letterAt(0));
        assertEquals("C", library.songs.letterAt(1));
        assertEquals("", new Library(Arrays.asList(song("Aa"), song("Ab"))).songs.letterAt(1));
    }

    @Test public void lengthsReadLikeAClock() {
        assertEquals("0:07", Times.clock(7_900));
        assertEquals("3:05", Times.clock(185_000));
        assertEquals("1:02:09", Times.clock(3_729_000));
        assertEquals("0:00", Times.clock(-5));
    }

    @Test public void countsUseTheRightWord() {
        assertEquals("1 song", Times.songs(1));
        assertEquals("214 songs", Times.songs(214));
        assertEquals("No songs", Times.songs(0));
    }
}
