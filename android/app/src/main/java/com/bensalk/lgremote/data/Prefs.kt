package com.bensalk.lgremote.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedTv(
    val host: String,
    val name: String,
    val clientKey: String?,
    val macs: List<String>,
)

enum class AppTheme { System, Dark, Light }

data class UiSettings(
    val haptics: Boolean = true,
    val volumeKeys: Boolean = true,
    val notificationRemote: Boolean = false,
    val pointerSpeed: Float = 1f,
    val pinnedApps: List<String> = DEFAULT_PINNED,
    val keepScreenOn: Boolean = false,
    val landscapeTouchpad: Boolean = false,
    val theme: AppTheme = AppTheme.System,
) {
    companion object {
        val DEFAULT_PINNED = listOf("netflix", "amazon", "youtube.leanback.v4")
    }
}

/** Small on-phone storage: paired TVs and settings. */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("lgremote", Context.MODE_PRIVATE)

    fun tvs(): List<SavedTv> {
        val raw = sp.getString("tvs", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val macs = o.optJSONArray("macs")
                SavedTv(
                    host = o.optString("host"),
                    name = o.optString("name").ifBlank { o.optString("host") },
                    clientKey = o.optString("key").ifBlank { null },
                    macs = if (macs == null) emptyList() else (0 until macs.length()).map { macs.optString(it) },
                )
            }.filter { it.host.isNotBlank() }
        } catch (ignored: Exception) {
            emptyList()
        }
    }

    fun tv(host: String): SavedTv? = tvs().firstOrNull { it.host == host }

    fun saveTv(tv: SavedTv) {
        val list = tvs().filterNot { it.host == tv.host } + tv
        writeTvs(list)
    }

    fun removeTv(host: String) {
        writeTvs(tvs().filterNot { it.host == host })
        if (currentHost == host) currentHost = tvs().firstOrNull()?.host
    }

    private fun writeTvs(list: List<SavedTv>) {
        val array = JSONArray()
        list.forEach { tv ->
            array.put(
                JSONObject()
                    .put("host", tv.host)
                    .put("name", tv.name)
                    .put("key", tv.clientKey ?: "")
                    .put("macs", JSONArray(tv.macs)),
            )
        }
        sp.edit().putString("tvs", array.toString()).apply()
    }

    var currentHost: String?
        get() = sp.getString("current", null)
        set(value) = sp.edit().putString("current", value).apply()

    fun currentTv(): SavedTv? = currentHost?.let { tv(it) }

    // ── Preset TV names ───────────────────────────────────────────────────────

    fun presetNames(): List<String> {
        val raw = sp.getString("presetNames", null)
        return if (raw != null) raw.split('\n').filter { it.isNotBlank() }
        else DEFAULT_PRESET_NAMES
    }

    fun savePresetNames(names: List<String>) {
        sp.edit().putString("presetNames", names.joinToString("\n")).apply()
    }

    companion object {
        val DEFAULT_PRESET_NAMES = listOf("Home", "Work", "Bedroom", "Living Room", "Wayanad", "Palakkad")
    }

    // ── Recently opened apps ──────────────────────────────────────────────────

    fun recentApps(): List<String> {
        val raw = sp.getString("recentApps", null) ?: return emptyList()
        return raw.split('\n').filter { it.isNotBlank() }
    }

    fun addRecentApp(appId: String) {
        val updated = (listOf(appId) + recentApps().filter { it != appId }).take(5)
        sp.edit().putString("recentApps", updated.joinToString("\n")).apply()
    }

    // ── Favourite channels ────────────────────────────────────────────────────

    fun favouriteChannels(): Set<String> {
        val raw = sp.getString("favChannels", null) ?: return emptySet()
        return raw.split('\n').filter { it.isNotBlank() }.toSet()
    }

    /** Toggles the channel in/out of favourites and returns true if it's now a favourite. */
    fun toggleFavouriteChannel(id: String): Boolean {
        val favs = favouriteChannels().toMutableSet()
        return if (id in favs) {
            favs.remove(id)
            sp.edit().putString("favChannels", favs.joinToString("\n")).apply()
            false
        } else {
            favs.add(id)
            sp.edit().putString("favChannels", favs.joinToString("\n")).apply()
            true
        }
    }

    // ── UI settings ───────────────────────────────────────────────────────────

    fun settings(): UiSettings = UiSettings(
        haptics = sp.getBoolean("haptics", true),
        volumeKeys = sp.getBoolean("volumeKeys", true),
        notificationRemote = sp.getBoolean("notification", false),
        pointerSpeed = sp.getFloat("pointerSpeed", 1f),
        pinnedApps = sp.getString("pinned", null)?.split('\n')?.filter { it.isNotBlank() }
            ?: UiSettings.DEFAULT_PINNED,
        keepScreenOn = sp.getBoolean("keepScreenOn", false),
        landscapeTouchpad = sp.getBoolean("landscapeTouchpad", false),
        theme = sp.getString("theme", null)?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: AppTheme.System,
    )

    fun saveSettings(s: UiSettings) {
        sp.edit()
            .putBoolean("haptics", s.haptics)
            .putBoolean("volumeKeys", s.volumeKeys)
            .putBoolean("notification", s.notificationRemote)
            .putFloat("pointerSpeed", s.pointerSpeed)
            .putString("pinned", s.pinnedApps.joinToString("\n"))
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putBoolean("landscapeTouchpad", s.landscapeTouchpad)
            .putString("theme", s.theme.name)
            .apply()
    }
}
