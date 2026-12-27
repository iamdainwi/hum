package in.dainwi.hum;

import java.util.List;

/** An album, an artist or a playlist: a name, a short detail and its songs in order. */
final class Group {
    final String name;
    final String detail;
    final List<Song> songs;

    Group(String name, String detail, List<Song> songs) {
        this.name = name;
        this.detail = detail;
        this.songs = songs;
    }
}
