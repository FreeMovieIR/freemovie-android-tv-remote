package ir.freemovie.remote.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class RemoteStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val listSer = ListSerializer(SavedTvConnection.serializer())

    fun loadConnection(): SavedTvConnection? {
        val activeKey = prefs.getString(KEY_ACTIVE_KEY, null)
        val saved = loadSavedConnections()
        if (!activeKey.isNullOrBlank()) {
            saved.firstOrNull { it.key == activeKey }?.let { return it }
        }
        val host = prefs.getString(KEY_HOST, null)?.takeIf { it.isNotBlank() } ?: return saved.firstOrNull()
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return saved.firstOrNull()
        val port = prefs.getInt(KEY_PORT, 8765)
        val name = prefs.getString(KEY_TV_NAME, "FreeMovie TV") ?: "FreeMovie TV"
        return SavedTvConnection(host = host, port = port, token = token, tvName = name)
    }

    fun loadSavedConnections(): List<SavedTvConnection> {
        val raw = prefs.getString(KEY_SAVED_LIST, null) ?: return emptyList()
        return runCatching { json.decodeFromString(listSer, raw) }.getOrDefault(emptyList())
    }

    fun saveConnection(conn: SavedTvConnection) {
        val updated = loadSavedConnections().filterNot { it.key == conn.key } + conn
        prefs.edit()
            .putString(KEY_SAVED_LIST, json.encodeToString(listSer, updated))
            .putString(KEY_ACTIVE_KEY, conn.key)
            .putString(KEY_HOST, conn.host)
            .putInt(KEY_PORT, conn.port)
            .putString(KEY_TOKEN, conn.token)
            .putString(KEY_TV_NAME, conn.tvName)
            .apply()
    }

    fun setActiveConnection(key: String): SavedTvConnection? {
        val target = loadSavedConnections().firstOrNull { it.key == key } ?: return null
        saveConnection(target)
        return target
    }

    fun removeConnection(key: String) {
        val updated = loadSavedConnections().filterNot { it.key == key }
        val activeKey = prefs.getString(KEY_ACTIVE_KEY, null)
        val editor = prefs.edit().putString(KEY_SAVED_LIST, json.encodeToString(listSer, updated))
        if (activeKey == key) {
            val next = updated.firstOrNull()
            if (next != null) {
                editor.putString(KEY_ACTIVE_KEY, next.key)
                    .putString(KEY_HOST, next.host)
                    .putInt(KEY_PORT, next.port)
                    .putString(KEY_TOKEN, next.token)
                    .putString(KEY_TV_NAME, next.tvName)
            } else {
                editor.remove(KEY_ACTIVE_KEY).remove(KEY_HOST).remove(KEY_TOKEN)
            }
        }
        editor.apply()
    }

    fun clearActiveConnection() {
        prefs.edit()
            .remove(KEY_ACTIVE_KEY)
            .remove(KEY_HOST)
            .remove(KEY_TOKEN)
            .apply()
    }

    var oledMode: Boolean
        get() = prefs.getBoolean(KEY_OLED, false)
        set(value) = prefs.edit().putBoolean(KEY_OLED, value).apply()

    var hardwareVolumeEnabled: Boolean
        get() = prefs.getBoolean(KEY_HW_VOL, true)
        set(value) = prefs.edit().putBoolean(KEY_HW_VOL, value).apply()

    var remoteModeKey: String
        get() = prefs.getString(KEY_REMOTE_MODE, MODE_SIMPLE) ?: MODE_SIMPLE
        set(value) = prefs.edit().putString(KEY_REMOTE_MODE, if (value == MODE_ADVANCED) MODE_ADVANCED else MODE_SIMPLE).apply()

    var lastUpdateCheckAtMs: Long
        get() = prefs.getLong(KEY_UPDATE_LAST_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_UPDATE_LAST_CHECK, value).apply()

    var lastUpdateDismissedAtMs: Long
        get() = prefs.getLong(KEY_UPDATE_DISMISSED_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_UPDATE_DISMISSED_AT, value).apply()

    fun saveCachedUpdate(isRemote: Boolean, info: AppUpdateInfo?) {
        val tagKey = if (isRemote) KEY_CACHE_REMOTE_TAG else KEY_CACHE_TV_TAG
        val urlKey = if (isRemote) KEY_CACHE_REMOTE_URL else KEY_CACHE_TV_URL
        val editor = prefs.edit()
        if (info == null) {
            editor.remove(tagKey).remove(urlKey)
        } else {
            editor.putString(tagKey, info.tagName).putString(urlKey, info.downloadUrl)
        }
        editor.apply()
    }

    fun loadCachedUpdate(isRemote: Boolean): AppUpdateInfo? {
        val tagKey = if (isRemote) KEY_CACHE_REMOTE_TAG else KEY_CACHE_TV_TAG
        val urlKey = if (isRemote) KEY_CACHE_REMOTE_URL else KEY_CACHE_TV_URL
        val repo = if (isRemote) UpdateChecker.REMOTE_REPO else UpdateChecker.TV_REPO
        val tag = prefs.getString(tagKey, null)?.takeIf { it.isNotBlank() } ?: return null
        val url = prefs.getString(urlKey, null)?.takeIf { it.isNotBlank() } ?: return null
        return AppUpdateInfo(tagName = tag, downloadUrl = url, repoName = repo)
    }

    companion object {
        private const val PREFS_NAME = "freemovie_remote_client"
        private const val KEY_SAVED_LIST = "saved_tvs"
        private const val KEY_ACTIVE_KEY = "active_tv_key"
        private const val KEY_HOST = "host"
        private const val KEY_PORT = "port"
        private const val KEY_TOKEN = "token"
        private const val KEY_TV_NAME = "tv_name"
        private const val KEY_OLED = "oled_mode"
        private const val KEY_HW_VOL = "hw_volume_keys"
        private const val KEY_REMOTE_MODE = "remote_mode"
        const val MODE_SIMPLE = "simple"
        const val MODE_ADVANCED = "advanced"
        private const val KEY_UPDATE_LAST_CHECK = "update_last_check_ms"
        private const val KEY_UPDATE_DISMISSED_AT = "update_dismissed_at_ms"
        private const val KEY_CACHE_REMOTE_TAG = "cache_remote_tag"
        private const val KEY_CACHE_REMOTE_URL = "cache_remote_url"
        private const val KEY_CACHE_TV_TAG = "cache_tv_tag"
        private const val KEY_CACHE_TV_URL = "cache_tv_url"
    }
}
