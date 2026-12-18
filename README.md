# 净听 / NeatAudio

本地离线音乐播放器。  
A local, offline music player for Android.

当前版本 / Current version: **1.0.5** (`versionCode` 6)  
许可证 / License: **GPL-3.0**（见 [`LICENSE`](LICENSE) 与 [`NOTICE`](NOTICE)）  
隐私说明 / Privacy: [`PRIVACY.md`](PRIVACY.md)

## 下载安装 / Download

- 最新安装包 / Latest APK: [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest)
- 当前安装包 / Current APK: `NeatAudio-v1.0.5-debug.apk`（调试签名的 debug 构建，适用于 Android 8.0 及以上 / a debug-signed build for Android 8.0 and later）

---

## 简体中文

### 下载安装

从 [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest) 下载最新版本的安装包（当前为 `NeatAudio-v1.0.5-debug.apk`），传到手机后点击安装即可，适用于 Android 8.0 及以上设备。这是调试签名的 debug 构建；如果系统提示需要允许安装未知来源应用，请按提示允许。也可以按下文「构建」一节从源码自行构建。

净听是一款面向 Android 8.0 及以上设备的本地音乐播放器，已在荣耀 100 / MagicOS 上使用。它只播放你授权的文件夹里的音乐，不需要账号，也不连接网络。

### 主要功能

- **完全离线。** 应用不申请 `INTERNET` 权限，清单里会移除依赖库可能带入的该权限。没有账号、云曲库或在线歌词。
- **高精度解码。** 使用 AndroidX Media3，以及 Jellyfin 提供的 FFmpeg 音频解码库，播放 FLAC、APE、ALAC、MP3、AAC、WAV、OGG、Opus 等常见格式。APE 由本应用自己的提取器拆包，再交给 FFmpeg 解码。
- **CUE 分轨。** 支持整轨专辑的 CUE 文件，并自动识别 UTF-8 与 GBK/GB18030 文本。
- **音效。** 10 段浮点均衡器（31 Hz 到 16 kHz，每段 −12 dB 到 +12 dB）、20 个内置预设、可保存的自定义预设，以及 15 种环境混响。均衡器和混响默认关闭；关闭时音频按原样通过。
- **10 套主题。** 经典网易红白、QQ 清新绿白、Spotify 深邃黑绿、纯净极简白、暗夜网易黑红、深海午夜蓝、石墨雅灰、莫兰迪雾蓝、森林墨绿、优雅暮紫。
- **中英文切换。** 默认简体中文，可在设置中切换为 English。切换语言不会中断正在播放的歌曲。
- **曲库。** 通过系统文件夹选择器授权目录，本地建立索引。支持搜索、多选、歌单和播放队列。

### 荣耀 MagicOS 后台保活

MagicOS 可能在锁屏或后台时结束播放。请在系统设置中允许净听继续运行：

1. 打开 **设置 → 电池 → 应用启动管理**，找到 **净听**，关闭 **自动管理**，并打开 **允许自启动**、**允许后台活动**、**允许关联启动**。
2. 打开最近任务，下拉净听的卡片并锁定。
3. 关闭对净听的电池优化，这样熄屏后仍能把一首歌听完。

应用内 **设置 → 后台保活** 提供同样的说明，并可打开系统的电池优化页面。

### 构建

需要 JDK 21、Android SDK 36，以及本仓库自带的 Gradle Wrapper。

```bash
./gradlew testDebugUnitTest assembleDebug
```

调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

首次构建会下载 Gradle、Android 依赖，以及 Jellyfin 的 `media3-ffmpeg-decoder`，并从中提取原生解码库。构建过程需要网络；安装后的应用本身不访问网络。

### 许可证与致谢

本应用以 GNU General Public License v3.0 发布。完整文本见 [`LICENSE`](LICENSE)。

播放使用了：

- [AndroidX Media3](https://github.com/androidx/media)（Apache-2.0）
- [Jellyfin media3-ffmpeg-decoder](https://github.com/jellyfin/jellyfin-androidx-media) 1.9.0+1 中的 FFmpeg 音频解码库（GPL-3.0）

因为包含 GPL-3.0 的 FFmpeg 原生库，整个应用按 GPL-3.0 分发。第三方说明见 [`NOTICE`](NOTICE)。

---

## English

### Download

Download the latest release APK (currently `NeatAudio-v1.0.5-debug.apk`) from [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest), copy it to your phone, and tap it to install. It runs on Android 8.0 and later. This is a debug-signed build; if Android asks you to allow installs from unknown sources, allow it. You can also build it yourself from source; see **Build** below.

NeatAudio is a local music player for Android 8.0 and later, used on the Honor 100 / MagicOS. It plays music from folders you grant. It does not use an account and does not connect to the network.

### Features

- **Fully offline.** The app does not request the `INTERNET` permission, and the manifest removes that permission if a library tries to add it. There is no account, cloud library, or online lyrics.
- **High-precision decoding.** Playback uses AndroidX Media3 and the FFmpeg audio decoder from Jellyfin for FLAC, APE, ALAC, MP3, AAC, WAV, OGG, Opus, and other common formats. This app demuxes APE itself, then passes packets to FFmpeg.
- **CUE sheets.** Whole-album images can be split into tracks. Cue text is detected automatically as UTF-8 or GBK/GB18030.
- **Audio effects.** A 10-band floating-point equalizer (31 Hz to 16 kHz, −12 dB to +12 dB per band), 20 built-in presets, savable custom presets, and 15 environment reverbs. The equalizer and reverb are off by default; when both are off, audio passes through unchanged.
- **10 themes.** Classic red and white, fresh green and white, deep black and green, minimal white, dark red and black, midnight blue, graphite, mist blue, forest, and dusk purple.
- **Chinese and English.** The default language is Simplified Chinese. Settings can switch the interface to English without stopping the current song.
- **Library.** Folders are granted with the system folder picker and indexed on the device. Search, multi-select, playlists, and a play queue are included.

### Honor MagicOS background keep-alive

MagicOS may stop playback when the screen is locked or the app is in the background. Allow NeatAudio to keep running:

1. Open **Settings → Battery → App launch**, find **NeatAudio**, turn off **Manage automatically**, then turn on **Auto-launch**, **Run in background**, and **Associated launch**.
2. Open recent apps, pull down the NeatAudio card, and lock it.
3. Turn off battery optimization for NeatAudio so a song can finish with the screen off.

The same steps are in the app under **Settings → Background Playback**, which can also open the system battery-optimization screen.

### Build

You need JDK 21, Android SDK 36, and the Gradle Wrapper included in this repository.

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The first build downloads Gradle, Android dependencies, and Jellyfin `media3-ffmpeg-decoder`, then extracts the native decoder. The build needs network access. The installed app does not.

### License and credits

This application is released under the GNU General Public License v3.0. The full text is in [`LICENSE`](LICENSE).

Playback uses:

- [AndroidX Media3](https://github.com/androidx/media) (Apache-2.0)
- The FFmpeg audio decoder in [Jellyfin media3-ffmpeg-decoder](https://github.com/jellyfin/jellyfin-androidx-media) 1.9.0+1 (GPL-3.0)

Because the app includes that GPL-3.0 native library, the combined work is distributed under GPL-3.0. Third-party notices are in [`NOTICE`](NOTICE).
