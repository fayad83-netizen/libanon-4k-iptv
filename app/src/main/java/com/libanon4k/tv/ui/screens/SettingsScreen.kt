package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.data.model.AppTheme
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * الإعدادات — موسّعة:
 * المظهر (سمة + ساعة)، التشغيل (بفر + ترجمة)، بدء التشغيل (شاشة البداية
 * + تحميل آخر قائمة)، الرقابة الأبوية، البيانات (مسح المفضلة/السجل/الكاش)،
 * معلومات الجهاز والإصدار. كل خيار محفوظ ويُطبَّق فعلياً.
 */
@Composable
fun SettingsScreen(
    currentTheme: AppTheme,
    parentalLockEnabled: Boolean,
    parentalPin: String,
    lockedCategories: List<String>,
    bufferSeconds: Int,
    subtitlesDefault: Boolean,
    clock24h: Boolean,
    startScreen: String,
    autoLoadLastPlaylist: Boolean,
    versionName: String,
    onThemeChange: (AppTheme) -> Unit,
    onLockEnabledChange: (Boolean) -> Unit,
    onPinChange: (String) -> Unit,
    onUnlockCategory: (String) -> Unit,
    onBufferChange: (Int) -> Unit,
    onSubtitlesDefaultChange: (Boolean) -> Unit,
    onClock24hChange: (Boolean) -> Unit,
    onStartScreenChange: (String) -> Unit,
    onAutoLoadChange: (Boolean) -> Unit,
    onClearFavoritesAndHistory: () -> Unit,
    onClearCache: () -> Unit,
    onDeviceInfo: () -> Unit,
    onBack: () -> Unit,
) {
    var pinInput by remember { mutableStateOf(parentalPin) }
    var buffer by remember { mutableStateOf(bufferSeconds) }
    var subs by remember { mutableStateOf(subtitlesDefault) }
    var clock24 by remember { mutableStateOf(clock24h) }
    var start by remember { mutableStateOf(startScreen) }
    var autoLoad by remember { mutableStateOf(autoLoadLastPlaylist) }
    var lockOn by remember { mutableStateOf(parentalLockEnabled) }
    var notice by remember { mutableStateOf("") }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 40.dp)) {
            item {
                Text("Settings", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                if (notice.isNotBlank()) Text(notice, color = Color(0xFFFFF176), fontSize = 18.sp)
            }
            item { SectionTitle("Appearance") }
            item {
                Text("Theme", color = Color.White, fontSize = 20.sp)
                Row {
                    AppTheme.entries.forEachIndexed { index, t ->
                        Button(
                            onClick = { onThemeChange(t) },
                            modifier = if (index == 0) Modifier.initialTvFocus() else Modifier
                        ) { Text(if (t == currentTheme) "● ${t.label}" else t.label) }
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    Text("Clock format:  ", color = Color.White, fontSize = 20.sp)
                    Button(onClick = { clock24 = true; onClock24hChange(true) }) {
                        Text(if (clock24) "● 24h" else "24h")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { clock24 = false; onClock24hChange(false) }) {
                        Text(if (!clock24) "● 12h" else "12h")
                    }
                }
            }
            item { SectionTitle("Playback") }
            item {
                Text("Buffer (larger = less freezing, slower start)", color = Color.White, fontSize = 20.sp)
                Row {
                    listOf(10, 30, 60).forEach { sec ->
                        Button(onClick = { buffer = sec; onBufferChange(sec) }) {
                            Text(if (buffer == sec) "● ${sec}s" else "${sec}s")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { subs = !subs; onSubtitlesDefaultChange(subs) }) {
                    Text(if (subs) "Subtitles by default: ON" else "Subtitles by default: OFF")
                }
            }
            item { SectionTitle("Startup") }
            item {
                Row {
                    Text("Open on start:  ", color = Color.White, fontSize = 20.sp)
                    Button(onClick = { start = "HOME"; onStartScreenChange("HOME") }) {
                        Text(if (start == "HOME") "● Home" else "Home")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { start = "LIVE"; onStartScreenChange("LIVE") }) {
                        Text(if (start == "LIVE") "● Live TV" else "Live TV")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { autoLoad = !autoLoad; onAutoLoadChange(autoLoad) }) {
                    Text(if (autoLoad) "Auto-load last playlist: ON" else "Auto-load last playlist: OFF")
                }
            }
            item { SectionTitle("Parental Control") }
            item {
                Button(onClick = { lockOn = !lockOn; onLockEnabledChange(lockOn) }) {
                    Text(if (lockOn) "Parental lock: ON (tap to disable)" else "Parental lock: OFF (tap to enable)")
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    pinInput,
                    { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                    label = { Text("Parental PIN (4 digits)") }
                )
                Button(onClick = { onPinChange(pinInput); notice = "PIN saved" }) { Text("Save PIN") }
                Spacer(Modifier.height(12.dp))
                Text("Locked categories:", color = Color.White, fontSize = 18.sp)
                lockedCategories.forEach { cat ->
                    Row {
                        Text("🔒 $cat", color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Button(onClick = { onUnlockCategory(cat) }) { Text("Unlock") }
                    }
                }
            }
            item { SectionTitle("Data") }
            item {
                Row {
                    Button(onClick = { onClearFavoritesAndHistory(); notice = "Favorites & history cleared" }) {
                        Text("Clear favorites & history")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onClearCache(); notice = "Cache cleared" }) {
                        Text("Clear image cache")
                    }
                }
            }
            item { SectionTitle("About") }
            item {
                Text("Libanon 4K IPTV — version $versionName", color = Color.White, fontSize = 19.sp)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onDeviceInfo) { Text("Device Information & Activation") }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back") }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(26.dp))
    Text(text, color = Color(0xFF9DB4FF), fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
}
