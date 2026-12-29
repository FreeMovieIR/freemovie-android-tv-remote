package ir.freemovie.remote.widget

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import ir.freemovie.remote.data.RemoteClient
import ir.freemovie.remote.data.RemotePlaybackRequest
import ir.freemovie.remote.data.RemoteStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RemoteQuickTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val conn = RemoteStorage(this).loadConnection()
        qsTile?.apply {
            state = if (conn != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = conn?.tvName?.take(18) ?: "فیری مووی"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val conn = RemoteStorage(this).loadConnection() ?: return
        CoroutineScope(Dispatchers.IO).launch {
            RemoteClient().sendPlayback(conn, RemotePlaybackRequest(action = "toggle"))
            FreeMovieRemoteWidget.refreshFromTvAsync(this@RemoteQuickTileService)
        }
    }
}
