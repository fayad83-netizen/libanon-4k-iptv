package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.EpgProgramme
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Live TV: تصنيفات على اليسار، قنوات في الوسط، وبرنامج EPG الحالي للقناة المحددة.
 * القنوات المقفلة بـ PIN لا تُفتح إلا بعد إدخال الرمز (يُمرَّر isLocked + onPinRequired من MainActivity).
 * D-pad: الأسهم تتنقل بين التصنيفات والقنوات.
 */
@Composable
fun LiveTvScreen(
    categories: List<String>,
    channels: List<Channel>,
    epgForChannel: (String) -> List<EpgProgramme>,
    lockedGroups: Set<String>,
    loading: Boolean = false,
    loadError: String? = null,
    onRetry: () -> Unit = {},
    onChannelClick: (Channel) -> Unit,
    onBack: () -> Unit,
) {
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var focusedChannel by remember { mutableStateOf<String?>(null) }
    val shown = remember(channels, selectedGroup) {
        if (selectedGroup == null) channels else channels.filter { it.group == selectedGroup }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.ENGLISH) }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Row(Modifier.fillMaxSize().padding(48.dp)) {
            // التصنيفات
            LazyColumn(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("Live TV", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    CategoryRow("All Channels", selectedGroup == null, false, Modifier.initialTvFocus()) { selectedGroup = null }
                }
                items(categories) { cat ->
                    CategoryRow(cat, selectedGroup == cat, cat in lockedGroups) { selectedGroup = cat }
                }
            }
            Spacer(Modifier.width(24.dp))
            // القنوات
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (shown.isEmpty()) item {
                    Column {
                        when {
                            loading -> Text("⏳ جارٍ تحميل القنوات من السيرفر… انتظر قليلاً",
                                color = Color(0xFFFFF176), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            !loadError.isNullOrBlank() -> {
                                Text("⚠️ لم تُحمَّل القنوات:", color = Color(0xFFFF8A80), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text(loadError, color = Color.White, fontSize = 19.sp)
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = onRetry) { Text("إعادة المحاولة") }
                            }
                            else -> Text("No channels yet — add a playlist from the home screen.", color = Color.White, fontSize = 20.sp)
                        }
                    }
                }
                items(shown) { ch ->
                    val focused = focusedChannel == ch.id
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (focused) Color(0xFF2A3FBB) else Color(0xAA0E1B6B), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .onFocusChanged { if (it.isFocused) focusedChannel = ch.id }
                            .clickable { onChannelClick(ch) }
                            .padding(12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        if (ch.logoUrl.isNotBlank()) {
                            AsyncImage(ch.logoUrl, contentDescription = null, modifier = Modifier.size(56.dp), contentScale = ContentScale.Fit)
                        } else {
                            androidx.compose.foundation.layout.Box(Modifier.size(56.dp).background(Color(0xFF16247A), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ch.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            val now = epgForChannel(ch.epgChannelId.ifBlank { ch.id }).firstOrNull { it.isNow }
                            Text(now?.let { "${timeFmt.format(Date(it.startEpochMs))} — ${it.title}" } ?: ch.group,
                                color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
                        }
                        if (ch.group in lockedGroups) Text("🔒", color = Color.White, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(name: String, selected: Boolean, locked: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text = (if (locked) "🔒 " else "") + name,
        color = Color.White, fontSize = 20.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        modifier = modifier.fillMaxWidth()
            .background(if (selected || focused) Color(0xFF2A3FBB) else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(12.dp)
    )
}
