package ir.freemovie.remote.data

import android.media.AudioAttributes
import android.media.MediaPlayer

class PrivateListeningEngine {
    private var mediaPlayer: MediaPlayer? = null
    private var currentUrl: String? = null
    var active: Boolean = false
        private set

    fun start(url: String, positionMs: Long, playing: Boolean) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) return
        if (active && currentUrl == url) {
            sync(positionMs, playing)
            return
        }
        stop()
        currentUrl = url
        active = true
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                setDataSource(url)
                setOnPreparedListener { player ->
                    if (!active) {
                        player.release()
                        return@setOnPreparedListener
                    }
                    if (positionMs > 1000L) {
                        runCatching { player.seekTo(positionMs.toInt()) }
                    }
                    if (playing) player.start()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            stop()
        }
    }

    fun sync(positionMs: Long, playing: Boolean) {
        val mp = mediaPlayer ?: return
        runCatching {
            if (playing && !mp.isPlaying) {
                mp.start()
            } else if (!playing && mp.isPlaying) {
                mp.pause()
            }
            val drift = kotlin.math.abs(mp.currentPosition - positionMs)
            if (drift > 2500L && positionMs > 0L) {
                mp.seekTo(positionMs.toInt())
            }
        }
    }

    fun stop() {
        active = false
        currentUrl = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
    }
}
