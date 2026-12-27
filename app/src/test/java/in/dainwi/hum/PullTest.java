package in.dainwi.hum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The page is 800 px tall; a flick is anything over 1000 px a second. */
public class PullTest {
    @Test public void thePageFollowsTheFinger() {
        assertEquals(0.5f, new Pull(false, 800, 1000).openness(-400), 0.001f);
        assertEquals(0f, new Pull(false, 800, 1000).openness(200), 0.001f);
        assertEquals(0.75f, new Pull(true, 800, 1000).openness(200), 0.001f);
    }

    @Test public void aSmallSlowDragSpringsBack() {
        assertFalse(new Pull(false, 800, 1000).endsOpen(-150, -100));
        assertTrue(new Pull(true, 800, 1000).endsOpen(150, 100));
    }

    @Test public void aLongDragOrAFlickMovesThePage() {
        assertTrue(new Pull(false, 800, 1000).endsOpen(-250, 0));
        assertTrue(new Pull(false, 800, 1000).endsOpen(-30, -1500));
        assertFalse(new Pull(true, 800, 1000).endsOpen(250, 0));
        assertFalse(new Pull(true, 800, 1000).endsOpen(30, 1500));
    }
}
