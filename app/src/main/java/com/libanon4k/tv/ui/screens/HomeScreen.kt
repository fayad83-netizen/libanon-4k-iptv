package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.ui.components.ClapperIcon
import com.libanon4k.tv.ui.components.FilmStripIcon
import com.libanon4k.tv.ui.components.HistoryIcon
import com.libanon4k.tv.ui.components.HomeCard
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.PillButton
import com.libanon4k.tv.ui.components.TvPlayIcon
import com.libanon4k.tv.ui.theme.LibanonColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * الشاشة الرئيسية — نسخة طبق الأصل من تصميم LIBANON 4K IPTV المرفق:
 * - خلفية كحلية + علم لبنان متموّج على اليمين
 * - الشعار أعلى اليسار: تلفاز + LIBANON 4K (الأحمر) و ★ IPTV ★
 * - الساعة والتاريخ الحيّان أعلى اليمين
 * - 3 أزرار حبوب: ADD PLAYLIST / CHANGE SERVER / SETTINGS
 * - 4 بطاقات كبيرة: LIVE TV / MOVIES / TV SERIES / CATCH UP
 * - شريط سفلي: Welcome / Connected / Expire
 * التنقل بالكامل بـ D-pad: التركيز يتحرك بين الأزرار والبطاقات، والبطاقة
 * المركّزة تتوهج بإطار بنفسجي (كما في الصورة).
 */
@Composable
fun HomeScreen(
    isConnected: Boolean,
    expiryText: String, // مثال "30/05/2026" — من Xtream عند توفره، وإلا من الفترة التجريبية
    isTrialExpiry: Boolean = true, // true = التاريخ المعروض فترة تجريبية فقط (مع M3U)، وليس تاريخ اشتراك
    onAddPlaylist: () -> Unit,
    onChangeServer: () -> Unit,
    onSettings: () -> Unit,
    onLiveTv: () -> Unit,
    onMovies: () -> Unit,
    onSeries: () -> Unit,
    onCatchUp: () -> Unit,
    onDeviceInfo: () -> Unit = {},
) {
    // ساعة حية تتحدث كل ثانية
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val timeText = remember(now) {
        SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date(now))
    }
    val dateText = remember(now) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH).format(Date(now))
    }

    var focusedPill by remember { mutableStateOf(-1) }
    var focusedCard by remember { mutableStateOf(0) }
    val liveTvFocus = remember { FocusRequester() }

    // التركيز الافتراضي على LIVE TV عند فتح الشاشة
    LaunchedEffect(Unit) { liveTvFocus.requestFocus() }

    Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())

        Column(
            Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ===== الأعلى: الشعار + الساعة =====
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // الشعار
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TvPlayIcon(size = 96.dp)
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LIBANON ", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("4K", color = LibanonColors.Red, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(52.dp).height(2.dp).background(Color.White.copy(alpha = 0.7f)))
                            Text("  ★ ", color = LibanonColors.GreenBright, fontSize = 18.sp)
                            Text("IPTV", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp)
                            Text(" ★  ", color = LibanonColors.GreenBright, fontSize = 18.sp)
                            Box(Modifier.width(52.dp).height(2.dp).background(Color.White.copy(alpha = 0.7f)))
                        }
                    }
                }
                // الساعة والتاريخ (ديناميكي)
                Column(horizontalAlignment = Alignment.End) {
                    Text(timeText, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                    Text(dateText, color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp)
                }
            }

            // ===== أزرار الحبوب =====
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                PillButton("ADD PLAYLIST", focusedPill == 0, { if (it) focusedPill = 0 }, onAddPlaylist)
                PillButton("CHANGE SERVER", focusedPill == 1, { if (it) focusedPill = 1 }, onChangeServer)
                PillButton("SETTINGS", focusedPill == 2, { if (it) focusedPill = 2 }, onSettings,
                    leading = { Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)) })
            }

            // ===== البطاقات الأربع =====
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                val cardModifier = Modifier.weight(1f).height(260.dp)
                HomeCard("LIVE TV", focusedCard == 0, { if (it) focusedCard = 0 }, onLiveTv,
                    modifier = cardModifier.focusRequester(liveTvFocus)) { TvPlayIcon(size = 92.dp) }
                HomeCard("MOVIES", focusedCard == 1, { if (it) focusedCard = 1 }, onMovies,
                    modifier = cardModifier) { ClapperIcon(size = 92.dp) }
                HomeCard("TV SERIES", focusedCard == 2, { if (it) focusedCard = 2 }, onSeries,
                    modifier = cardModifier) { FilmStripIcon(size = 92.dp) }
                HomeCard("CATCH UP", focusedCard == 3, { if (it) focusedCard = 3 }, onCatchUp,
                    modifier = cardModifier) { HistoryIcon(size = 92.dp) }
            }

            // ===== الشريط السفلي =====
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF64B5F6), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Welcome to Libanon4K IPTV", color = Color.White, fontSize = 17.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wifi, contentDescription = null,
                        tint = if (isConnected) LibanonColors.GreenBright else Color.Gray, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isConnected) "Connected" else "Disconnected",
                        color = if (isConnected) LibanonColors.GreenBright else Color.Gray, fontSize = 17.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Expire: $expiryText", color = Color.White, fontSize = 17.sp)
                }
            }
            // توضيح داخل التطبيق: مع رابط M3U، تاريخ الانتهاء فترة تجريبية فقط
            if (isTrialExpiry) {
                Text(
                    "مع رابط M3U: تاريخ الانتهاء فترة تجريبية فقط — تاريخ الاشتراك يظهر بعد تسجيل دخول Xtream",
                    color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
