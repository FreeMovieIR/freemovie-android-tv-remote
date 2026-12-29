package ir.freemovie.remote.data

import android.content.Context

class RemoteStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConnection(): SavedTvConnection? {
        val host = prefs.getString(KEY_HOST, null)?.takeIf { it.isNotBlank() } ?: return null
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        val port = prefs.getInt(KEY_PORT, 8765)
        val name = prefs.getString(KEY_TV_NAME, "FreeMovie TV") ?: "FreeMovie TV"
        return SavedTvConnection(host = host, port = port, token = token, tvName = name)
    }

    fun saveConnection(conn: SavedTvConnection) {
        prefs.edit()
            .putString(KEY_HOST, conn.host)
            .putInt(KEY_PORT, conn.port)
            .putString(KEY_TOKEN, conn.token)
            .putString(KEY_TV_NAME, conn.tvName)
            .apply()
    }

    fun clearConnection() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "freemovie_remote_client"
        private const val KEY_HOST = "host"
        private const val KEY_PORT = "port"
        private const val KEY_TOKEN = "token"
        private const val KEY_TV_NAME = "tv_name"
    }
}
