import android.view.View;
import sim.*;

/** Draws the player's screens at the size of a Moto Edge 50 Neo, with small icons and slightly large text. */
public final class Pictures {
    static String out;
    static void shot(String name) throws Exception { Sim.shot(out + "/" + name + ".png", Sim.night ? 0x262624 : 0xFAF9F5); }
    static void start(boolean night) { Scenarios.fresh(); Sim.density = 2.375f; Sim.fontScale = 1.15f; Sim.statusBar = 95; Sim.navBar = 57; Sim.night = night; World.files.clear();
        Scenarios.file("Raag Yaman", "Hariprasad Chaurasia", "Evening Ragas", 1, 1810); Scenarios.file("Raag Bhairavi", "Ravi Shankar", "Morning Ragas", 2, 1320); Scenarios.file("Kesariya", "Arijit Singh", "Brahmastra", 1, 268).cover = Scenarios.cover(0x2A6F97); Scenarios.file("Tum Hi Ho", "Arijit Singh", "Aashiqui 2", 1, 262); Scenarios.file("Chahun Main Ya Naa", "Arijit Singh, Palak Muchhal", "Aashiqui 2", 2, 304); Scenarios.file("cold/mess", "Prateek Kuhad", "cold/mess", 1, 278); Scenarios.file("Kasoor", "Prateek Kuhad", "Kasoor", 1, 197); Scenarios.file("Baarishein", "Anuv Jain", "Baarishein", 1, 207); Scenarios.file("Alag Aasmaan", "Anuv Jain", "Alag Aasmaan", 1, 214); Scenarios.file("Iktara", "Amit Trivedi", "Wake Up Sid", 3, 254); Scenarios.file("Khairiyat", "Arijit Singh", "Chhichhore", 1, 280); Scenarios.file("Mitwa", "Shankar Mahadevan", "Kabhi Alvida Naa Kehna", 2, 372); Scenarios.file("Phir Se Ud Chala", "Mohit Chauhan", "Rockstar", 1, 271); Scenarios.file("Agar Tum Saath Ho", "Alka Yagnik, Arijit Singh", "Tamasha", 4, 341); World.start(); }
    public static void main(String[] args) throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { e.printStackTrace(); System.exit(1); });
        Sim.res = new java.io.File(args[0]); out = args[1]; new java.io.File(out).mkdirs();
        for (boolean night : new boolean[] {false, true}) { String n = night ? "dark-" : "light-";
            start(night); Scenarios.tap("Kasoor"); Sim.pass(74_000); shot(n + "songs");
            Scenarios.openPage(); shot(n + "drawn"); Scenarios.press("More options"); shot(n + "page-options"); Scenarios.tap("Rename"); shot(n + "rename"); World.activity.pressBack(); Scenarios.press("Next"); Sim.pass(101_000); Scenarios.tap("Favourite"); Scenarios.press("Shuffle is off"); Scenarios.press("Repeat is off"); shot(n + "cover");
            Scenarios.tap("Sleep"); shot(n + "sleep"); Scenarios.tap("30 minutes"); Scenarios.tap("Up next"); shot(n + "upnext"); World.activity.pressBack(); World.activity.pressBack();
            Scenarios.tap("Albums"); shot(n + "albums"); Scenarios.tap("Aashiqui 2"); shot(n + "album"); World.activity.pressBack(); Scenarios.tap("Playlists"); shot(n + "playlists"); Scenarios.tap("New playlist"); shot(n + "newlist"); World.activity.pressBack(); Scenarios.tap("Songs"); Scenarios.hold("Khairiyat"); shot(n + "options"); World.activity.pressBack(); Scenarios.type("Search your music", "ar"); shot(n + "search"); }
        start(true); World.die(); Scenarios.file("#Live सावन की पहली बारिश #First Singer #Second Singer #Sawan Ki Pehli Barish(0)", "<unknown>", "Download", 0, 264); World.start(); Sim.swipe(400, 2000, 400, 900, 200); Scenarios.tap("सावन की पहली बारिश"); Scenarios.openPage(); Sim.pass(41_000); shot("dark-hindi");
        start(true); Scenarios.tap("Agar Tum Saath Ho"); Scenarios.openPage(); for (int i = 1; i <= 8; i++) { shot("sleeve-" + i); Scenarios.press("Next"); Sim.settle(); }
        start(false); World.die(); Scenarios.file("Yeh Ek Bahut Hi Lamba Gaane Ka Naam Hai Jo Kabhi Khatam Nahi Hota Aur Chalta Hi Rehta Hai", "Someone", "Album", 1, 400); World.start(); Sim.swipe(400, 2000, 400, 900, 200); Scenarios.tap("Yeh Ek Bahut Hi Lamba Gaane Ka Naam Hai Jo Kabhi Khatam Nahi Hota Aur Chalta Hi Rehta Hai"); Scenarios.openPage(); Sim.pass(9_000); shot("light-long");
        World.die(); World.mayRead = false; World.start(); shot("light-ask"); World.die(); World.mayRead = true; World.files.clear(); World.saved.clear(); World.start(); shot("light-none");
        System.exit(0);
    }
}
