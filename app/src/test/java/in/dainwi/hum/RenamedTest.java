package in.dainwi.hum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class RenamedTest {
    private final Renamed names = Renamed.read("").with("Music/a.mp3", "Meri Galti");

    @Test public void aNameBelongsToItsFile() {
        assertEquals("Meri Galti", names.of("Music/a.mp3"));
        assertNull(names.of("Music/b.mp3"));
        assertNull(names.without("Music/a.mp3").of("Music/a.mp3"));
    }

    @Test public void namesSurviveBeingSaved() {
        Renamed back = Renamed.read(names.with("Music/हम.mp3", "हम\tदो\n").write());
        assertEquals("Meri Galti", back.of("Music/a.mp3"));
        assertEquals("हम दो", back.of("Music/हम.mp3"));
        assertNull(Renamed.read("rubbish").of("rubbish"));
    }

    @Test public void aChangeMakesACopySoAReaderElsewhereIsSafe() {
        names.with("Music/b.mp3", "B");
        names.without("Music/a.mp3");
        assertNull(names.of("Music/b.mp3"));
        assertEquals("Meri Galti", names.of("Music/a.mp3"));
    }

    @Test public void aFileKeepsItsType() {
        assertEquals("Meri Galti.mp3", Renamed.file("Meri Galti", "#Live abc(0).mp3"));
        assertEquals("Meri Galti.mp3", Renamed.file("Meri Galti.mp3", "x.mp3"));
        assertEquals("Vol. 2.m4a", Renamed.file("Vol. 2", "a.b.m4a"));
        assertEquals("No type", Renamed.file("No type", "abc"));
    }

    @Test public void aFileNameLeavesOutWhatAndroidForbids() {
        assertEquals("AC DC Live.mp3", Renamed.file(" AC/DC: Live? ", "x.mp3"));
        assertEquals("a dot in front would hide the file", "hidden.mp3", Renamed.file("..hidden", "x.mp3"));
        assertEquals("Song.mp3", Renamed.file("???", "x.mp3"));
    }

    @Test public void aLongNameIsCutBetweenLetters() {
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 200; i++) longName.append("राह 🎵 ");
        String file = Renamed.file(longName.toString(), "x.mp3");
        assertTrue(file.getBytes(StandardCharsets.UTF_8).length <= 240);
        assertTrue(file.endsWith(".mp3"));
        assertEquals(file, new String(file.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
    }
}
