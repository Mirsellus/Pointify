# Pointify

A personal Android music player for your own library. Built because I wanted a
Spotify-style app that only plays the music I own — no streaming catalog, no
accounts, no cloud — and shows nice metadata on a car's head unit over
Bluetooth or Android Auto.

## Features

- Scans on-device music via `MediaStore.Audio` into a Room-backed library
- **Songs** list with live search (title / artist / album) and five sort orders
- **Albums** grid with album-art covers
- **Artists** list, with per-artist track listings grouped by album
- **Playlists** — create, rename, drag-to-reorder, delete, add/remove songs,
  export to `.m3u` via the system document picker
- Playback via ExoPlayer wrapped in a `MediaLibraryService`:
  - Mini-player over the bottom nav
  - Full Now Playing screen with scrubber, shuffle, repeat
  - Notification + lock-screen controls
  - Proper audio focus (pauses other media apps when it starts)
  - Bluetooth AVRCP metadata (title/artist/art on car displays)
  - **Android Auto** browse: Songs / Albums / Artists / Playlists, all
    navigable from the head unit, with queue context preserved so skip/prev
    steps through siblings instead of the single tapped track

## Tech stack

- **Kotlin** 2.1 + **Jetpack Compose** (Material 3)
- **Media3** 1.5 (ExoPlayer + MediaLibrarySession)
- **Room** 2.6 for the library and playlists
- **Coil** for album art loading
- **sh.calvin.reorderable** for playlist drag-to-reorder
- `minSdk = 33`, `targetSdk = 35` — Android 13 and up
- Built with AGP 8.13 / Gradle 8.13

No cloud services, no third-party catalog APIs. Everything runs on-device.

## Building

1. Clone the repo.
2. Open in Android Studio (Hedgehog or newer).
3. Let Gradle sync; it'll fetch the Media3, Compose, Room, Coil, and
   reorderable dependencies.
4. Build & run on a device or emulator running Android 13+.

The app requests `READ_MEDIA_AUDIO` and `POST_NOTIFICATIONS` on first launch.

## Status

Built as a personal project over 2026. Usable daily. Occasional crashes
during long listening sessions are a known issue I'm chasing.

## License

[MIT](LICENSE)
