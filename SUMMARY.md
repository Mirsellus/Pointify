# Pointify — Project Summary

A personal Spotify replacement. Android phone app that manages a local music library and plays it through whatever output the phone uses — including Bluetooth A2DP to a car stereo. No cloud, no accounts, just your files.

## Decided scope

- **Platform:** Android phone (primary), targeting Android 13+
- **Library size:** small, common formats (MP3/FLAC/OGG/WAV)
- **"Car support":** phone plays via Bluetooth — the car shows song metadata over AVRCP, you control with steering-wheel buttons. No special car integration code.
- **Cloud:** none required
- **Stack:** Kotlin + Jetpack Compose + Media3 + Room
- **Music source:** lives on a separate PC (not this dev machine). Files get onto the phone manually (USB / MTP / file manager) — the app does NOT handle transfer in v1.
- **Playlists:** Room DB is the source of truth; export to `.m3u` on demand.
- **Polish:** reasonably polished — dark theme, album art, smooth transitions. Not Spotify-level fancy, but pleasant for daily driving.

## Recommended stack

**Kotlin + Jetpack Compose + Media3 (ExoPlayer + MediaSession)**

Why this over alternatives:
- **Media3's MediaSession** is what makes Bluetooth car displays show "Song — Artist", lets you skip from the steering wheel, and surfaces controls on the lock screen. This is the single most important component for the car use case.
- **ExoPlayer** handles MP3/FLAC/OGG/WAV/AAC out of the box, gapless playback, ReplayGain-style volume adjustment if you want it.
- **Compose** for the UI — fast iteration, modern.
- **Room (SQLite)** for the library index.
- Background playback, notifications, and Android Auto (if you ever want it) are all natural extensions of MediaSession.

Alternatives considered:
- **Flutter + just_audio + audio_service** — viable, single codebase if you ever want iOS, but the media-session story is plugin-based and less polished. Pick this if cross-platform matters more than depth.
- **Godot** — could play audio on desktop, but Android MediaSession, background services, and Bluetooth metadata are not native to Godot. Wrong tool for this job.
- **React Native** — similar tradeoffs to Flutter, more friction for audio.

## Core features (MVP)

1. **Library scan** — point at one or more folders on the phone (internal storage, SD card, USB-OTG), read ID3/Vorbis/FLAC tags, build a SQLite index. Re-scan on demand.
2. **Browse** — by song, album, artist, genre, year. Album art from embedded tags or `folder.jpg`.
3. **Search** — across title/artist/album.
4. **Playlists** — create, rename, delete, reorder, add/remove songs. Stored in SQLite; optionally export as `.m3u`.
5. **Playback** — play/pause/skip/prev/seek/volume/shuffle/repeat (one/all). Queue management ("play next", "add to queue").
6. **Now Playing** — album art, scrubber, transport.
7. **Background playback + notification** — keep playing when the screen is off or another app is foreground. Lock-screen controls.
8. **Bluetooth metadata** — song info reaches the car display via Media3's MediaSession (this is automatic if MediaSession is wired correctly).

## Stretch goals (not MVP)

- **Remote directory** — mount SMB/WebDAV share, or stream from a self-hosted source (e.g., a Subsonic-compatible server, or a tiny HTTP server reading from your PC). Realistic but a noticeable second phase of work.
- **Android Auto** — natural follow-on if MediaSession is already correct; mostly extra UI surfaces and Google review.
- **Equalizer / replay gain / crossfade.**
- **Lyrics** (from embedded tags or `.lrc` sidecar files).
- **Last.fm scrobbling** if you care.
- **Desktop companion** for managing the library, syncing files onto the phone over Wi-Fi.

## What's NOT possible (or not worth doing)

- **Playing music from your phone *into* a car that isn't Bluetooth-paired** — not an app problem; it's a hardware problem. Cars without Bluetooth need AUX, USB, or FM transmitter. None of those need app support beyond plain playback.
- **Showing the app's own UI on the car's screen** without Android Auto. Stock car head units are closed; you can't push arbitrary UI to them.
- **Spotify-style streaming catalog** — you only have what you own. No "discover" feature unless you wire in a third-party catalog API.
- **iOS support from this codebase** if we pick Kotlin. (Flutter would keep that door open.)

## Implications of these decisions

- **No transfer code in v1.** The app reads whatever folders you point it at. You're responsible for getting files onto the phone (USB cable + Windows Explorer / MTP works fine). This removes a whole subsystem from v1.
- **`MediaStore.Audio` is the right scanner.** On Android 13+, the system already indexes audio files in shared storage. Pointify can read from `MediaStore` directly and skip writing its own tag parser for v1 — fast, reliable, and respects scoped storage. We'd still mirror metadata into Room for playlists, play counts, custom tags, etc.
- **`READ_MEDIA_AUDIO` permission** is the only storage permission needed on Android 13+ (replaces the old `READ_EXTERNAL_STORAGE`). Simple permission flow.
- **`.m3u` export** is a few dozen lines: enumerate the playlist's songs, write relative paths to a file in the Music folder. Nothing more.
- **Reasonably polished** means: Material 3 dark theme, album art on lists and now-playing, basic page transitions. No custom-drawn UI, no gesture-driven now-playing card, no animated equalizer bars — those can come later.

## v1 milestone — DONE

1. ✅ Kotlin/Compose/Media3/Room project, `minSdk = 33`.
2. ✅ Material 3 dark theme + 4-tab Compose Navigation.
3. ✅ `READ_MEDIA_AUDIO` + `POST_NOTIFICATIONS` permission flow.
4. ✅ `MediaStore.Audio` scanner mirrored into Room (with `filePath` for `.m3u` export).
5. ✅ Songs list with live search and 5-option sort (title / artist / album / date added / duration).
6. ✅ Tap-to-play via `MediaSessionService` + ExoPlayer; queue is the visible list.
7. ✅ Now Playing screen + mini-player + notification + lock-screen controls.
8. ⏳ Car verification deferred — no car available at time of build. Bluetooth + AVRCP metadata wired via `MediaSession`; should "just work" when paired.
9. ✅ Albums (2-col grid + detail) and Artists (list + detail), both with Play and tap-to-play-from-index.
10. ✅ Playlists: create / rename / delete / add songs / drag-to-reorder / remove songs / play / export to `.m3u` via system document picker. Queue stays in sync when a song is removed from a playlist that's currently playing.

Stretch features (remote directory, EQ, lyrics, Android Auto surface, desktop sync companion) remain available for future work.
