package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.EpgProgramme
import com.libanon4k.tv.ui.components.initialTvFocus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FocusBrush = Brush.horizontalGradient(listOf(Color(0xFFC2185B), Color(0xFF3949AB)))
private val PaneBg = Color(0xFF101018)

/**
 * Live TV بأسلوب IBO: تصنيفات يساراً، قنوات مرقّمة في الوسط،
 * ومعاينة يميناً فيها شعار القناة والبرنامج الحالي والتالي مع شريط التقدم.
 * التركيز على تصنيف يحدّث القائمة فوراً، والضغط المطوّل على قناة يضيفها للمفضلة.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveTvScreen(
    categories: List<String>,
    channels: List<Channel>,
    epgForChannel: (String) -> List<EpgProgramme>,
    lockedGroups: Set<String>,
    loading: Boolean = false,
    loadError: String? = null,
    onRetry: () -> Unit = {},
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (Channel) -> Unit = {},
    onChannelClick: (Channel) -> Unit,
    onBack: () -> Unit,
) {
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var focusedChannel by remember { mutableStateOf<Channel?>(null) }
    val shown = remember(channels, selectedGroup, favoriteIds) {
        when (selectedGroup) {
            null -> channels
            "★ Favourite" -> channels.filter { it.id in favoriteIds }
            else -> channels.filter { it.group == selectedGroup }
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.ENGLISH) }
    val preview = focusedChannel ?: shown.firstOrNull()

    Row(Modifier.fillMaxSize().background(Color.Black)) {
        // التصنيفات
        Column(Modifier.width(300.dp).fillMaxHeight().background(PaneBg).padding(16.dp)) {
            Text("Live TV", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("${shown.size} / ${channels.size}", color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { IboCategoryRow("All Channels", selectedGroup == null, Modifier.initialTvFocus()) { selectedGroup = null } }
                item { IboCategoryRow("★ Favourite", selectedGroup == "★ Favourite") { selectedGroup = "★ Favourite" } }
                itemsIndexed(categories) { _, cat ->
                    IboCategoryRow((if (cat in lockedGroups) "🔒 " else "") + cat, selectedGroup == cat) { selectedGroup = cat }
                }
            }
        }
        // القنوات
        LazyColumn(
            Modifier.width(460.dp).fillMaxHeight().background(Color(0xFF16161F)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (shown.isEmpty()) item {
                Column(Modifier.padding(12.dp)) {
                    when {
                        loading -> Text("⏳ جارٍ تحميل القنوات من السيرفر… انتظر قليلاً",
                            color = Color(0xFFFFF176), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        !loadError.isNullOrBlank() -> {
                            Text("⚠️ لم تُحمَّل القنوات:", color = Color(0xFFFF8A80), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(loadError, color = Color.White, fontSize = 18.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("أغلق IBO Player تماماً ثم حاول مجدداً، فبعض الاشتراكات تسمح باتصال واحد فقط.",
                                color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = onRetry) { Text("إعادة المحاولة") }
                        }
                        else -> Text("No channels yet — add a playlist from the home screen.", color = Color.White, fontSize = 19.sp)
                    }
                }
            }
            itemsIndexed(shown, key = { _, ch -> ch.id + ch.streamUrl }) { index, ch ->
                var focused by remember(ch.id) { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (focused) FocusBrush else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)), RoundedCornerShape(8.dp))
                        .onFocusChanged { focused = it.isFocused; if (it.isFocused) focusedChannel = ch }
                        .combinedClickable(onClick = { onChannelClick(ch) }, onLongClick = { onToggleFavorite(ch) })
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${index + 1}", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp, modifier = Modifier.width(44.dp))
                    if (ch.logoUrl.isNotBlank()) {
                        AsyncImage(ch.logoUrl, contentDescription = null, modifier = Modifier.size(46.dp), contentScale = ContentScale.Fit)
                    } else {
                        Box(Modifier.size(46.dp).background(Color(0xFF26263A), RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                            Text("📺", fontSize = 20.sp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(ch.name, color = Color.White, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (ch.id in favoriteIds) Text("★", color = Color(0xFFFFD54F), fontSize = 18.sp)
                    if (ch.group in lockedGroups) Text("🔒", fontSize = 16.sp)
                }
            }
        }
        // المعاينة
        Column(Modifier.weight(1f).fillMaxHeight().background(Color.Black).padding(28.dp)) {
            if (preview != null) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color(0xFF1B1B28), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (preview.logoUrl.isNotBlank()) {
                        AsyncImage(preview.logoUrl, contentDescription = null,
                            modifier = Modifier.fillMaxSize().padding(48.dp), contentScale = ContentScale.Fit)
                    } else Text("📺", fontSize = 72.sp)
                }
                Spacer(Modifier.height(20.dp))
                Text(preview.name, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(preview.group, color = Color.White.copy(alpha = 0.65f), fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                val programmes = epgForChannel(preview.epgChannelId.ifBlank { preview.id })
                val nowProg = programmes.firstOrNull { it.isNow }
                val nextProg = programmes.filter { it.startEpochMs > System.currentTimeMillis() }.minByOrNull { it.startEpochMs }
                if (nowProg != null) {
                    Text("${timeFmt.format(Date(nowProg.startEpochMs))} - ${timeFmt.format(Date(nowProg.stopEpochMs))}   ${nowProg.title}",
                        color = Color.White, fontSize = 20.sp, maxLines = 2)
                    Spacer(Modifier.height(8.dp))
                    val total = (nowProg.stopEpochMs - nowProg.startEpochMs).coerceAtLeast(1)
                    val done = (System.currentTimeMillis() - nowProg.startEpochMs).coerceIn(0, total)
                    LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Color(0xFFE91E63), trackColor = Color.White.copy(alpha = 0.25f))
                }
                if (nextProg != null) {
                    Spacer(Modifier.height(12.dp))
                    Text("${timeFmt.format(Date(nextProg.startEpochMs))}   ${nextProg.title}",
                        color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp, maxLines = 2)
                }
                Spacer(Modifier.weight(1f))
                Text("OK للتشغيل • اضغط مطوّلاً على OK للمفضلة", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
            } else {
                Text("LIBANON 4K IPTV", color = Color.White.copy(alpha = 0.5f), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IboCategoryRow(name: String, selected: Boolean, modifier: Modifier = Modifier, onSelect: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text = name,
        color = Color.White, fontSize = 19.sp,
        fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth()
            .background(
                if (focused) FocusBrush else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
                RoundedCornerShape(8.dp)
            )
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onSelect() }
            .combinedClickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}
