# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Offline Android music player for the audio files on the device (Kotlin, Jetpack Compose, Material 3, Media3; single `:app` module, `minSdk 24`). UI text is Portuguese and lives in `res/values/strings.xml`; code and comments are English; commit messages are Portuguese.

## Commands

Use `./gradlew` in Git Bash or `.\gradlew.bat` in PowerShell.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug   # full check
./gradlew testDebugUnitTest --tests "com.example.musicplayer.SongGroupsTest"   # one class
./gradlew testDebugUnitTest --tests "com.example.musicplayer.SongGroupsTest.keepsAlbumsWithTheSameNameApart"   # one test
./gradlew installDebug                                # set ANDROID_SERIAL if several devices are attached
./gradlew connectedDebugAndroidTest                   # instrumented tests (only the template one exists)
```

The lint text report is `app/build/reports/lint-results-debug.txt`.

## Dependency constraint

The Kotlin compiler is 2.2.10, so it cannot read libraries built with much newer Kotlin. Coil is pinned to 3.3.0 for this reason: 3.6.3 pulls `kotlin-stdlib` 2.4.10 and compilation fails. Lint's "newer version available" warnings are not safe to apply without checking this.

## Architecture

Code is in `app/src/main/java/com/example/musicplayer/`. There is no DI framework, database or navigation library.

Library data flows `MediaStore → SongRepository → PlayerViewModel → Compose`. Playback is a separate path: `PlayerViewModel` holds a `MediaController` connected to `PlaybackService` (a `MediaSessionService`), which owns the only `ExoPlayer`. The UI never creates a player; it sends commands to the controller and renders the `NowPlaying` snapshot built in `PlayerViewModel.publish()`. A new piece of player state must be added to that snapshot.

### Playback service

- The service is exported, so `onAddMediaItems` rebuilds each audio URI from the numeric `mediaId` (the MediaStore id) and ignores any URI from the controller. Items with a non-numeric id are dropped. A non-MediaStore source would need this changed.
- `ShuffleFromCurrentSong` puts the current song first in the shuffle order, so every song plays once. `setShuffleOrder` itself fires `onTimelineChanged`; the comparison of window uids is what prevents an endless reshuffle loop.

### UI

- `MusicPlayerApp` switches between the library and Now Playing with a boolean. It also holds the library navigation state (tab, open album or artist, search query) and the `SaveableStateHolder`, so they survive a visit to Now Playing.
- `LibraryScreen` handles the permission, loading, error and empty states. `LibraryContent` handles the tabs, album and artist detail, and search.
- The queue is whatever list is passed to `PlayerViewModel.play(songs, index)`: the Songs tab passes the whole library, even when filtered by search; album and artist detail pass only that group.
- Every list goes through `PagedList`, which shows 15 rows and adds 15 when the last one appears. This is a requested behavior on top of `LazyColumn`.
- The theme is a fixed dark petrol-blue scheme, with no dynamic or light colors. `MusicPlayerApp` draws `AppGradient` behind everything, so each `Scaffold`, top bar, tab row and `ListItem` needs a transparent container; a transparent `Scaffold` also needs an explicit `contentColor`.

### Testable logic

Unit tests run on the plain JVM without Robolectric. Keep logic to be tested free of Android calls, as in `SongGroups.kt`, `SongSearch.kt` and `ShuffleOrder.kt`. `Song.artworkUri` is a computed property so tests can construct a `Song` without `android.net.Uri`.

## Launcher icon

All icons are vectors. The vinyl artwork is duplicated in `drawable/ic_launcher_{background,foreground}.xml` (adaptive, API 26+) and `mipmap-anydpi/` (API 24–25), so change both. `ic_launcher_monochrome.xml` is the themed-icon version.

## Debugging playback on a device

If a song pauses right after starting, check logcat for `KEYCODE_MEDIA_PAUSE`. This has happened on a physical phone with the command coming from `com.android.bluetooth`; the app was only obeying it.
