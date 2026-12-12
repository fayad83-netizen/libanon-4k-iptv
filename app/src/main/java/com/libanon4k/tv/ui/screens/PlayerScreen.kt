package com.libanon4k.tv.ui.screens

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.libanon4k.tv.data.player.PlayerManager
import com.libanon4k.tv.data.prefs.SettingsStore
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * شاشة التشغيل — ExoPlayer (Media3):
 * - تشغيل HLS/DASH/TS/MP4، استئناف من موضع محفوظ (Continue Watching)
 * - اختيار مسار الصوت والترجمة، نسبة العرض (Fit/Fill)، تقديم/ترجيع 10 ثوانٍ
 * - عند الخروج يُحفظ الموضع عبر onExit(positionMs, durationMs)
 */
@Composable
fun PlayerScreen(
    streamUrl: String,
    title: String,
    startPositionMs: Long,
    onExit: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember {
        val settings = SettingsStore(context)
        PlayerManager(context, settings.bufferSeconds, settings.subtitlesDefault)
    }
    var aspect by remember { mutableStateOf(PlayerManager.AspectRatio.FIT) }
    var showControls by remember { mutableStateOf(false) }
    var audioLangs by remember { mutableStateOf<List<String>>(emptyList()) }
    var subLangs by remember { mutableStateOf<List<String>>(emptyList()) }

    DisposableEffect(streamUrl) {
        manager.play(streamUrl, startPositionMs, title)
        onDispose {
            val pos = manager.currentPosition()
            val dur = manager.duration()
            onExit(pos, dur)
            manager.release()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = manager.exoPlayer
                    useController = false // تحكم مخصص بزر D-pad بدلاً من واجهة ExoPlayer الافتراضية
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { view ->
                view.resizeMode = when (aspect) {
                    PlayerManager.AspectRatio.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    PlayerManager.AspectRatio.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    PlayerManager.AspectRatio.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        // شريط تحكم بسيط يظهر عند الضغط على OK (يُبسَّط هنا بزر دائم في الأسفل عند التركيز)
        Column(Modifier.align(Alignment.BottomCenter).padding(24.dp)) {
            Text(title, color = Color.White, fontSize = 22.sp)
            Row {
                Button(onClick = { manager.seekBack() }) { Text("⏪ -10s") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { if (manager.exoPlayer.isPlaying) manager.pause() else manager.resume() }, modifier = Modifier.initialTvFocus()) { Text("⏯ Play/Pause") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { manager.seekForward() }) { Text("+10s ⏩") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    aspect = when (aspect) {
                        PlayerManager.AspectRatio.FIT -> PlayerManager.AspectRatio.FILL
                        PlayerManager.AspectRatio.FILL -> PlayerManager.AspectRatio.ZOOM
                        PlayerManager.AspectRatio.ZOOM -> PlayerManager.AspectRatio.FIT
                    }
                }) { Text("Aspect: $aspect") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    audioLangs = manager.availableAudioLanguages()
                    subLangs = manager.availableSubtitleLanguages()
                    showControls = !showControls
                }) { Text("Audio / Subs") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onBack) { Text("Exit") }
            }
            if (showControls) {
                Text("Audio tracks: ${audioLangs.joinToString(", ").ifBlank { "—" }}", color = Color.White)
                Text("Subtitles: ${subLangs.joinToString(", ").ifBlank { "—" }} — tap a language in Settings to set a preference.", color = Color.White)
                Row {
                    audioLangs.forEach { lang ->
                        Button(onClick = { manager.selectAudioLanguage(lang) }) { Text(lang) }
                        Spacer(Modifier.width(8.dp))
                    }
                    subLangs.forEach { lang ->
                        Button(onClick = { manager.selectSubtitleLanguage(lang) }) { Text("Sub: $lang") }
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(onClick = { manager.selectSubtitleLanguage(null) }) { Text("Subs Off") }
                }
            }
        }
    }
}
