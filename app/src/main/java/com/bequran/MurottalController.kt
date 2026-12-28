package com.bequran

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val qariNameMap = mapOf(
    "01" to "Abdullah Al-Juhany",
    "02" to "Abdul Muhsin Al-Qasim",
    "03" to "Abdurrahman As-Sudais",
    "04" to "Ibrahim Al-Dossari",
    "05" to "Misyari Rasyid Al-Afasy",
    "06" to "Yasser Al-Dosari"
)

object MurottalController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var appContext: Context? = null

    private var lastPlaylist: List<Surat> = emptyList()
    private var lastQariId: String = "05"

    var currentSurat by mutableStateOf<Surat?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableStateOf(0)
        private set
    var durationMs by mutableStateOf(0)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    var sleepTimerRemainingSec by mutableStateOf(0)
        private set
    private var sleepTimerJob: kotlinx.coroutines.Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val c = controller ?: return
            when (playbackState) {
                Player.STATE_BUFFERING -> isBuffering = true
                Player.STATE_READY -> {
                    isBuffering = false
                    durationMs = c.duration.coerceAtLeast(0L).toInt()
                    appContext?.let { ctx ->
                        val prefs = QuranPrefs(ctx)
                        currentSurat?.let { prefs.saveMurottalState(it.nomor, positionMs, durationMs) }
                    }
                }
                Player.STATE_ENDED -> {
                    val ctx = appContext ?: return
                    val idx = lastPlaylist.indexOfFirst { it.nomor == currentSurat?.nomor }
                    if (idx != -1 && idx + 1 < lastPlaylist.size) {
                        playSurat(ctx, lastPlaylist, lastPlaylist[idx + 1], lastQariId)
                    } else {
                        release()
                    }
                }
                Player.STATE_IDLE -> {
                    isBuffering = false
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            isBuffering = false
            isPlaying = false
            errorMessage = "Gagal memutar audio: ${error.message}"
        }
    }

    private fun withController(context: Context, onReady: (MediaController) -> Unit) {
        val ctx = context.applicationContext
        appContext = ctx

        val existing = controller
        if (existing != null) {
            onReady(existing)
            return
        }

        val sessionToken = SessionToken(ctx, ComponentName(ctx, MurottalMediaService::class.java))
        val future = controllerFuture ?: MediaController.Builder(ctx, sessionToken)
            .buildAsync()
            .also { controllerFuture = it }

        future.addListener(
            {
                try {
                    val mc = future.get()
                    if (controller == null) {
                        controller = mc
                        mc.addListener(playerListener)
                    }
                    onReady(mc)
                } catch (e: Exception) {
                    isBuffering = false
                    errorMessage = "Gagal terhubung ke player: ${e.message}"
                }
            },
            ContextCompat.getMainExecutor(ctx)
        )
    }

    fun restoreIfNeeded(prefs: QuranPrefs, daftarSurat: List<Surat>) {
        if (currentSurat != null || daftarSurat.isEmpty()) return
        val saved = prefs.getMurottalState() ?: return
        currentSurat = daftarSurat.find { it.nomor == saved.first }
        positionMs = saved.second
        durationMs = saved.third
    }

    fun updatePosition(prefs: QuranPrefs) {
        val c = controller ?: return
        if (!isPlaying) return
        positionMs = c.currentPosition.coerceAtLeast(0L).toInt()
        val dur = c.duration.coerceAtLeast(0L).toInt()
        if (dur > 0) durationMs = dur
        currentSurat?.let { prefs.saveMurottalState(it.nomor, positionMs, durationMs) }
    }

    fun seekTo(prefs: QuranPrefs, newPosMs: Int) {
        positionMs = newPosMs
        controller?.seekTo(newPosMs.toLong())
        currentSurat?.let { prefs.saveMurottalState(it.nomor, positionMs, durationMs) }
    }

    fun playSurat(
        context: Context,
        daftarSurat: List<Surat>,
        surat: Surat,
        qariId: String,
        startPosMs: Int = 0
    ) {
        val ctx = context.applicationContext
        val prefs = QuranPrefs(ctx)
        val dao = QuranDatabase.getInstance(ctx).quranDao()

        lastPlaylist = daftarSurat
        lastQariId = qariId
        isBuffering = true
        errorMessage = null
        currentSurat = surat
        positionMs = startPosMs

        scope.launch {
            try {
                val local = dao.getDetailSurat(surat.nomor)?.toModel()
                val audioFull = local?.audioFull
                    ?: ApiClient.api.getDetailSurat(surat.nomor).data.audioFull
                val url = audioFull[qariId]

                if (url == null) {
                    errorMessage = "Audio tidak tersedia untuk qari ini"
                    isBuffering = false
                    return@launch
                }

                val metadata = MediaMetadata.Builder()
                    .setTitle("${surat.nomor}. ${surat.namaLatin}")
                    .setArtist(qariNameMap[qariId] ?: "Qari")
                    .setAlbumTitle("BeQuran Murottal")
                    .build()

                val mediaItem = MediaItem.Builder()
                    .setMediaId(surat.nomor.toString())
                    .setUri(url)
                    .setMediaMetadata(metadata)
                    .build()

                withController(ctx) { mc ->
                    if (startPosMs > 0) {
                        mc.setMediaItem(mediaItem, startPosMs.toLong())
                    } else {
                        mc.setMediaItem(mediaItem)
                    }
                    mc.prepare()
                    mc.play()
                    prefs.saveMurottalState(surat.nomor, startPosMs, durationMs)
                }
            } catch (e: Exception) {
                errorMessage = "Gagal memutar audio: ${e.message}"
                isBuffering = false
            }
        }
    }

    fun togglePlayPause(
        context: Context,
        daftarSurat: List<Surat>,
        qariId: String
    ) {
        val c = controller
        if (c != null && c.mediaItemCount > 0) {
            if (c.isPlaying) {
                c.pause()
                positionMs = c.currentPosition.coerceAtLeast(0L).toInt()
                currentSurat?.let {
                    QuranPrefs(context).saveMurottalState(it.nomor, positionMs, durationMs)
                }
            } else {
                c.play()
            }
        } else {
            val target = currentSurat ?: daftarSurat.firstOrNull() ?: return
            playSurat(context, daftarSurat, target, qariId, startPosMs = positionMs)
        }
    }

    fun release() {
        controller?.let {
            it.stop()
            it.clearMediaItems()
        }
        isPlaying = false
        isBuffering = false
        positionMs = 0
        durationMs = 0
    }

    fun playPrevious(context: Context) {
        val idx = lastPlaylist.indexOfFirst { it.nomor == currentSurat?.nomor }
        if (idx > 0) {
            playSurat(context, lastPlaylist, lastPlaylist[idx - 1], lastQariId)
        }
    }

    fun playNext(context: Context) {
        val idx = lastPlaylist.indexOfFirst { it.nomor == currentSurat?.nomor }
        if (idx != -1 && idx + 1 < lastPlaylist.size) {
            playSurat(context, lastPlaylist, lastPlaylist[idx + 1], lastQariId)
        }
    }

    fun hasPrevious(): Boolean {
        val idx = lastPlaylist.indexOfFirst { it.nomor == currentSurat?.nomor }
        return idx > 0
    }

    fun hasNext(): Boolean {
        val idx = lastPlaylist.indexOfFirst { it.nomor == currentSurat?.nomor }
        return idx != -1 && idx + 1 < lastPlaylist.size
    }

    fun toggleFromNotification(context: Context) {
        if (lastPlaylist.isEmpty()) return
        togglePlayPause(context, lastPlaylist, lastQariId)
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepTimerRemainingSec = 0
            return
        }
        sleepTimerRemainingSec = minutes * 60
        sleepTimerJob = scope.launch {
            while (sleepTimerRemainingSec > 0) {
                kotlinx.coroutines.delay(1000)
                sleepTimerRemainingSec -= 1
            }
            controller?.pause()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerRemainingSec = 0
    }
}
