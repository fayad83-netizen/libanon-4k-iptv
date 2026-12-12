package com.libanon4k.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.ui.theme.LibanonColors
import kotlinx.coroutines.delay

/**
 * التركيز الابتدائي لشاشات التلفاز: كل شاشة تحتاج عنصراً مركّزاً عند فتحها،
 * وإلا قد لا يستجيب الريموت. نعيد المحاولة عند حصول النافذة على التركيز،
 * كما في الشاشة الرئيسية، لأن الطلب الأول قد يضيع عند التشغيل البارد.
 */
@Composable
fun Modifier.initialTvFocus(): Modifier {
    val focusRequester = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            var done = false
            repeat(8) {
                if (!done) {
                    done = focusRequester.requestFocus()
                    if (!done) delay(300)
                }
            }
        }
    }
    return this.focusRequester(focusRequester)
}

/**
 * مكوّنات مشتركة لتصميم LIBANON 4K — مرسومة بـ Canvas حتى تطابق الصورة
 * بدون الحاجة لملفات صور خارجية.
 */

// ---- أيقونة التلفاز مع زر تشغيل أحمر (شعار + بطاقة LIVE TV) ----
@Composable
fun TvPlayIcon(size: Dp, strokeWidth: Float = 10f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        // هوائي
        drawLine(Color.White, Offset(w * 0.32f, h * 0.22f), Offset(w * 0.48f, h * 0.02f), strokeWidth = strokeWidth * 0.7f)
        drawLine(Color.White, Offset(w * 0.62f, h * 0.22f), Offset(w * 0.48f, h * 0.02f), strokeWidth = strokeWidth * 0.7f)
        // جسم التلفاز
        drawRoundRect(Color.White, Offset(w * 0.05f, h * 0.24f), Size(w * 0.9f, h * 0.72f),
            CornerRadius(w * 0.10f, w * 0.10f), style = Stroke(width = strokeWidth))
        // زر تشغيل أحمر
        val cx = w * 0.50f; val cy = h * 0.60f; val s = w * 0.16f
        drawPath(Path().apply {
            moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s, cy); lineTo(cx - s * 0.6f, cy + s); close()
        }, LibanonColors.Red)
    }
}

// ---- لوحة تصوير (أفلام) ----
@Composable
fun ClapperIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(Color.White, Offset(w * 0.05f, h * 0.28f), Size(w * 0.9f, h * 0.66f),
            CornerRadius(w * 0.08f, w * 0.08f), style = Stroke(width = strokeWidth))
        // الجزء العلوي المائل
        drawLine(Color.White, Offset(w * 0.05f, h * 0.28f), Offset(w * 0.95f, h * 0.10f), strokeWidth = strokeWidth)
        drawLine(Color.White, Offset(w * 0.05f, h * 0.46f), Offset(w * 0.95f, h * 0.28f), strokeWidth = strokeWidth)
        // خطوط اللوحة
        for (i in 1..3) {
            val x = w * (0.15f + i * 0.22f)
            drawLine(Color.White, Offset(x, h * 0.44f), Offset(x + w * 0.08f, h * 0.28f), strokeWidth = strokeWidth * 0.8f)
        }
        val cx = w * 0.50f; val cy = h * 0.68f; val s = w * 0.13f
        drawPath(Path().apply {
            moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s, cy); lineTo(cx - s * 0.6f, cy + s); close()
        }, LibanonColors.Red)
    }
}

// ---- شريط فيلم (مسلسلات) ----
@Composable
fun FilmStripIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(Color.White, Offset(w * 0.08f, h * 0.12f), Size(w * 0.84f, h * 0.76f),
            CornerRadius(w * 0.08f, w * 0.08f), style = Stroke(width = strokeWidth))
        // ثقوب جانبية
        for (i in 0..3) {
            val y = h * (0.22f + i * 0.18f)
            drawRoundRect(Color.White, Offset(w * 0.13f, y), Size(w * 0.10f, h * 0.10f), CornerRadius(4f, 4f))
            drawRoundRect(Color.White, Offset(w * 0.77f, y), Size(w * 0.10f, h * 0.10f), CornerRadius(4f, 4f))
        }
        val cx = w * 0.50f; val cy = h * 0.50f; val s = w * 0.14f
        drawPath(Path().apply {
            moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s, cy); lineTo(cx - s * 0.6f, cy + s); close()
        }, LibanonColors.Red)
    }
}

