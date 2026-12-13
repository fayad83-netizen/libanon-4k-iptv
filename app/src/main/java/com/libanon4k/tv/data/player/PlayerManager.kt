package com.libanon4k.tv.data.player

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * غلاف ExoPlayer (Media3):
 * - يدعم HLS (.m3u8) و DASH و TS / MP4 تلقائياً عبر MediaItem.fromUri
 * - اختيار مسار الصوت والترجمة، نسبة العرض (ResizeMode)، استئناف من موضع محفوظ
 * - يُحرَّر عند مغادرة شاشة التشغيل (release)
 */
class PlayerManager(
    context: Context,
    bufferSeconds: Int = 30,
    subtitlesDefault: Boolean = true,
) {

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setMediaSourceFactory(
            androidx.media3.exoplayer.source.DefaultMediaSourceFactory(
                androidx.media3.datasource.DefaultHttpDataSource.Factory()
                    .setUserAgent("IPTVSmartersPlayer")
                    .setAllowCrossProtocolRedirects(true)
            )
        )
        .setLoadControl(
            androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    bufferSeconds * 1000,
                    bufferSeconds * 2000,
                    2_500,
                    5_000,
                )
                .build()
        )
        .build().apply {
            playWhenReady = true
            if (!subtitlesDefault) {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            }
        }

    val exoPlayer: ExoPlayer get() = player

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs

    /**
     * آخر خطأ تشغيل بصيغة آمنة للعرض: رمز الخطأ ورمز HTTP فقط.
     * لا نضمّن رابط البث أبداً لأنه يحتوي بيانات الدخول.
     */
    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { _isPlaying.value = isPlaying }
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) _isPlaying.value = false
        }
        override fun onPlayerError(error: PlaybackException) {
            _isPlaying.value = false
            val httpCode = generateSequence<Throwable>(error) { it.cause }
                .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                .firstOrNull()?.responseCode
            _playbackError.value = buildString {
                append(error.errorCodeName)
                if (httpCode != null) append(" (HTTP ").append(httpCode).append(')')
            }
        }
    }

    init { player.addListener(listener) }

    fun play(url: String, startPositionMs: Long = 0L, title: String = "") {
        _playbackError.value = null
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder().setTitle(title).build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        if (startPositionMs > 0) player.seekTo(startPositionMs)
        player.play()
    }

    /** إيقاف البث وتحرير اتصال السيرفر فوراً (مهم قبل فتح ملء الشاشة: اشتراكات كثيرة تسمح باتصال واحد) */
    fun stop() {
        player.stop()
        player.clearMediaItems()
        _isPlaying.value = false
    }

    fun pause() = player.pause()
    fun stop() { player.stop(); player.clearMediaItems() }
    fun resume() = player.play()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun seekForward(ms: Long = 10_000) = player.seekTo((player.currentPosition + ms).coerceAtMost(player.duration.coerceAtLeast(0)))
    fun seekBack(ms: Long = 10_000) = player.seekTo((player.currentPosition - ms).coerceAtLeast(0))

    fun currentPosition(): Long = player.currentPosition
    fun duration(): Long = player.duration.takeIf { it > 0 } ?: 0L

    /** نسبة العرض: Fit / Fill / Zoom — عبر VideoSize / ResizeMode في واجهة Compose */
    enum class AspectRatio { FIT, FILL, ZOOM }

    /** اختيار مسار صوت حسب اللغة (مثل "eng" أو "ara") — إن وُجد */
    fun selectAudioLanguage(language: String) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(language)
            .build()
    }

    fun selectSubtitleLanguage(language: String?) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredTextLanguage(language)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, language == null)
            .build()
    }

    fun availableAudioLanguages(): List<String> {
        return player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_AUDIO }
            .flatMap { group -> (0 until group.length).mapNotNull { group.getTrackFormat(it).language } }
            .distinct()
    }

    fun availableSubtitleLanguages(): List<String> {
        return player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_TEXT }
            .flatMap { group -> (0 until group.length).mapNotNull { group.getTrackFormat(it).language } }
            .distinct()
    }

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
