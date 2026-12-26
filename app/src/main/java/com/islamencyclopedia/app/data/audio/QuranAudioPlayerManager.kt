package com.islamencyclopedia.app.data.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.*
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.islamencyclopedia.app.data.db.AyahEntity
import com.islamencyclopedia.app.data.db.SurahEntity
import com.islamencyclopedia.app.data.download.ContentDownloadManager
import com.islamencyclopedia.app.data.download.ReciterInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

data class AudioPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val surahNumber: Int = 1,
    val surahName: String = "",
    val currentAyahNumber: Int = 1,
    val reciterId: String = "ar.alafasy",
    val isFullSurahStream: Boolean = false,
    val repeatAyahCount: Int = 1, // 1, 3, 5, 7, or -1 for infinite
    val repeatSurah: Boolean = false,
    val errorMessage: String? = null
)

class QuranAudioPlayerManager(
    private val context: Context,
    private val downloadManager: ContentDownloadManager
) {
    private var controller: MediaController? = null
    private var currentQueue: List<AyahEntity> = emptyList()
    private var singleAyahOnly: Boolean = false
    private var currentRepeatDone: Int = 0
    private var currentFullSurahUri: Uri? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                controller = future.get().also { ctrl ->
                    ctrl.addListener(playerListener)
                }
            }
        }, Executors.newSingleThreadExecutor())
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.value = _state.value.copy(isBuffering = playbackState == Player.STATE_BUFFERING)
            if (playbackState == Player.STATE_ENDED) {
                handleTrackCompleted()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "تعذر تشغيل التلاوة: حمّل السورة للعمل دون إنترنت أو تحقق من الشبكة"
            )
        }
    }

    fun playFullSurahAudio(surah: SurahEntity, reciter: ReciterInfo) {
        val baseUrl = reciter.surahBaseUrl ?: return
        val ctrl = controller
        if (ctrl == null) {
            connectController()
            _state.value = _state.value.copy(errorMessage = "جارٍ تهيئة مشغل الصوت، أعد المحاولة لحظة...")
            return
        }
        currentQueue = emptyList()
        singleAyahOnly = false
        val localFile = downloadManager.getLocalSurahAudioFile(reciter.id, surah.number)
        val uri = if (localFile.exists() && localFile.length() > 10_000) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse("${baseUrl}${"%03d".format(surah.number)}.mp3")
        }
        currentFullSurahUri = uri
        _state.value = _state.value.copy(
            isActive = true,
            isFullSurahStream = true,
            surahNumber = surah.number,
            surahName = "${surah.nameArabic} (ورش — ${reciter.nameArabic})",
            currentAyahNumber = 1,
            reciterId = reciter.id,
            errorMessage = null
        )
        val metadata = MediaMetadata.Builder()
            .setTitle("${surah.nameArabic} — ${reciter.nameArabic}")
            .setArtist("رواية ورش عن نافع")
            .build()
        val item = MediaItem.Builder().setUri(uri).setMediaMetadata(metadata).build()
        ctrl.setMediaItem(item)
        ctrl.prepare()
        ctrl.play()
    }

    fun playSurah(surah: SurahEntity, ayahs: List<AyahEntity>, startAyahNumber: Int, reciterId: String) {
        currentQueue = ayahs
        currentFullSurahUri = null
        singleAyahOnly = false
        currentRepeatDone = 0
        val target = ayahs.firstOrNull { it.ayahNumber == startAyahNumber } ?: ayahs.firstOrNull() ?: return
        _state.value = _state.value.copy(
            isActive = true,
            isFullSurahStream = false,
            surahNumber = surah.number,
            surahName = surah.nameArabic,
            currentAyahNumber = target.ayahNumber,
            reciterId = reciterId,
            errorMessage = null
        )
        playAyahEntity(target, reciterId, surah.nameArabic)
    }

    fun playSingleAyah(surah: SurahEntity, ayah: AyahEntity, reciterId: String) {
        currentQueue = listOf(ayah)
        currentFullSurahUri = null
        singleAyahOnly = true
        currentRepeatDone = 0
        _state.value = _state.value.copy(
            isActive = true,
            isFullSurahStream = false,
            surahNumber = surah.number,
            surahName = surah.nameArabic,
            currentAyahNumber = ayah.ayahNumber,
            reciterId = reciterId,
            errorMessage = null
        )
        playAyahEntity(ayah, reciterId, surah.nameArabic)
    }

    private fun playAyahEntity(ayah: AyahEntity, reciterId: String, surahName: String) {
        val ctrl = controller
        if (ctrl == null) {
            connectController()
            _state.value = _state.value.copy(errorMessage = "جارٍ تهيئة مشغل الصوت، أعد المحاولة لحظة...")
            return
        }
        val localFile = downloadManager.getLocalAyahAudioFile(reciterId, ayah.surahNumber, ayah.ayahNumber)
        val uri = if (localFile.exists() && localFile.length() > 1000) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse("https://cdn.islamic.network/quran/audio/128/$reciterId/${ayah.id}.mp3")
        }
        val metadata = MediaMetadata.Builder()
            .setTitle("$surahName — آية ${ayah.ayahNumber}")
            .setArtist("موسوعة الإسلام الشاملة")
            .build()
        val item = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
        ctrl.setMediaItem(item)
        ctrl.prepare()
        ctrl.play()
    }

    private fun handleTrackCompleted() {
        val st = _state.value
        if (st.isFullSurahStream) {
            if (st.repeatSurah && currentFullSurahUri != null) {
                controller?.seekTo(0)
                controller?.play()
            } else {
                _state.value = st.copy(isPlaying = false)
            }
            return
        }
        currentRepeatDone++
        val shouldRepeatAyah = st.repeatAyahCount == -1 || currentRepeatDone < st.repeatAyahCount
        val currentIdx = currentQueue.indexOfFirst { it.ayahNumber == st.currentAyahNumber }
        if (shouldRepeatAyah && currentIdx >= 0) {
            playAyahEntity(currentQueue[currentIdx], st.reciterId, st.surahName)
            return
        }
        currentRepeatDone = 0
        if (singleAyahOnly) {
            _state.value = st.copy(isPlaying = false)
            return
        }
        if (currentIdx in 0 until currentQueue.lastIndex) {
            val next = currentQueue[currentIdx + 1]
            _state.value = st.copy(currentAyahNumber = next.ayahNumber, errorMessage = null)
            playAyahEntity(next, st.reciterId, st.surahName)
        } else if (st.repeatSurah && currentQueue.isNotEmpty()) {
            val first = currentQueue.first()
            _state.value = st.copy(currentAyahNumber = first.ayahNumber, errorMessage = null)
            playAyahEntity(first, st.reciterId, st.surahName)
        } else {
            _state.value = st.copy(isPlaying = false)
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun nextAyah() {
        val st = _state.value
        val idx = currentQueue.indexOfFirst { it.ayahNumber == st.currentAyahNumber }
        if (idx in 0 until currentQueue.lastIndex) {
            currentRepeatDone = 0
            val next = currentQueue[idx + 1]
            _state.value = st.copy(currentAyahNumber = next.ayahNumber, errorMessage = null)
            playAyahEntity(next, st.reciterId, st.surahName)
        }
    }

    fun previousAyah() {
        val st = _state.value
        val idx = currentQueue.indexOfFirst { it.ayahNumber == st.currentAyahNumber }
        if (idx > 0) {
            currentRepeatDone = 0
            val prev = currentQueue[idx - 1]
            _state.value = st.copy(currentAyahNumber = prev.ayahNumber, errorMessage = null)
            playAyahEntity(prev, st.reciterId, st.surahName)
        }
    }

    fun setRepeatAyahCount(count: Int) {
        _state.value = _state.value.copy(repeatAyahCount = count)
    }

    fun toggleRepeatSurah() {
        _state.value = _state.value.copy(repeatSurah = !_state.value.repeatSurah)
    }

    fun setReciter(reciterId: String) {
        val st = _state.value
        _state.value = st.copy(reciterId = reciterId)
        val curr = currentQueue.firstOrNull { it.ayahNumber == st.currentAyahNumber }
        if (st.isActive && curr != null) {
            playAyahEntity(curr, reciterId, st.surahName)
        }
    }

    fun stop() {
        controller?.stop()
        _state.value = _state.value.copy(isActive = false, isPlaying = false, errorMessage = null)
    }
}