// ---- ساعة مع سهم إعادة (Catch Up) ----
@Composable
fun HistoryIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val cx = w * 0.52f; val cy = h * 0.52f; val r = w * 0.36f
        // قوس الساعة (مفتوح من الأعلى)
        drawArc(Color.White, startAngle = -40f, sweepAngle = 300f, useCenter = false,
            topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeWidth))
        // سهم في الأعلى
        drawPath(Path().apply {
            moveTo(cx - r * 0.55f, cy - r - h * 0.02f)
            lineTo(cx - r * 0.05f, cy - r - h * 0.14f)
            lineTo(cx + r * 0.15f, cy - r + h * 0.06f); close()
        }, Color.White)
        // عقربا الساعة باللون الأحمر
        drawLine(LibanonColors.Red, Offset(cx, cy), Offset(cx, cy - r * 0.55f), strokeWidth = strokeWidth)
        drawLine(LibanonColors.Red, Offset(cx, cy), Offset(cx + r * 0.35f, cy + r * 0.15f), strokeWidth = strokeWidth)
    }
}

// ---- علم لبنان مرسوم (أحمر / أبيض / أحمر + أرزة خضراء مبسطة) ----
@Composable
fun LebanonFlag(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        // شرائط العلم
        drawRect(Color(0xFFED1C24), Offset(0f, 0f), Size(w, h * 0.25f))
        drawRect(Color.White, Offset(0f, h * 0.25f), Size(w, h * 0.50f))
        drawRect(Color(0xFFED1C24), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
        // أرزة خضراء قائمة: قمم الطبقات في الأعلى وقواعدها في الأسفل
        // (كانت مقلوبة: القمة أسفل القاعدة فظهرت الأرزة رأساً على عقب)
        val cx = w * 0.5f
        val green = Color(0xFF007A3D)
        val layers = listOf(
            Triple(0.33f, 0.16f, 0.47f), Triple(0.41f, 0.21f, 0.56f), Triple(0.49f, 0.26f, 0.65f)
        )
        layers.forEach { (apex, halfW, base) ->
            drawPath(Path().apply {
                moveTo(cx, h * apex)
                lineTo(cx + w * halfW, h * base)
                lineTo(cx - w * halfW, h * base); close()
            }, green)
        }
        // جذع الأرزة أسفل الطبقات
        drawRect(green, Offset(cx - w * 0.015f, h * 0.65f), Size(w * 0.03f, h * 0.07f))
        // تموّج خفيف: خطوط ظل مائلة شفافة
        drawRect(Color(0x22000000), Offset(0f, 0f), Size(w * 0.18f, h))
    }
}

/** خلفية الشاشة الرئيسية: كحلي داكن + علم لبنان على اليمين يتلاشى نحو اليسار */
@Composable
fun LibanonBackground(modifier: Modifier = Modifier) {
    Box(modifier.background(
        Brush.verticalGradient(listOf(LibanonColors.NavyDeep, LibanonColors.Navy, LibanonColors.NavyDeep))
    )) {
        // العلم يأخذ الثلث الأيمن
        Box(Modifier.align(Alignment.CenterEnd).fillMaxSize(0.62f)) {
            LebanonFlag(Modifier.fillMaxSize())
            // تدرّج يدمج العلم مع الخلفية من اليسار فقط، دون تلوين الشريط الأبيض
            Box(Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to LibanonColors.NavyDeep,
                    0.35f to Color.Transparent,
                    1f to Color.Transparent
                )
            ))
            // تعتيم خفيف جداً فوق العلم ليبقى النص مقروءاً دون تغيير ألوانه
            Box(Modifier.fillMaxSize().background(Color(0x14050D33)))
        }
    }
}

/** زر الحبوب العلوي (ADD PLAYLIST / CHANGE SERVER / SETTINGS) */
@Composable
fun PillButton(
    text: String,
    focused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    leading: @Composable (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .shadow(if (focused) 12.dp else 0.dp, shape)
            .clip(shape)
            .background(
                if (focused) Brush.horizontalGradient(listOf(LibanonColors.NavyLight, LibanonColors.PurpleGlow))
                else Brush.horizontalGradient(listOf(LibanonColors.PillBlue, LibanonColors.Navy))
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) LibanonColors.PurpleBorder else Color(0xFF3D4FB0),
                shape = shape
            )
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable { onClick() }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            if (leading != null) Spacer(Modifier.width(8.dp))
            Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

/** بطاقة رئيسية كبيرة (LIVE TV / MOVIES / TV SERIES / CATCH UP) */
@Composable
fun HomeCard(
    title: String,
    focused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .shadow(if (focused) 24.dp else 8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(LibanonColors.CardGradientTop, LibanonColors.CardGradientBottom)
                )
            )
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) LibanonColors.PurpleBorder else Color(0xFF2E3FA0),
                shape = shape
            )
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable { onClick() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon()
            Spacer(Modifier.height(20.dp))
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            // خط سفلي مضيء عند التركيز (كما في الصورة تحت LIVE TV)
            Box(
                Modifier
                    .width(90.dp).height(4.dp)
                    .background(
                        if (focused) LibanonColors.PurpleBorder else Color.Transparent,
                        RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}
