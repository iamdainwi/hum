# Hum

Hum is an Android player for the music saved on your phone. It doesn't stream.

![The song list, a song with a drawn cover, a song with its own cover, and the options for a song](docs/preview.png)

- Browse by song, album, artist or playlist, or search. Initials work too: "thh" finds Tum Hi Ho.
- Names of downloaded files are tidied, so `Kesariya(MP3_160K)` shows up as Kesariya.
- Songs without a cover get one drawn for them.
- Music plays on with the screen off, and you can control it from the lock screen, the notification or your earphones. There is a sleep timer.
- You can rename a song or delete it from the phone. Android asks for your permission each time.

It needs Android 12 or later. The app uses no libraries, shows no ads and doesn't ask for internet access. Files shorter than 30 seconds are left out of the list; that limit is `SHORTEST` in `Storage.java`.

## Build

You need a JDK, a few command line tools (`aapt apksigner zipalign dalvik-exchange` on Ubuntu) and the Android platforms 35, 34 and 31, which Android Studio can download. The script looks for the platforms in `$ANDROID_HOME/platforms`. Set `PLATFORMS` if yours are somewhere else.

```
./build.sh
```

This makes `Hum-<version>.apk`. The first build also creates a signing key in `key/`, which Git ignores. Keep a private copy of that folder, because Android only installs an update if it has the same signature as the app on the phone.

Raise `versionCode` and `versionName` in `app/src/main/AndroidManifest.xml` for each new version.

## Tests

`./unit.sh` tests the parts that never touch Android: song names, the library, the queue, playback, playlists, renamed songs and swipes. It also needs `junit4`.

`./desktop/run.sh` runs the compiled app against a small imitation of Android, kept in the `desktop/*.bundle` files. The tests tap, swipe and type like a person would, and fake phone calls, broken files and a phone that kills the app. `./desktop/run.sh Pictures <folder>` draws every screen to a PNG, which is how the picture above was made. `./desktop/run.sh in.dainwi.hum.Bench` measures how long 3,000 songs take to read and how much work playback causes.

The imitation is not Android, so try changes on a phone as well.

## Where things are

| File | What it does |
| --- | --- |
| `Playback`, `Queue` | Decide what plays and in which order. No Android code |
| `Player` | Joins playback to Android: the library, the lock screen, the notification, other apps' sound, the sleep timer |
| `Disc` | Plays one file and keeps the next one open, so there is no wait between songs |
| `PlayerService`, `ButtonReceiver` | Keep the music going with the screen off, and hear the earphone button |
| `Storage` | Reads the songs and covers on the phone, and renames files |
| `Covers`, `Sleeve` | Keep the last few covers, and draw one for songs that have none |
| `Tidy`, `Renamed` | Clean up the names of downloaded files, and remember the names the user chose |
| `Library`, `Shelf`, `Name`, `Playlists` | Songs, albums, artists, playlists and search |
| `MusicActivity`, `Stage` | The screen, and the song page sliding over the list |
| `LibraryPage`, `MiniBar`, `PlayingPage`, `Sheet` | The list, the bar at the bottom, the song page and the panels |
| `Saved` | What is remembered |
| `Newer` | The only calls that need a newer Android than 12, each behind a version check |
| `Look`, `res/values*/colors.xml` | Type, sizes and colours |

[Quiet](https://github.com/iamdainwi/quiet) is a home screen with the same look.

The typeface is [Newsreader](https://github.com/productiontype/Newsreader), under the SIL Open Font License. The license text is in `app/src/main/assets/Newsreader-OFL.txt`.
