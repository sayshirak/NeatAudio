# 净听（NeatAudio）

[English](README.md) | 简体中文

一款面向 Android 8.0 及以上设备的纯离线、高音质本地音乐播放器。它只播放你授权的本地文件夹中的音乐，不需要账号，也不连接网络。

- **最新版本：** [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest)（当前已发布 **v1.0.10**）
- **开源协议：** **GPL-3.0**（见 [`LICENSE`](LICENSE) 与 [`NOTICE`](NOTICE)）
- **隐私说明：** [`PRIVACY.md`](PRIVACY.md)

## 下载安装

从 [GitHub Releases](https://github.com/sayshirak/NeatAudio/releases/latest) 下载最新版本的安装包，传到手机后点击安装即可（适用于 Android 8.0 及以上设备）。如果系统提示需要允许安装未知来源应用，按提示允许即可。也可以参考下文「构建」一节从源码自行编译。

## 主要功能

- **完全离线。** 不申请 `INTERNET` 权限，并在合并清单时移除依赖库可能带入的网络权限。没有账号、统计追踪、云曲库或在线歌词。
- **高精度解码。** 基于 AndroidX Media3 与 Jellyfin 提供的 FFmpeg 音频解码库，支持 FLAC、APE、ALAC、MP3、AAC、WAV、OGG、Opus 等常见格式。APE 由内置提取器拆包后交给 FFmpeg 解码。
- **CUE 分轨。** 支持整轨专辑的 `.cue` 文件，自动识别 UTF-8 与 GBK/GB18030 编码。
- **音效系统。** 10 段浮点均衡器（31 Hz 至 16 kHz，每段 −12 dB 至 +12 dB）、20 个内置预设、可保存的自定义预设，以及 15 种环境混响。均衡器和混响默认关闭；关闭时音频按原样直通。
- **10 套主题。** 经典网易红白、QQ 清新绿白、Spotify 深邃黑绿、纯净极简白、暗夜网易黑红、深海午夜蓝、石墨雅灰、莫兰迪雾蓝、森林墨绿、优雅暮紫。
- **中英文切换。** 默认简体中文，可在设置中随时切换为 English，切换语言不会中断当前播放。
- **本地曲库。** 通过系统文件夹选择器（SAF）授权目录并在本地建立索引，支持实时搜索、多选、歌单和播放队列管理。

## 构建

需要 JDK 21、Android SDK 36，以及本仓库自带的 Gradle Wrapper。

```bash
./gradlew testDebugUnitTest assembleDebug
```

调试 APK 输出路径为 `app/build/outputs/apk/debug/app-debug.apk`。如需构建 Release APK：

```bash
./gradlew assembleRelease
```

首次构建会下载 Gradle、Android 依赖以及 Jellyfin 的 `media3-ffmpeg-decoder` 并提取原生解码库。仅构建阶段需要联网，安装后的应用本身不访问网络。

## 许可证与致谢

本应用以 GNU General Public License v3.0 发布，完整文本见 [`LICENSE`](LICENSE)。

音频播放基于以下开源项目：

- [AndroidX Media3](https://github.com/androidx/media)（Apache-2.0）
- [Jellyfin media3-ffmpeg-decoder](https://github.com/jellyfin/jellyfin-androidx-media) 1.9.0+1 中的 FFmpeg 音频解码库（GPL-3.0）

因包含 GPL-3.0 的 FFmpeg 原生库，整个应用按 GPL-3.0 分发。第三方声明见 [`NOTICE`](NOTICE)。
