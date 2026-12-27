package in.dainwi.hum;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TidyTest {
    private static void title(String wanted, String messy) {
        assertEquals(wanted, Tidy.title(messy));
    }

    @Test public void websiteNamesAreRemoved() {
        title("Kesariya", "Kesariya(SomeSite.com.se)");
        title("Lover", "[DJSite.Com] Lover");
        title("Raag Yaman", "Raag Yaman - www.songsite.pk");
        title("Tum Hi Ho", "Tum Hi Ho - SongSite.in");
    }

    @Test public void soundQualityIsRemoved() {
        title("Tum Hi Ho", "Tum Hi Ho 320Kbps");
        title("Kesariya - Brahmastra", "128-Kesariya - Brahmastra 128 Kbps");
        title("Lover", "Lover (320 kbps)");
    }

    @Test public void theMarksThatVideoDownloadersAddAreRemoved() {
        title("Kesariya", "Kesariya(MP3_160K)");
        title("Kesariya", "Kesariya (M4A_128K).m4a");
        title("Kesariya", "Kesariya (256k)");
        title("Kesariya - Brahmastra", "Kesariya - Brahmastra | Pritam | Arijit Singh(MP3_320K).mp3");
        title("Heeriye", "Heeriye_320(SomeSite.com.se)");
        title("Million (100K)", "Million (100K)");
    }

    @Test public void aLabelInFrontIsNotTheName() {
        title("सावन की पहली बारिश", "#Live सावन की पहली बारिश #First Singer #Second Singer #Sawan Ki Pehli Barish(0)");
        title("लाल घाघरा", "#Video | लाल घाघरा | #Pawan Singh, #Shilpi Raj | Lal Ghaghra | Bhojpuri Song 2022");
        title("करिया मरदा", "#VIDEO - करिया मरदा - #Khesari Lal Yadav");
        title("नथुनिया", "HD VIDEO || नथुनिया || #Khesari Lal Yadav, #Priyanka Singh");
        title("राजा जी", "#Full_Song - राजा जी");
        title("कमरिया", "New Bhojpuri Song 2023 | #Khesari Lal Yadav | कमरिया");
        title("Tum Hi Ho", "Full Video: Tum Hi Ho | Aashiqui 2");
        title("Khairiyat", "LYRICAL: Khairiyat | Chhichhore | Arijit Singh");
        title("Kabira", "Full Song - Kabira");
    }

    @Test public void theCountAddedToACopyIsRemoved() {
        title("Kasoor", "Kasoor(0)");
        title("Kasoor", "Kasoor (1).mp3");
        title("Kasoor", "Kasoor(MP3_160K)(1)");
    }

    @Test public void ifEveryPartIsALabelOneIsKept() {
        title("#Video | Full Song", "#Video | Full Song");
        title("#Khesari Lal Yadav", "#Video | #Khesari Lal Yadav");
    }

    @Test public void videoLabelsAreRemoved() {
        title("Shape of You", "Shape of You (Official Music Video)");
        title("Naina", "Naina [Official Audio]");
        title("Naina", "Naina (Full Video Song)");
        title("Naina", "Naina (Lyrics)");
    }

    @Test public void theCastListAfterABarIsRemoved() {
        title("Kesariya - Brahmastra", "Kesariya - Brahmastra | Ranbir Kapoor | Pritam | Arijit Singh");
    }

    @Test public void fileNamesBecomeReadable() {
        title("Tum Hi Ho", "Tum_Hi_Ho.mp3");
        title("Kesariya", "01 - Kesariya");
        title("Kesariya", "07. Kesariya");
    }

    @Test public void realNamesAreLeftAlone() {
        for (String name : new String[] {"24K Magic", "7 Rings", "99 Problems", "128", "Stay (With Me)", "S.O.S", "will.i.am",
                "Mr. Brightside", "केसरिया", "1-800-273-8255", "Raag Bhairav (Alap)", "22", "3:16 AM", "Video Games", "#9 Dream", "#Selfie", "Live Forever", "Audio",
                "Video Killed the Radio Star", "Song 2", "Track #1", "Dil Se.. (Reprise)", "Music: Response", "New Song", "Live - Acoustic"}) title(name, name);
    }

    @Test public void aNameThatIsAllMessIsKept() {
        title("320 Kbps", "320 Kbps");
        title("Untitled", "  ");
        title("Untitled", null);
    }

    @Test public void aListOfSingersIsTakenApart() {
        singers("Arijit Singh, Palak Muchhal", "Arijit Singh", "Palak Muchhal");
        singers("Sonu Nigam; Alka Yagnik;Sonu Nigam", "Sonu Nigam", "Alka Yagnik");
        singers("Drake (feat. Rihanna)", "Drake", "Rihanna");
        singers("Badshah ft. Aastha Gill", "Badshah", "Aastha Gill");
        singers("Pritam, Arijit Singh & Amitabh Bhattacharya", "Pritam", "Arijit Singh", "Amitabh Bhattacharya");
    }

    @Test public void oneNameIsNotTakenApart() {
        for (String name : new String[] {"Arijit Singh", "Tyler, The Creator", "Vishal & Shekhar", "Daft Punk", "AC/DC", "Ye (Kanye West)", "Unknown artist", ","}) singers(name, name);
    }

    private static void singers(String messy, String... wanted) {
        assertEquals(java.util.Arrays.asList(wanted), Tidy.singers(messy));
    }

    @Test public void aMissingArtistIsSaidPlainly() {
        assertEquals("Unknown artist", Tidy.artist("<unknown>"));
        assertEquals("Unknown artist", Tidy.artist(null));
        assertEquals("Unknown artist", Tidy.artist("SomeSite.com"));
        assertEquals("Arijit Singh", Tidy.artist("Arijit Singh - SomeSite.Com"));
    }
}
