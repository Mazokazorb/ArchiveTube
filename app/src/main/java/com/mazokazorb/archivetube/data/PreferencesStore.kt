package com.mazokazorb.archivetube.data

import android.content.Context
import com.mazokazorb.archivetube.model.AccentColorOption
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.AppThemeMode
import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.BufferPreset
import com.mazokazorb.archivetube.model.CardSizeOption
import com.mazokazorb.archivetube.model.CustomList
import com.mazokazorb.archivetube.model.FollowedProfile
import com.mazokazorb.archivetube.model.PreferredQuality
import com.mazokazorb.archivetube.model.ResizeModeOption
import com.mazokazorb.archivetube.model.RotationOption
import com.mazokazorb.archivetube.model.StartTabOption
import com.mazokazorb.archivetube.model.WatchHistoryEntry
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("archivetube_prefs", Context.MODE_PRIVATE)

    fun getSettings(): AppSettings {
        val theme = runCatching {
            AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.DARK.name) ?: "")
        }.getOrDefault(AppThemeMode.DARK)
        val accent = runCatching {
            AccentColorOption.valueOf(prefs.getString("accent_color", AccentColorOption.BLUE.name) ?: "")
        }.getOrDefault(AccentColorOption.BLUE)
        val startTab = runCatching {
            StartTabOption.valueOf(prefs.getString("start_tab", StartTabOption.HOME.name) ?: "")
        }.getOrDefault(StartTabOption.HOME)
        val cardSize = runCatching {
            CardSizeOption.valueOf(prefs.getString("card_size", CardSizeOption.NORMAL.name) ?: "")
        }.getOrDefault(CardSizeOption.NORMAL)
        val quality = runCatching {
            PreferredQuality.valueOf(prefs.getString("preferred_quality", PreferredQuality.BEST.name) ?: "")
        }.getOrDefault(PreferredQuality.BEST)
        val resize = runCatching {
            ResizeModeOption.valueOf(prefs.getString("resize_mode", ResizeModeOption.FIT.name) ?: "")
        }.getOrDefault(ResizeModeOption.FIT)
        val rotation = runCatching {
            RotationOption.valueOf(prefs.getString("screen_rotation", RotationOption.SENSOR.name) ?: "")
        }.getOrDefault(RotationOption.SENSOR)
        val buffer = runCatching {
            BufferPreset.valueOf(prefs.getString("buffer_preset", BufferPreset.BALANCED.name) ?: "")
        }.getOrDefault(BufferPreset.BALANCED)

        return AppSettings(
            themeMode = theme,
            accentColor = accent,
            startTab = startTab,
            cardSize = cardSize,
            useListView = prefs.getBoolean("use_list_view", false),
            showCardBadges = prefs.getBoolean("show_card_badges", true),
            tvFocusZoom = prefs.getBoolean("tv_focus_zoom", true),
            itemsPerPage = prefs.getInt("items_per_page", 24),
            hideSecondaryExtensions = prefs.getBoolean("hide_sec_ext", false),
            includeDataInHome = prefs.getBoolean("include_data_home", true),
            skipSeconds = prefs.getInt("skip_seconds", 10),
            skipIntroSeconds = prefs.getInt("skip_intro_sec", 0),
            defaultSpeed = prefs.getFloat("default_speed", 1.0f),
            preferredQuality = quality,
            autoResume = prefs.getBoolean("auto_resume", true),
            showClockInPlayer = prefs.getBoolean("show_clock", true),
            autoPlayNext = prefs.getBoolean("auto_play_next", true),
            nextCountdownSeconds = prefs.getInt("next_countdown_sec", 3),
            confirmOnPlayerExit = prefs.getBoolean("confirm_player_exit", false),
            resizeMode = resize,
            keepScreenOn = prefs.getBoolean("keep_screen_on", true),
            hudTimeoutSeconds = prefs.getInt("hud_timeout_sec", 4),
            loopSingleVideo = prefs.getBoolean("loop_single", false),
            screenRotation = rotation,
            bufferPreset = buffer,
            playerBrightness = prefs.getFloat("player_brightness", 1.0f)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putString("accent_color", settings.accentColor.name)
            .putString("start_tab", settings.startTab.name)
            .putString("card_size", settings.cardSize.name)
            .putBoolean("use_list_view", settings.useListView)
            .putBoolean("show_card_badges", settings.showCardBadges)
            .putBoolean("tv_focus_zoom", settings.tvFocusZoom)
            .putInt("items_per_page", settings.itemsPerPage)
            .putBoolean("hide_sec_ext", settings.hideSecondaryExtensions)
            .putBoolean("include_data_home", settings.includeDataInHome)
            .putInt("skip_seconds", settings.skipSeconds)
            .putInt("skip_intro_sec", settings.skipIntroSeconds)
            .putFloat("default_speed", settings.defaultSpeed)
            .putString("preferred_quality", settings.preferredQuality.name)
            .putBoolean("auto_resume", settings.autoResume)
            .putBoolean("show_clock", settings.showClockInPlayer)
            .putBoolean("auto_play_next", settings.autoPlayNext)
            .putInt("next_countdown_sec", settings.nextCountdownSeconds)
            .putBoolean("confirm_player_exit", settings.confirmOnPlayerExit)
            .putString("resize_mode", settings.resizeMode.name)
            .putBoolean("keep_screen_on", settings.keepScreenOn)
            .putInt("hud_timeout_sec", settings.hudTimeoutSeconds)
            .putBoolean("loop_single", settings.loopSingleVideo)
            .putString("screen_rotation", settings.screenRotation.name)
            .putString("buffer_preset", settings.bufferPreset.name)
            .putFloat("player_brightness", settings.playerBrightness)
            .apply()
    }

    fun getFollowedProfiles(): List<FollowedProfile> {
        val raw = prefs.getString("followed_profiles_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val colsArr = o.optJSONArray("collections") ?: JSONArray()
                val cols = List(colsArr.length()) { colsArr.optString(it) }.filter { it.isNotBlank() }
                add(
                    FollowedProfile(
                        key = o.optString("key"),
                        displayName = o.optString("displayName"),
                        creator = o.optString("creator"),
                        uploader = o.optString("uploader"),
                        collections = cols
                    )
                )
            }
        }
    }

    fun toggleFollowProfile(profile: FollowedProfile): Boolean {
        val list = getFollowedProfiles().toMutableList()
        val idx = list.indexOfFirst { it.key.equals(profile.key, ignoreCase = true) }
        val nowFollowed: Boolean
        if (idx >= 0) {
            list.removeAt(idx)
            nowFollowed = false
        } else {
            list.add(0, profile)
            nowFollowed = true
        }
        persistFollowedProfiles(list)
        return nowFollowed
    }

    private fun persistFollowedProfiles(list: List<FollowedProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("key", p.key)
                put("displayName", p.displayName)
                put("creator", p.creator)
                put("uploader", p.uploader)
                put("collections", JSONArray(p.collections))
            })
        }
        prefs.edit().putString("followed_profiles_json", arr.toString()).apply()
    }

    fun getSearchHistory(): List<String> {
        val raw = prefs.getString("search_history", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }

    fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val updated = (listOf(clean) + getSearchHistory().filterNot { it.equals(clean, ignoreCase = true) })
            .take(12)
        prefs.edit().putString("search_history", JSONArray(updated).toString()).apply()
    }

    fun removeSearchQuery(query: String) {
        val updated = getSearchHistory().filterNot { it == query }
        prefs.edit().putString("search_history", JSONArray(updated).toString()).apply()
    }

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    fun getFavorites(): List<ArchiveItem> {
        val raw = prefs.getString("favorites_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ArchiveItem(
                        identifier = o.optString("identifier"),
                        title = o.optString("title"),
                        creator = o.optString("creator"),
                        uploader = o.optString("uploader"),
                        year = o.optString("year"),
                        downloads = o.optLong("downloads", 0L)
                    )
                )
            }
        }
    }

    fun toggleFavorite(item: ArchiveItem): Boolean {
        val current = getFavorites().toMutableList()
        val existingIdx = current.indexOfFirst { it.identifier == item.identifier }
        val nowFav: Boolean
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            nowFav = false
        } else {
            current.add(0, item)
            nowFav = true
        }
        persistFavorites(current)
        return nowFav
    }

    private fun persistFavorites(list: List<ArchiveItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("identifier", it.identifier)
                put("title", it.title)
                put("creator", it.creator)
                put("uploader", it.uploader)
                put("year", it.year)
                put("downloads", it.downloads)
            })
        }
        prefs.edit().putString("favorites_json", arr.toString()).apply()
    }


    fun getCustomLists(): List<CustomList> {
        val raw = prefs.getString("custom_lists_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (j in 0 until itemsArr.length()) {
                        val io = itemsArr.optJSONObject(j) ?: continue
                        val itemId = io.optString("identifier")
                        if (itemId.isBlank()) continue
                        add(
                            ArchiveItem(
                                identifier = itemId,
                                title = io.optString("title").ifBlank { itemId },
                                creator = io.optString("creator").ifBlank { "Internet Archive" },
                                uploader = io.optString("uploader"),
                                year = io.optString("year"),
                                downloads = io.optLong("downloads", 0L)
                            )
                        )
                    }
                }
                add(CustomList(id = id, name = name, items = items))
            }
        }
    }

    private fun persistCustomLists(lists: List<CustomList>) {
        val arr = JSONArray()
        lists.forEach { list ->
            val itemsArr = JSONArray()
            list.items.forEach { it ->
                itemsArr.put(JSONObject().apply {
                    put("identifier", it.identifier)
                    put("title", it.title)
                    put("creator", it.creator)
                    put("uploader", it.uploader)
                    put("year", it.year)
                    put("downloads", it.downloads)
                })
            }
            arr.put(JSONObject().apply {
                put("id", list.id)
                put("name", list.name)
                put("items", itemsArr)
            })
        }
        prefs.edit().putString("custom_lists_json", arr.toString()).apply()
    }

    fun createCustomList(name: String): CustomList {
        val clean = name.trim()
        val existing = getCustomLists().toMutableList()
        val newList = CustomList(
            id = "list_${System.currentTimeMillis()}_${existing.size}",
            name = clean,
            items = emptyList()
        )
        existing.add(0, newList)
        persistCustomLists(existing)
        return newList
    }

    fun renameCustomList(listId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val updated = getCustomLists().map {
            if (it.id == listId) it.copy(name = clean) else it
        }
        persistCustomLists(updated)
    }

    fun deleteCustomList(listId: String) {
        val updated = getCustomLists().filterNot { it.id == listId }
        persistCustomLists(updated)
    }

    fun toggleItemInCustomList(listId: String, item: ArchiveItem): Boolean {
        var added = false
        val updated = getCustomLists().map { list ->
            if (list.id != listId) {
                list
            } else {
                val exists = list.items.any { it.identifier == item.identifier }
                if (exists) {
                    added = false
                    list.copy(items = list.items.filterNot { it.identifier == item.identifier })
                } else {
                    added = true
                    list.copy(items = listOf(item) + list.items)
                }
            }
        }
        persistCustomLists(updated)
        return added
    }

    fun exportBackupJson(): String {
        val favArr = JSONArray(prefs.getString("favorites_json", "[]") ?: "[]")
        val profArr = JSONArray(prefs.getString("followed_profiles_json", "[]") ?: "[]")
        val listsArr = JSONArray(prefs.getString("custom_lists_json", "[]") ?: "[]")
        return JSONObject().apply {
            put("app", "ArchiveTube")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("favorites", favArr)
            put("followedProfiles", profArr)
            put("customLists", listsArr)
        }.toString(2)
    }

    fun importBackupJson(jsonText: String, replaceExisting: Boolean = false): Result<Pair<Int, Int>> = runCatching {
        val root = JSONObject(jsonText.trim())
        val favArr = root.optJSONArray("favorites") ?: JSONArray()
        val profArr = root.optJSONArray("followedProfiles") ?: JSONArray()

        val importedFavs = buildList {
            for (i in 0 until favArr.length()) {
                val o = favArr.optJSONObject(i) ?: continue
                val id = o.optString("identifier")
                if (id.isBlank()) continue
                add(
                    ArchiveItem(
                        identifier = id,
                        title = o.optString("title").ifBlank { id },
                        creator = o.optString("creator").ifBlank { "Internet Archive" },
                        uploader = o.optString("uploader"),
                        year = o.optString("year"),
                        downloads = o.optLong("downloads", 0L)
                    )
                )
            }
        }

        val importedProfs = buildList {
            for (i in 0 until profArr.length()) {
                val o = profArr.optJSONObject(i) ?: continue
                val key = o.optString("key")
                if (key.isBlank()) continue
                val colsArr = o.optJSONArray("collections") ?: JSONArray()
                val cols = List(colsArr.length()) { colsArr.optString(it) }.filter { it.isNotBlank() }
                add(
                    FollowedProfile(
                        key = key,
                        displayName = o.optString("displayName").ifBlank { key },
                        creator = o.optString("creator"),
                        uploader = o.optString("uploader"),
                        collections = cols
                    )
                )
            }
        }

        val finalFavs = if (replaceExisting) {
            importedFavs.distinctBy { it.identifier }
        } else {
            (importedFavs + getFavorites()).distinctBy { it.identifier }
        }

        val finalProfs = if (replaceExisting) {
            importedProfs.distinctBy { it.key.lowercase() }
        } else {
            (importedProfs + getFollowedProfiles()).distinctBy { it.key.lowercase() }
        }

        val listsArr = root.optJSONArray("customLists") ?: JSONArray()
        val importedLists = buildList {
            for (i in 0 until listsArr.length()) {
                val o = listsArr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (j in 0 until itemsArr.length()) {
                        val io = itemsArr.optJSONObject(j) ?: continue
                        val itemId = io.optString("identifier")
                        if (itemId.isBlank()) continue
                        add(
                            ArchiveItem(
                                identifier = itemId,
                                title = io.optString("title").ifBlank { itemId },
                                creator = io.optString("creator").ifBlank { "Internet Archive" },
                                uploader = io.optString("uploader"),
                                year = io.optString("year"),
                                downloads = io.optLong("downloads", 0L)
                            )
                        )
                    }
                }
                add(CustomList(id = id, name = name, items = items))
            }
        }
        if (replaceExisting || importedLists.isNotEmpty()) {
            val finalLists = if (replaceExisting) {
                importedLists.distinctBy { it.id }
            } else {
                (importedLists + getCustomLists()).distinctBy { it.id }
            }
            persistCustomLists(finalLists)
        }

        persistFavorites(finalFavs)
        persistFollowedProfiles(finalProfs)
        importedFavs.size to importedProfs.size
    }

    fun getWatchHistory(): List<WatchHistoryEntry> {
        val raw = prefs.getString("watch_history_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    WatchHistoryEntry(
                        identifier = o.optString("identifier"),
                        title = o.optString("title"),
                        creator = o.optString("creator"),
                        year = o.optString("year"),
                        positionMs = o.optLong("positionMs", 0L),
                        durationMs = o.optLong("durationMs", 0L),
                        updatedAt = o.optLong("updatedAt", 0L)
                    )
                )
            }
        }
    }

    fun getSavedPosition(identifier: String): Long {
        return getWatchHistory().firstOrNull { it.identifier == identifier }?.positionMs ?: 0L
    }

    fun saveWatchProgress(entry: WatchHistoryEntry) {
        val list = getWatchHistory().filterNot { it.identifier == entry.identifier }.toMutableList()
        list.add(0, entry)
        val trimmed = list.take(50)
        persistWatchHistory(trimmed)
    }

    fun removeWatchHistoryItem(identifier: String) {
        val trimmed = getWatchHistory().filterNot { it.identifier == identifier }
        persistWatchHistory(trimmed)
    }

    private fun persistWatchHistory(list: List<WatchHistoryEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("identifier", it.identifier)
                put("title", it.title)
                put("creator", it.creator)
                put("year", it.year)
                put("positionMs", it.positionMs)
                put("durationMs", it.durationMs)
                put("updatedAt", it.updatedAt)
            })
        }
        prefs.edit().putString("watch_history_json", arr.toString()).apply()
    }

    fun clearWatchHistory() {
        prefs.edit().remove("watch_history_json").apply()
    }
}
