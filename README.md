# NeatAudio

English | [简体中文](README_zh-CN.md)

A 100% offline, high-fidelity local music player for Android 8.0 and later. NeatAudio plays music only from folders you grant—no account, no cloud library, and no network access.

- **Latest Release:** [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest) (currently **v1.0.10**)
- **License:** **GPL-3.0** (see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE))
- **Privacy Policy:** [`PRIVACY.md`](PRIVACY.md)

## Download

Download the latest APK from [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest), transfer it to your Android device (Android 8.0+), and tap to install. If Android prompts you to allow installations from unknown sources, allow it. You can also build from source following the **Build** section below.

## Features

- **100% offline.** Requests no `INTERNET` permission, and strips it from merged manifests if any dependency declares it. No accounts, telemetry, cloud library, or online lyrics.
- **High-precision decoding.** Powered by AndroidX Media3 and Jellyfin's FFmpeg audio decoder for FLAC, APE, ALAC, MP3, AAC, WAV, OGG, Opus, and other common formats. Includes a custom APE demuxer feeding FFmpeg directly.
- **CUE sheet splitting.** Splits whole-album `.cue` images into individual tracks with automatic UTF-8 and GBK/GB18030 encoding detection.
- **Audio effects.** 10-band floating-point graphic equalizer (31 Hz to 16 kHz, −12 dB to +12 dB per band), 20 built-in presets, savable custom presets, and 15 environment reverbs. Both EQ and reverb are off by default so audio passes through bit-transparently when unused.
- **10 curated themes.** Classic Red & White, Fresh Green & White, Deep Black & Green, Minimal White, Dark Red & Black, Midnight Blue, Graphite, Mist Blue, Forest, and Dusk Purple.
- **Bilingual UI.** Switch between Simplified Chinese and English anytime in Settings without interrupting playback.
- **Local library.** Grant folders via Android's Storage Access Framework (SAF) for on-device indexing, real-time search, multi-select, playlists, and play queue management.

## Build

Requires JDK 21, Android SDK 36, and the bundled Gradle Wrapper.

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. To build a release APK:

```bash
./gradlew assembleRelease
```

The first build downloads Gradle, Android dependencies, and Jellyfin's `media3-ffmpeg-decoder` to extract the native decoder libraries. Network access is needed only during build; the installed app never accesses the network.

## License & Credits

NeatAudio is released under the GNU General Public License v3.0. See [`LICENSE`](LICENSE) for the full text.

Audio playback builds on:

- [AndroidX Media3](https://github.com/androidx/media) (Apache-2.0)
- FFmpeg audio decoder from [Jellyfin media3-ffmpeg-decoder](https://github.com/jellyfin/jellyfin-androidx-media) 1.9.0+1 (GPL-3.0)

Because the app bundles the GPL-3.0 FFmpeg native library, the combined work is distributed under GPL-3.0. See [`NOTICE`](NOTICE) for third-party notices.
