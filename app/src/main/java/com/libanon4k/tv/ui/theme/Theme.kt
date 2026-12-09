package com.libanon4k.tv.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.libanon4k.tv.data.model.AppTheme

/**
 * ألوان LIBANON 4K — مطابقة لصورة التصميم المرفقة:
 * أزرق داكن #0A1A5A / #16247A، توهج بنفسجي، أحمر #E53935، نص أبيض.
 * 3 سمات يختار منها المستخدم في الإعدادات (Dark / Light / Blue).
 */
object LibanonColors {
    val NavyDeep = Color(0xFF050D33)      // خلفية داكنة
    val Navy = Color(0xFF0A1A5A)          // #0A1A5A — لون التصميم الأساسي
    val NavyLight = Color(0xFF16247A)     // #16247A
    val NavyCard = Color(0xFF1B2A8A)
    val CardGradientTop = Color(0xFF2A3FBB)
    val CardGradientBottom = Color(0xFF0E1B6B)
    val PurpleGlow = Color(0xFF8B5CF6)
    val PurpleBorder = Color(0xFFB388FF)
    val Red = Color(0xFFE53935)           // #E53935 — زر التشغيل والـ 4K
    val RedDark = Color(0xFFB71C1C)
    val Green = Color(0xFF2E7D32)         // نجوم IPTV + Connected
    val GreenBright = Color(0xFF4CAF50)
    val White = Color.White
    val TextMuted = Color(0xFFB0BEC5)
    val PillBlue = Color(0xFF1A2A7A)
}

private val DarkScheme = darkColorScheme(
    primary = LibanonColors.NavyLight,
    secondary = LibanonColors.PurpleGlow,
    tertiary = LibanonColors.Red,
    background = LibanonColors.NavyDeep,
    surface = LibanonColors.Navy,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
)
private val LightScheme = lightColorScheme(
    primary = LibanonColors.NavyLight,
    secondary = LibanonColors.PurpleGlow,
    tertiary = LibanonColors.Red,
    background = Color(0xFFF5F7FF),
    surface = Color.White,
    onBackground = Color(0xFF0A1A5A),
    onSurface = Color(0xFF0A1A5A),
)
private val BlueScheme = darkColorScheme(
    primary = Color(0xFF1565C0),
    secondary = Color(0xFF42A5F5),
    tertiary = LibanonColors.Red,
    background = Color(0xFF0D1B4C),
    surface = Color(0xFF14307A),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun LibanonTheme(theme: AppTheme = AppTheme.DARK, content: @Composable () -> Unit) {
    val scheme = when (theme) {
        AppTheme.DARK -> DarkScheme
        AppTheme.LIGHT -> LightScheme
        AppTheme.BLUE -> BlueScheme
    }
    androidx.compose.material3.MaterialTheme(colorScheme = scheme, content = content)
}
