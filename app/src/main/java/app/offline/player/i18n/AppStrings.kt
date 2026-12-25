package app.offline.player.i18n

class AppStrings(
    val language: AppLanguage,
    private val values: Map<String, String>,
) {
    operator fun get(key: String): String = values[key] ?: error("Missing string $key for $language")

    val appName: String get() = get("app_name")
    val notificationChannel: String get() = get("notification_channel")
    val tabSongs: String get() = get("tab_songs")
    val tabArtists: String get() = get("tab_artists")
    val tabAlbums: String get() = get("tab_albums")
    val tabFolders: String get() = get("tab_folders")
    val tabPlaylists: String get() = get("tab_playlists")
    val settings: String get() = get("settings")
    val search: String get() = get("search")
    val back: String get() = get("back")
    val clear: String get() = get("clear")
    val searchPlaceholder: String get() = get("search_placeholder")
    val searchHint: String get() = get("search_hint")
    val noMatches: String get() = get("no_matches")
    val select: String get() = get("select")
    val selectAll: String get() = get("select_all")
    val clearSelection: String get() = get("clear_selection")
    val done: String get() = get("done")
    val playNow: String get() = get("play_now")
    val addToQueue: String get() = get("add_to_queue")
    val addToPlaylist: String get() = get("add_to_playlist")
    val removeFromPlaylist: String get() = get("remove_from_playlist")
    val selected: String get() = get("selected")
    val notSelected: String get() = get("not_selected")
    val unavailableSuffix: String get() = get("unavailable_suffix")
    val more: String get() = get("more")
    val rescan: String get() = get("rescan")
    val relocate: String get() = get("relocate")
    val removeEntry: String get() = get("remove_entry")
    val moveUp: String get() = get("move_up")
    val moveDown: String get() = get("move_down")
    val remove: String get() = get("remove")
    val delete: String get() = get("delete")
    val pause: String get() = get("pause")
    val play: String get() = get("play")
    val next: String get() = get("next")
    val previous: String get() = get("previous")
    val emptyPlaylist: String get() = get("empty_playlist")
    val noMusic: String get() = get("no_music")
    val noMusicBody: String get() = get("no_music_body")
    val noMatchesBody: String get() = get("no_matches_body")
    val addFolder: String get() = get("add_folder")
    val newPlaylist: String get() = get("new_playlist")
    val noPlaylists: String get() = get("no_playlists")
    val directories: String get() = get("directories")
    val scanPending: String get() = get("scan_pending")
    val authorizedStatus: String get() = get("authorized_status")
    val refresh: String get() = get("refresh")
    val removeFolder: String get() = get("remove_folder")
    val rename: String get() = get("rename")
    val renamePlaylist: String get() = get("rename_playlist")
    val deletePlaylist: String get() = get("delete_playlist")
    val deletePlaylistTitle: String get() = get("delete_playlist_title")
    val removeFolderTitle: String get() = get("remove_folder_title")
    val removeTrackTitle: String get() = get("remove_track_title")
    val cancel: String get() = get("cancel")
    val save: String get() = get("save")
    val create: String get() = get("create")
    val playlistName: String get() = get("playlist_name")
    val addToPlaylistTitle: String get() = get("add_to_playlist_title")
    val newPlaylistName: String get() = get("new_playlist_name")
    val noPlaylistsShort: String get() = get("no_playlists_short")
    val createAndAdd: String get() = get("create_and_add")
    val createNew: String get() = get("create_new")
    val sectionAppearance: String get() = get("section_appearance")
    val sectionFallbackCover: String get() = get("section_fallback_cover")
    val fallbackCoverBody: String get() = get("fallback_cover_body")
    val sectionLanguage: String get() = get("section_language")
    val sectionLibrary: String get() = get("section_library")
    val sectionPlayback: String get() = get("section_playback")
    val sectionBattery: String get() = get("section_battery")
    val sectionAbout: String get() = get("section_about")
    val currentTheme: String get() = get("current_theme")
    val libraryBody: String get() = get("library_body")
    val openFolders: String get() = get("open_folders")
    val playbackBody: String get() = get("playback_body")
    val ignoreBattery: String get() = get("ignore_battery")
    val appInfo: String get() = get("app_info")
    val batteryList: String get() = get("battery_list")
    val aboutBody: String get() = get("about_body")
    val collapse: String get() = get("collapse")
    val expand: String get() = get("expand")
    val cover: String get() = get("cover")
    val notPlaying: String get() = get("not_playing")
    val nowPlayingFallback: String get() = get("now_playing_fallback")
    val queue: String get() = get("queue")
    val removeFromQueue: String get() = get("remove_from_queue")
    val reorderQueue: String get() = get("reorder_queue")
    fun queueWithCount(count: Int): String = get("queue_with_count").format(count)
    val simplifiedChinese: String get() = get("simplified_chinese")
    val english: String get() = get("english")
    val unknownArtist: String get() = get("unknown_artist")
    val unknownAlbum: String get() = get("unknown_album")
    val untitled: String get() = get("untitled")
    val folderFallback: String get() = get("folder_fallback")
    val removeBroken: String get() = get("remove_broken")
    val playlistMenu: String get() = get("playlist_menu")
    val fileMissing: String get() = get("file_missing")
    val nothingToPlay: String get() = get("nothing_to_play")
    val nothingToQueue: String get() = get("nothing_to_queue")
    val cannotAddFolder: String get() = get("cannot_add_folder")
    val removedMissing: String get() = get("removed_missing")
    val cannotCreatePlaylist: String get() = get("cannot_create_playlist")
    val cannotRename: String get() = get("cannot_rename")
    val playlistNameEmpty: String get() = get("playlist_name_empty")
    val modeSequential: String get() = get("mode_sequential")
    val modeRepeatAll: String get() = get("mode_repeat_all")
    val modeRepeatOne: String get() = get("mode_repeat_one")
    val modeShuffle: String get() = get("mode_shuffle")
    val sectionEffects: String get() = get("section_effects")
    val equalizer: String get() = get("equalizer")
    val openEqualizer: String get() = get("open_equalizer")
    val environmentEffects: String get() = get("environment_effects")
    val reverbIntensity: String get() = get("reverb_intensity")
    val reset: String get() = get("reset")
    val customPreset: String get() = get("custom_preset")
    val savePreset: String get() = get("save_preset")
    val presetName: String get() = get("preset_name")
    val builtInPresets: String get() = get("built_in_presets")
    val customPresets: String get() = get("custom_presets")
    val eqOn: String get() = get("eq_on")
    val eqOff: String get() = get("eq_off")
    val reverbOn: String get() = get("reverb_on")
    val reverbOff: String get() = get("reverb_off")
    val dbMinus12: String get() = get("db_minus_12")
    val dbZero: String get() = get("db_zero")
    val dbPlus12: String get() = get("db_plus_12")
    val deletePreset: String get() = get("delete_preset")
    val presetNameEmpty: String get() = get("preset_name_empty")

    fun presetLabel(id: String): String = when (id) {
        "custom" -> customPreset
        else -> runCatching { get("preset_$id") }.getOrDefault(customPreset)
    }

    fun environmentLabel(id: String): String = runCatching { get("env_$id") }.getOrDefault(get("env_none"))

    fun environmentHint(id: String): String = runCatching { get("env_${id}_hint") }.getOrDefault("")

    fun effectsSummary(eqEnabled: Boolean, reverbActive: Boolean, environmentId: String): String {
        val eq = if (eqEnabled) eqOn else eqOff
        val reverb = if (reverbActive) environmentLabel(environmentId) else reverbOff
        return get("effects_summary").format(eq, reverb)
    }

    fun songCount(count: Int): String =
        if (language == AppLanguage.EN && count == 1) get("song_count_one").format(count) else get("song_count").format(count)

    fun selectedCount(count: Int): String = get("selected_count").format(count)

    fun themeName(id: String): String = get("theme_$id")

    fun fallbackCoverName(id: String): String = get("fallback_cover_$id")

    fun deletePlaylistBody(name: String): String = get("delete_playlist_body").format(name)

    fun removeFolderBody(name: String): String = get("remove_folder_body").format(name)

    fun removeTrackBody(title: String): String = get("remove_track_body").format(title)

    fun batteryIntro(): String = get("battery_intro").format(appName)

    fun batteryStep1(): String = get("battery_step1").format(appName)

    fun batteryStep2(): String = get("battery_step2")

    fun batteryStep3(): String = get("battery_step3")

    fun aboutVersion(version: String): String = get("about_version").format(appName, version)

    fun addedFolder(name: String): String = get("added_folder").format(name)

    fun rescanned(name: String): String = get("rescanned").format(name)

    fun removedNamed(name: String): String = get("removed_named").format(name)

    fun addedToPlaylist(count: Int): String = get("added_to_playlist").format(count)

    fun addedToQueue(count: Int): String = get("added_to_queue").format(count)

    fun removedFromPlaylist(count: Int): String = get("removed_from_playlist").format(count)

    fun permissionLost(name: String): String = get("permission_lost").format(name)

    fun unreadable(name: String): String = get("unreadable").format(name)

    fun playlistNameTooLong(max: Int): String = get("playlist_name_too_long").format(max)

    fun selectedSummary(count: Int): String = get("selected_summary").format(count)

    fun displayTitle(raw: String): String {
        val match = CUE_TITLE.matchEntire(raw.trim())
        if (match != null) return get("cue_track").format(match.groupValues[1].toInt())
        if (raw.isBlank()) return untitled
        return raw
    }

    fun artistName(raw: String): String = raw.ifBlank { unknownArtist }

    fun albumName(raw: String): String = raw.ifBlank { unknownAlbum }

    companion object {
        private val CUE_TITLE = Regex("""^曲目\s+(\d+)$""")

        fun of(language: AppLanguage): AppStrings = when (language) {
            AppLanguage.ZH -> zh
            AppLanguage.EN -> en
        }

        fun table(language: AppLanguage): Map<String, String> = of(language).values

        private val zh = pack(
            AppLanguage.ZH,
            mapOf(
                "app_name" to "净听",
                "notification_channel" to "正在播放",
                "tab_songs" to "全部歌曲",
                "tab_artists" to "艺人",
                "tab_albums" to "专辑",
                "tab_folders" to "文件夹",
                "tab_playlists" to "歌单",
                "settings" to "设置",
                "search" to "搜索",
                "back" to "返回",
                "clear" to "清除",
                "search_placeholder" to "搜索标题、艺人、专辑或文件名",
                "search_hint" to "输入标题、艺人、专辑或文件名，结果会马上出现。",
                "no_matches" to "没有匹配的曲子",
                "select" to "多选",
                "select_all" to "全选",
                "clear_selection" to "全不选",
                "done" to "完成",
                "play_now" to "立即播放",
                "add_to_queue" to "加入队列",
                "add_to_playlist" to "加入歌单",
                "remove_from_playlist" to "移出歌单",
                "selected" to "已选",
                "not_selected" to "未选",
                "unavailable_suffix" to " · 文件不可用",
                "more" to "更多",
                "rescan" to "重新扫描",
                "relocate" to "重新定位",
                "remove_entry" to "移除记录",
                "move_up" to "上移",
                "move_down" to "下移",
                "remove" to "移除",
                "delete" to "删除",
                "pause" to "暂停",
                "play" to "播放",
                "next" to "下一首",
                "previous" to "上一首",
                "empty_playlist" to "歌单是空的。在歌曲列表里把曲子加进来，整轨分轨后的单曲也可以。",
                "no_music" to "还没有音乐",
                "no_music_body" to "添加一个手机里的文件夹。之后即使重启，也能继续读取里面的音乐。",
                "no_matches_body" to "换个关键词，或清空搜索。",
                "add_folder" to "添加文件夹",
                "new_playlist" to "新建歌单",
                "no_playlists" to "还没有歌单。歌单只保存在这台手机上。",
                "directories" to "目录",
                "scan_pending" to "扫描完成后，这里会列出文件夹里的目录。",
                "authorized_status" to "已授权，重启后仍然有效",
                "refresh" to "重新扫描",
                "remove_folder" to "移除文件夹",
                "rename" to "重命名",
                "rename_playlist" to "重命名歌单",
                "delete_playlist" to "删除歌单",
                "delete_playlist_title" to "删除歌单",
                "delete_playlist_body" to "删除「%s」？曲子本身还会留在资料库里。",
                "remove_folder_title" to "移除文件夹",
                "remove_folder_body" to "移除「%s」后，其中的曲目会从资料库和歌单里消失，文件夹授权也会取消。",
                "remove_track_title" to "移除记录",
                "remove_track_body" to "从资料库移除「%s」。如果文件还在，重新扫描会再加回来。",
                "cancel" to "取消",
                "save" to "保存",
                "create" to "创建",
                "playlist_name" to "歌单名称",
                "add_to_playlist_title" to "加入歌单",
                "new_playlist_name" to "新歌单名称",
                "no_playlists_short" to "还没有歌单。",
                "create_and_add" to "创建并加入",
                "create_new" to "新建",
                "section_appearance" to "外观与背景主题",
                "section_fallback_cover" to "无封面动效",
                "fallback_cover_body" to "没有内嵌封面时，正在播放页会显示所选动效。有封面的曲子仍显示原图。",
                "fallback_cover_vinyl" to "旋转黑胶唱片",
                "fallback_cover_soundwave" to "极简声波律动",
                "fallback_cover_gradient" to "流动渐变光晕",
                "section_language" to "语言",
                "section_library" to "曲库与文件夹",
                "section_playback" to "播放与解码",
                "section_battery" to "后台保活",
                "section_about" to "关于",
                "current_theme" to "当前主题",
                "library_body" to "文件夹通过系统选择器授权，重启后仍然有效。添加或重新扫描后，目录列表会马上更新。",
                "open_folders" to "打开文件夹",
                "playback_body" to "MP3、FLAC、AAC/M4A、WAV、OGG、Opus、ALAC 和 APE 解码成高精度 PCM 后播放。CUE 整轨会拆成单曲。均衡器和环境音效默认关闭，关闭时音频保持原样直出。",
                "battery_intro" to "荣耀 MagicOS 会在锁屏或跑步时把后台播放杀掉。请在系统设置里允许「%s」继续运行。",
                "battery_step1" to "1. 打开「设置 → 电池 → 应用启动管理」，找到「%s」，关闭「自动管理」，并打开「允许自启动」「允许后台活动」「允许关联启动」。",
                "battery_step2" to "2. 在最近任务里下拉本应用的卡片，锁定它。",
                "battery_step3" to "3. 关闭对本应用的电池优化，这样熄屏后仍能听完一首歌。",
                "ignore_battery" to "请求忽略电池优化",
                "app_info" to "打开应用信息",
                "battery_list" to "打开电池优化列表",
                "about_version" to "%s %s",
                "about_body" to "完全离线，不需要账号，也不会访问网络。",
                "collapse" to "收起",
                "expand" to "展开",
                "cover" to "封面",
                "not_playing" to "未在播放",
                "now_playing_fallback" to "正在播放",
                "queue" to "播放队列",
                "queue_with_count" to "播放队列 (%d)",
                "remove_from_queue" to "从队列中移除",
                "reorder_queue" to "拖动以调整播放顺序",
                "simplified_chinese" to "简体中文",
                "english" to "English",
                "unknown_artist" to "未知艺人",
                "unknown_album" to "未知专辑",
                "untitled" to "未命名",
                "folder_fallback" to "文件夹",
                "remove_broken" to "移除失效",
                "playlist_menu" to "歌单操作",
                "file_missing" to "文件不可用，请重新扫描或移除这条记录",
                "nothing_to_play" to "没有可播放的曲子",
                "nothing_to_queue" to "没有可加入队列的曲子",
                "cannot_add_folder" to "无法添加文件夹",
                "removed_missing" to "已移除失效记录",
                "cannot_create_playlist" to "无法创建歌单",
                "cannot_rename" to "无法重命名",
                "playlist_name_empty" to "歌单名称不能为空",
                "mode_sequential" to "顺序播放",
                "mode_repeat_all" to "列表循环",
                "mode_repeat_one" to "单曲循环",
                "mode_shuffle" to "随机播放",
                "theme_netease-light" to "经典网易红白",
                "theme_qq-light" to "QQ 清新绿白",
                "theme_spotify-dark" to "Spotify 深邃黑绿",
                "theme_minimal-white" to "纯净极简白",
                "theme_netease-dark" to "暗夜网易黑红",
                "theme_midnight-blue" to "深海午夜蓝",
                "theme_graphite" to "石墨雅灰",
                "theme_mist-blue" to "莫兰迪雾蓝",
                "theme_forest" to "森林墨绿",
                "theme_dusk-purple" to "优雅暮紫",
                "song_count" to "%d 首",
                "song_count_one" to "%d 首",
                "selected_count" to "已选 %d 首",
                "selected_summary" to "已选 %d 首",
                "cue_track" to "曲目 %d",
                "added_folder" to "已加入「%s」",
                "rescanned" to "已重新扫描「%s」",
                "removed_named" to "已移除「%s」",
                "added_to_playlist" to "已加入歌单 %d 首",
                "added_to_queue" to "已加入播放队列 %d 首",
                "removed_from_playlist" to "已移出歌单 %d 首",
                "permission_lost" to "「%s」的访问权限已失效，曲目已标为不可用。请重新添加该文件夹。",
                "unreadable" to "无法读取「%s」，曲目已标为不可用。",
                "playlist_name_too_long" to "歌单名称不能超过 %d 个字符",
                "section_effects" to "音效与均衡器",
                "equalizer" to "均衡器",
                "open_equalizer" to "打开均衡器",
                "environment_effects" to "环境音效",
                "reverb_intensity" to "混响强度",
                "reset" to "重置",
                "custom_preset" to "自定义",
                "save_preset" to "保存预设",
                "preset_name" to "预设名称",
                "built_in_presets" to "系统预设",
                "custom_presets" to "自定义预设",
                "eq_on" to "均衡器已开启",
                "eq_off" to "均衡器关闭",
                "reverb_on" to "环境音效已开启",
                "reverb_off" to "环境音效关闭",
                "effects_summary" to "%s · %s",
                "db_minus_12" to "-12dB",
                "db_zero" to "0dB",
                "db_plus_12" to "+12dB",
                "delete_preset" to "删除预设",
                "preset_name_empty" to "预设名称不能为空",
                "preset_flat" to "平直 (无)",
                "preset_pop" to "流行",
                "preset_rock" to "摇滚",
                "preset_classical" to "古典",
                "preset_symphony" to "交响乐",
                "preset_jazz" to "爵士",
                "preset_blues" to "蓝调",
                "preset_folk" to "民谣",
                "preset_acg" to "ACG",
                "preset_chinese" to "古风",
                "preset_dance" to "舞曲",
                "preset_electronic" to "电音",
                "preset_metal" to "重金属",
                "preset_hiphop" to "说唱",
                "preset_ballad" to "慢歌",
                "preset_vocal" to "人声增强",
                "preset_bass" to "重低音",
                "preset_bass-treble" to "低音&高音",
                "preset_running" to "跑步节拍",
                "preset_soft" to "柔和护耳",
                "env_none" to "无",
                "env_small-room" to "小房间",
                "env_living-room" to "客厅",
                "env_studio" to "录音棚",
                "env_jazz-club" to "爵士酒馆",
                "env_large-hall" to "大厅",
                "env_concert-hall" to "音乐厅",
                "env_symphony-hall" to "交响厅",
                "env_cathedral" to "教堂",
                "env_vocal-plate" to "声乐板",
                "env_spring" to "复古弹簧",
                "env_club" to "夜店",
                "env_arena" to "演唱会",
                "env_bathroom" to "浴室",
                "env_tunnel" to "地下通道",
                "env_none_hint" to "干声直出，不加空间感",
                "env_small-room_hint" to "短促、贴耳的房间反射",
                "env_living-room_hint" to "柔和的日常室内空间",
                "env_studio_hint" to "很短的近场监听空间",
                "env_jazz-club_hint" to "温暖、略近的现场空间",
                "env_large-hall_hint" to "开阔大厅的较长尾音",
                "env_concert-hall_hint" to "清晰而宽阔的音乐厅",
                "env_symphony-hall_hint" to "更长、更包围的交响空间",
                "env_cathedral_hint" to "高耸、缓慢衰减的教堂",
                "env_vocal-plate_hint" to "明亮、贴合人声的板式混响",
                "env_spring_hint" to "短促而有弹性的弹簧染色",
                "env_club_hint" to "紧凑、有冲击力的夜店空间",
                "env_arena_hint" to "巨大场地的远距离尾音",
                "env_bathroom_hint" to "明亮、反射很快的小空间",
                "env_tunnel_hint" to "昏暗、延迟明显的狭长通道",
            ),
        )

        private val en = pack(
            AppLanguage.EN,
            mapOf(
                "app_name" to "NeatAudio",
                "notification_channel" to "Now playing",
                "tab_songs" to "All Songs",
                "tab_artists" to "Artists",
                "tab_albums" to "Albums",
                "tab_folders" to "Folders",
                "tab_playlists" to "Playlists",
                "settings" to "Settings",
                "search" to "Search",
                "back" to "Back",
                "clear" to "Clear",
                "search_placeholder" to "Search title, artist, album, or file name",
                "search_hint" to "Type a title, artist, album, or file name. Results appear as you type.",
                "no_matches" to "No matching songs",
                "select" to "Select",
                "select_all" to "Select All",
                "clear_selection" to "Clear",
                "done" to "Done",
                "play_now" to "Play Now",
                "add_to_queue" to "Add to Queue",
                "add_to_playlist" to "Add to Playlist",
                "remove_from_playlist" to "Remove",
                "selected" to "Selected",
                "not_selected" to "Not selected",
                "unavailable_suffix" to " · Unavailable",
                "more" to "More",
                "rescan" to "Rescan",
                "relocate" to "Relocate",
                "remove_entry" to "Remove entry",
                "move_up" to "Move up",
                "move_down" to "Move down",
                "remove" to "Remove",
                "delete" to "Delete",
                "pause" to "Pause",
                "play" to "Play",
                "next" to "Next",
                "previous" to "Previous",
                "empty_playlist" to "This playlist is empty. Add songs from the library, including individual cue tracks.",
                "no_music" to "No music yet",
                "no_music_body" to "Add a folder on this phone. Access stays available after a reboot.",
                "no_matches_body" to "Try another word, or clear the search.",
                "add_folder" to "Add folder",
                "new_playlist" to "New playlist",
                "no_playlists" to "No playlists yet. Playlists stay on this phone.",
                "directories" to "Directories",
                "scan_pending" to "Directories appear here when the scan finishes.",
                "authorized_status" to "Authorized · persists across reboots",
                "refresh" to "Rescan",
                "remove_folder" to "Remove folder",
                "rename" to "Rename",
                "rename_playlist" to "Rename playlist",
                "delete_playlist" to "Delete playlist",
                "delete_playlist_title" to "Delete playlist",
                "delete_playlist_body" to "Delete “%s”? The songs stay in the library.",
                "remove_folder_title" to "Remove folder",
                "remove_folder_body" to "Remove “%s”? Its songs leave the library and playlists, and folder access is revoked.",
                "remove_track_title" to "Remove entry",
                "remove_track_body" to "Remove “%s” from the library. A rescan brings it back if the file is still there.",
                "cancel" to "Cancel",
                "save" to "Save",
                "create" to "Create",
                "playlist_name" to "Playlist name",
                "add_to_playlist_title" to "Add to playlist",
                "new_playlist_name" to "New playlist name",
                "no_playlists_short" to "No playlists yet.",
                "create_and_add" to "Create and add",
                "create_new" to "New",
                "section_appearance" to "Appearance & Theme",
                "section_fallback_cover" to "Fallback Cover",
                "fallback_cover_body" to "When a track has no embedded artwork, Now Playing shows the selected animation. Tracks with artwork still show the original cover.",
                "fallback_cover_vinyl" to "Spinning Vinyl",
                "fallback_cover_soundwave" to "Minimalist Soundwave",
                "fallback_cover_gradient" to "Flowing Gradient Glow",
                "section_language" to "Language",
                "section_library" to "Library & Folders",
                "section_playback" to "Playback & Decoding",
                "section_battery" to "Background Playback",
                "section_about" to "About",
                "current_theme" to "Current theme",
                "library_body" to "Folders are granted through the system picker and stay available after a reboot. The directory list updates as soon as you add or rescan a folder.",
                "open_folders" to "Open folders",
                "playback_body" to "MP3, FLAC, AAC/M4A, WAV, OGG, Opus, ALAC, and APE are decoded to high-precision PCM. Cue sheets are split into individual tracks. The equalizer and environment reverb stay off by default, and playback is unchanged while they are off.",
                "battery_intro" to "Honor MagicOS can stop playback when the screen is off or while you are out for a run. Allow %s to keep running:",
                "battery_step1" to "1. Open Settings → Battery → App launch, find %s, turn off Manage automatically, then turn on Auto-launch, Run in background, and Associated launch.",
                "battery_step2" to "2. Open recent apps, pull down this app’s card, and lock it.",
                "battery_step3" to "3. Turn off battery optimization for this app so a song can finish with the screen off.",
                "ignore_battery" to "Ignore battery optimization",
                "app_info" to "Open app info",
                "battery_list" to "Open battery optimization list",
                "about_version" to "%s %s",
                "about_body" to "Fully offline. No account, and no network access.",
                "collapse" to "Collapse",
                "expand" to "Expand",
                "cover" to "Cover",
                "not_playing" to "Nothing playing",
                "now_playing_fallback" to "Now playing",
                "queue" to "Queue",
                "queue_with_count" to "Queue (%d)",
                "remove_from_queue" to "Remove from queue",
                "reorder_queue" to "Drag to reorder",
                "simplified_chinese" to "简体中文",
                "english" to "English",
                "unknown_artist" to "Unknown Artist",
                "unknown_album" to "Unknown Album",
                "untitled" to "Untitled",
                "folder_fallback" to "Folder",
                "remove_broken" to "Remove missing",
                "playlist_menu" to "Playlist actions",
                "file_missing" to "This file is unavailable. Rescan or remove the entry.",
                "nothing_to_play" to "Nothing here can be played",
                "nothing_to_queue" to "Nothing here can be added to the queue",
                "cannot_add_folder" to "Couldn’t add the folder",
                "removed_missing" to "Removed unavailable entries",
                "cannot_create_playlist" to "Couldn’t create the playlist",
                "cannot_rename" to "Couldn’t rename the playlist",
                "playlist_name_empty" to "Playlist name can’t be empty",
                "mode_sequential" to "In order",
                "mode_repeat_all" to "Repeat all",
                "mode_repeat_one" to "Repeat one",
                "mode_shuffle" to "Shuffle",
                "theme_netease-light" to "NetEase Red",
                "theme_qq-light" to "QQ Fresh Green",
                "theme_spotify-dark" to "Spotify Black & Green",
                "theme_minimal-white" to "Pure White",
                "theme_netease-dark" to "NetEase Night",
                "theme_midnight-blue" to "Midnight Navy",
                "theme_graphite" to "Graphite",
                "theme_mist-blue" to "Mist Blue",
                "theme_forest" to "Forest Green",
                "theme_dusk-purple" to "Dusk Purple",
                "song_count" to "%d songs",
                "song_count_one" to "%d song",
                "selected_count" to "%d selected",
                "selected_summary" to "%d selected",
                "cue_track" to "Track %d",
                "added_folder" to "Added “%s”",
                "rescanned" to "Rescanned “%s”",
                "removed_named" to "Removed “%s”",
                "added_to_playlist" to "Added %d to the playlist",
                "added_to_queue" to "Added %d to the queue",
                "removed_from_playlist" to "Removed %d from the playlist",
                "permission_lost" to "Access to “%s” expired. Those tracks are marked unavailable. Add the folder again.",
                "unreadable" to "Couldn’t read “%s”. Those tracks are marked unavailable.",
                "playlist_name_too_long" to "Playlist names can’t be longer than %d characters",
                "section_effects" to "Audio Effects & EQ",
                "equalizer" to "Equalizer",
                "open_equalizer" to "Open equalizer",
                "environment_effects" to "Environment",
                "reverb_intensity" to "Reverb Intensity",
                "reset" to "Reset",
                "custom_preset" to "Custom",
                "save_preset" to "Save preset",
                "preset_name" to "Preset name",
                "built_in_presets" to "Built-in presets",
                "custom_presets" to "Custom presets",
                "eq_on" to "Equalizer on",
                "eq_off" to "Equalizer off",
                "reverb_on" to "Environment on",
                "reverb_off" to "Environment off",
                "effects_summary" to "%s · %s",
                "db_minus_12" to "-12dB",
                "db_zero" to "0dB",
                "db_plus_12" to "+12dB",
                "delete_preset" to "Delete preset",
                "preset_name_empty" to "Preset name can’t be empty",
                "preset_flat" to "Flat (None)",
                "preset_pop" to "Pop",
                "preset_rock" to "Rock",
                "preset_classical" to "Classical",
                "preset_symphony" to "Symphony",
                "preset_jazz" to "Jazz",
                "preset_blues" to "Blues",
                "preset_folk" to "Folk",
                "preset_acg" to "ACG",
                "preset_chinese" to "Chinese Style",
                "preset_dance" to "Dance",
                "preset_electronic" to "Electronic",
                "preset_metal" to "Heavy Metal",
                "preset_hiphop" to "Hip-Hop",
                "preset_ballad" to "Ballad",
                "preset_vocal" to "Vocal Boost",
                "preset_bass" to "Bass Boost",
                "preset_bass-treble" to "Bass & Treble",
                "preset_running" to "Running Pace",
                "preset_soft" to "Soft & Warm",
                "env_none" to "None",
                "env_small-room" to "Small Room",
                "env_living-room" to "Living Room",
                "env_studio" to "Studio Booth",
                "env_jazz-club" to "Jazz Club",
                "env_large-hall" to "Large Hall",
                "env_concert-hall" to "Concert Hall",
                "env_symphony-hall" to "Symphony Hall",
                "env_cathedral" to "Cathedral",
                "env_vocal-plate" to "Vocal Plate",
                "env_spring" to "Vintage Spring",
                "env_club" to "Club",
                "env_arena" to "Arena Concert",
                "env_bathroom" to "Bathroom",
                "env_tunnel" to "Underground Tunnel",
                "env_none_hint" to "Dry signal, no added space",
                "env_small-room_hint" to "Short, close room reflections",
                "env_living-room_hint" to "Soft everyday indoor space",
                "env_studio_hint" to "Very short nearfield space",
                "env_jazz-club_hint" to "Warm, fairly close live room",
                "env_large-hall_hint" to "Open hall with a longer tail",
                "env_concert-hall_hint" to "Clear, wide concert hall",
                "env_symphony-hall_hint" to "Longer, more enveloping hall",
                "env_cathedral_hint" to "Tall space with a slow decay",
                "env_vocal-plate_hint" to "Bright plate tuned for voice",
                "env_spring_hint" to "Short, springy vintage color",
                "env_club_hint" to "Tight, punchy club space",
                "env_arena_hint" to "Distant tail of a large venue",
                "env_bathroom_hint" to "Bright, fast reflections",
                "env_tunnel_hint" to "Dark passage with a clear delay",
            ),
        )

        private fun pack(language: AppLanguage, values: Map<String, String>): AppStrings =
            AppStrings(language, values)

        val keys: Set<String> = zh.values.keys
    }
}
