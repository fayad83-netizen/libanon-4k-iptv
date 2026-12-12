package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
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
    clock24h: Boolean = true,
    loading: Boolean = false,
    loadError: String? = null,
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
    val timeText = remember(now, clock24h) {
        SimpleDateFormat(if (clock24h) "HH:mm" else "hh:mm a", Locale.ENGLISH).format(Date(now))
    }
    val dateText = remember(now) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH).format(Date(now))
    }

    var focusedPill by remember { mutableStateOf(-1) }
    var focusedCard by remember { mutableStateOf(-1) }
    // عدّاد للعناصر المركّزة حالياً: إذا صار صفراً فلا عنصر مركّز، وأي زر
    // اتجاه يضيع. نستخدمه في شبكة الأمان أدناه لإعادة التركيز إلى LIVE TV.
    var focusedCount by remember { mutableIntStateOf(0) }
    val trackFocus: (Boolean) -> Unit = { gained ->
        focusedCount = (focusedCount + if (gained) 1 else -1).coerceAtLeast(0)
    }
    val liveTvFocus = remember { FocusRequester() }

    // التركيز الافتراضي على LIVE TV عند فتح الشاشة.
    // على التلفاز الحقيقي قد يفشل الطلب الأول: عند التشغيل البارد تكون النافذة
    // لم تأخذ التركيز بعد، فيضيع طلب التركيز الوحيد ولا يستجيب الريموت لأي زر.
    // لذلك نعيد المحاولة كلما استعادت النافذة التركيز، حتى 8 مرات.
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            var done = false
            repeat(8) {
                if (!done) {
                    done = liveTvFocus.requestFocus()
                    if (!done) delay(300)
                }
            }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .onPreviewKeyEvent { event ->
                // شبكة أمان: إذا لم يكن أي عنصر مركّزاً وضغط المستخدم زر اتجاه
                // أو OK، أعد التركيز إلى LIVE TV بدل أن يضيع الزر بلا أثر.
                if (event.type == KeyEventType.KeyDown && focusedCount == 0 &&
                    (event.key == Key.DirectionUp || event.key == Key.DirectionDown ||
                        event.key == Key.DirectionLeft || event.key == Key.DirectionRight ||
                        event.key == Key.DirectionCenter || event.key == Key.Enter)
                ) {
                    liveTvFocus.requestFocus()
                    true
                } else false
            }
    ) {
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
                PillButton("ADD PLAYLIST", focusedPill == 0, { focused -> if (focused) focusedPill = 0 else if (focusedPill == 0) focusedPill = -1; trackFocus(focused) }, onAddPlaylist)
                PillButton("CHANGE SERVER", focusedPill == 1, { focused -> if (focused) focusedPill = 1 else if (focusedPill == 1) focusedPill = -1; trackFocus(focused) }, onChangeServer)
                PillButton("SETTINGS", focusedPill == 2, { focused -> if (focused) focusedPill = 2 else if (focusedPill == 2) focusedPill = -1; trackFocus(focused) }, onSettings,
                    leading = { Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)) })
            }

            // ===== البطاقات الأربع =====
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                val cardModifier = Modifier.weight(1f).height(260.dp)
                HomeCard("LIVE TV", focusedCard == 0, { focused -> if (focused) focusedCard = 0 else if (focusedCard == 0) focusedCard = -1; trackFocus(focused) }, onLiveTv,
                    modifier = cardModifier.focusRequester(liveTvFocus)) { TvPlayIcon(size = 92.dp) }
                HomeCard("MOVIES", focusedCard == 1, { focused -> if (focused) focusedCard = 1 else if (focusedCard == 1) focusedCard = -1; trackFocus(focused) }, onMovies,
                    modifier = cardModifier) { ClapperIcon(size = 92.dp) }
                HomeCard("TV SERIES", focusedCard == 2, { focused -> if (focused) focusedCard = 2 else if (focusedCard == 2) focusedCard = -1; trackFocus(focused) }, onSeries,
                    modifier = cardModifier) { FilmStripIcon(size = 92.dp) }
                HomeCard("CATCH UP", focusedCard == 3, { focused -> if (focused) focusedCard = 3 else if (focusedCard == 3) focusedCard = -1; trackFocus(focused) }, onCatchUp,
                    modifier = cardModifier) { HistoryIcon(size = 92.dp) }
            }

            // حالة تحميل القائمة / خطأ الاتصال بالسيرفر
            if (loading) {
                Text("⏳ جارٍ تحميل القنوات من السيرفر… انتظر قليلاً",
                    color = Color(0xFFFFF176), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            } else if (!loadError.isNullOrBlank()) {
                Text("⚠️ لم تُحمَّل القنوات: $loadError",
                    color = Color(0xFFFF8A80), fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
