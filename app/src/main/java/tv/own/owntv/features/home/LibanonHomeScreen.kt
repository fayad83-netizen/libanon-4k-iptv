package tv.own.owntv.features.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.own.owntv.R
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import tv.own.owntv.core.nav.MainSection
import tv.own.owntv.features.settings.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Libanon 4K IPTV home screen — the owner's reference design (dark navy,
 * Lebanese flag on the right, LIBANON 4K IPTV logo, clock top-right,
 * ADD PLAYLIST / CHANGE SERVER / SETTINGS pills, four large cards
 * LIVE TV / MOVIES / TV SERIES / CATCH UP, bottom status bar), drawn with
 * Canvas so it needs no image assets. Cards and pills drive OwnTV's own
 * sections; the rest of OwnTV (live categories + channel list + preview,
 * movies/series rails + poster grids, guide/catch-up) is unchanged.
 *
 * Layout direction is forced LTR: the design is fixed and an Arabic (RTL)
 * TV language would otherwise mirror the flag, logo and card order.
 */
private object LibanonColors {
    val NavyDeep = Color(0xFF02061F)
    val Navy = Color(0xFF050E36)
    val NavyLight = Color(0xFF0B1B57)
    val CardGradientTop = Color(0xFF0C1A52)
    val CardGradientBottom = Color(0xFF040A2C)
    val PurpleGlow = Color(0xFF7C3AED)
    val PurpleBorder = Color(0xFFE879F9)
    val NeonBorder = Color(0xFF2E7CF6)
    val Red = Color(0xFFE53935)
    val GreenBright = Color(0xFF4CAF50)
    val PillBlue = Color(0xFF08164A)
}

@Composable
fun LibanonHomeScreen(
    onSelectSection: (MainSection) -> Unit,
    onAddPlaylist: () -> Unit,
    onChangeServer: () -> Unit,
    onChildFocused: () -> Unit,
    contentStart: Dp,
    modifier: Modifier = Modifier,
) {
    val settingsVm: SettingsViewModel = koinViewModel()
    val sources by settingsVm.sources.collectAsStateWithLifecycle()
    val sourceExpiry by settingsVm.sourceExpiry.collectAsStateWithLifecycle()
    val isConnected = sources.isNotEmpty()
    // Real account expiry from the Xtream/Stalker panel when OwnTV can read
    // it; otherwise an honest dash (M3U has no account expiry to show).
    val expiryRaw = sourceExpiry.values.firstOrNull { it.isNotBlank() }
        ?: stringResource(R.string.libanon_no_expiry)
    // Arabic DateFormat embeds bidi marks that reorder the date segments;
    // strip them and normalise digits so the date reads left-to-right.
    val expiryText = buildString {
        expiryRaw.forEach { c ->
            when {
                c in '\u0660'..'\u0669' -> append('0' + (c - '\u0660'))
                c in '\u06F0'..'\u06F9' -> append('0' + (c - '\u06F0'))
                c.code in 0x200E..0x200F || c.code in 0x202A..0x202E || c.code in 0x2066..0x2069 -> Unit
                else -> append(c)
            }
        }
    }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val timePattern = stringResource(R.string.libanon_time_pattern)
    val datePattern = stringResource(R.string.libanon_date_pattern)
    val timeText = remember(now, timePattern) {
        SimpleDateFormat(timePattern, Locale.ENGLISH).format(Date(now))
    }
    val dateText = remember(now, datePattern) {
        SimpleDateFormat(datePattern, Locale.ENGLISH).format(Date(now))
    }

    var focusedPill by remember { mutableIntStateOf(-1) }
    var focusedCard by remember { mutableIntStateOf(-1) }
    var focusedCount by remember { mutableIntStateOf(0) }
    val trackFocus: (Boolean) -> Unit = { gained ->
        if (gained) onChildFocused()
        focusedCount = (focusedCount + if (gained) 1 else -1).coerceAtLeast(0)
    }
    val liveTvFocus = remember { FocusRequester() }

    // Initial focus on LIVE TV. On a real TV the first request can be lost
    // before the window gains focus, so retry whenever it does.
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .onPreviewKeyEvent { event ->
                    // Safety net: nothing focused + a direction/OK press
                    // restores focus to LIVE TV instead of losing the key.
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
                Modifier
                    .fillMaxSize()
                    .padding(start = 56.dp, end = 56.dp, top = 28.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // ===== Top: logo + clock =====
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TvPlayIcon(size = 96.dp)
                        Spacer(Modifier.width(18.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BasicText(
                                    stringResource(R.string.libanon_logo),
                                    style = TextStyle(color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
                                )
                                BasicText(
                                    stringResource(R.string.libanon_4k),
                                    style = TextStyle(color = LibanonColors.Red, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.width(52.dp).height(2.dp).background(Color.White.copy(alpha = 0.7f)))
                                BasicText(stringResource(R.string.libanon_star_left), style = TextStyle(color = LibanonColors.GreenBright, fontSize = 18.sp))
                                BasicText(
                                    stringResource(R.string.libanon_iptv),
                                    style = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp),
                                )
                                BasicText(stringResource(R.string.libanon_star_right), style = TextStyle(color = LibanonColors.GreenBright, fontSize = 18.sp))
                                Box(Modifier.width(52.dp).height(2.dp).background(Color.White.copy(alpha = 0.7f)))
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        BasicText(timeText, style = TextStyle(color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold))
                        BasicText(dateText, style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp))
                    }
                }

                // ===== Pills =====
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LibanonPillButton(
                        stringResource(R.string.libanon_add_playlist), focusedPill == 0,
                        { focused -> if (focused) focusedPill = 0 else if (focusedPill == 0) focusedPill = -1; trackFocus(focused) },
                        onAddPlaylist,
                    )
                    LibanonPillButton(
                        stringResource(R.string.libanon_change_server), focusedPill == 1,
                        { focused -> if (focused) focusedPill = 1 else if (focusedPill == 1) focusedPill = -1; trackFocus(focused) },
                        onChangeServer,
                    )
                    LibanonPillButton(
                        stringResource(R.string.libanon_settings), focusedPill == 2,
                        { focused -> if (focused) focusedPill = 2 else if (focusedPill == 2) focusedPill = -1; trackFocus(focused) },
                        { onSelectSection(MainSection.SETTINGS) },
                        leading = { LibanonGlyph(Icons.Default.Settings, Color.White) },
                    )
                }

                // ===== Four cards =====
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    val cardModifier = Modifier.weight(1f).height(260.dp)
                    LibanonHomeCard(
                        stringResource(R.string.libanon_live_tv), focusedCard == 0,
                        { focused -> if (focused) focusedCard = 0 else if (focusedCard == 0) focusedCard = -1; trackFocus(focused) },
                        { onSelectSection(MainSection.LIVE_TV) },
                        modifier = cardModifier.focusRequester(liveTvFocus),
                    ) { TvPlayIcon(size = 92.dp) }
                    LibanonHomeCard(
                        stringResource(R.string.libanon_movies), focusedCard == 1,
                        { focused -> if (focused) focusedCard = 1 else if (focusedCard == 1) focusedCard = -1; trackFocus(focused) },
                        { onSelectSection(MainSection.MOVIES) },
                        modifier = cardModifier,
                    ) { ClapperIcon(size = 92.dp) }
                    LibanonHomeCard(
                        stringResource(R.string.libanon_tv_series), focusedCard == 2,
                        { focused -> if (focused) focusedCard = 2 else if (focusedCard == 2) focusedCard = -1; trackFocus(focused) },
                        { onSelectSection(MainSection.SERIES) },
                        modifier = cardModifier,
                    ) { FilmStripIcon(size = 92.dp) }
                    LibanonHomeCard(
                        stringResource(R.string.libanon_catch_up), focusedCard == 3,
                        { focused -> if (focused) focusedCard = 3 else if (focusedCard == 3) focusedCard = -1; trackFocus(focused) },
                        { onSelectSection(MainSection.EPG) },
                        modifier = cardModifier,
                    ) { HistoryIcon(size = 92.dp) }
                }

                // ===== Bottom bar =====
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LibanonGlyph(Icons.Default.Info, Color(0xFF64B5F6))
                        Spacer(Modifier.width(8.dp))
                        BasicText(stringResource(R.string.libanon_welcome), style = TextStyle(color = Color.White, fontSize = 17.sp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WifiGlyph(if (isConnected) LibanonColors.GreenBright else Color.Gray)
                        Spacer(Modifier.width(8.dp))
                        BasicText(
                            stringResource(if (isConnected) R.string.libanon_connected else R.string.libanon_disconnected),
                            style = TextStyle(color = if (isConnected) LibanonColors.GreenBright else Color.Gray, fontSize = 17.sp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LibanonGlyph(Icons.Default.DateRange, Color.White)
                        Spacer(Modifier.width(8.dp))
                        BasicText(stringResource(R.string.libanon_expire, expiryText), style = TextStyle(color = Color.White, fontSize = 17.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WifiGlyph(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.82f
        listOf(0.30f, 0.58f, 0.86f).forEach { f ->
            val r = size.width * f / 2f
            drawArc(
                tint, startAngle = -135f, sweepAngle = 90f, useCenter = false,
                topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                style = Stroke(width = size.width * 0.09f),
            )
        }
        drawCircle(tint, radius = size.width * 0.07f, center = Offset(cx, cy))
    }
}

@Composable
private fun LibanonGlyph(icon: ImageVector, tint: Color) {
    Image(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(22.dp),
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
private fun TvPlayIcon(size: Dp, strokeWidth: Float = 10f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawLine(Color.White, Offset(w * 0.32f, h * 0.22f), Offset(w * 0.48f, h * 0.02f), strokeWidth = strokeWidth * 0.7f)
        drawLine(Color.White, Offset(w * 0.62f, h * 0.22f), Offset(w * 0.48f, h * 0.02f), strokeWidth = strokeWidth * 0.7f)
        drawRoundRect(
            Color.White, Offset(w * 0.05f, h * 0.24f), Size(w * 0.9f, h * 0.72f),
            CornerRadius(w * 0.10f, w * 0.10f), style = Stroke(width = strokeWidth),
        )
        val cx = w * 0.50f; val cy = h * 0.60f; val s = w * 0.16f
        drawPath(Path().apply {
            moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s, cy); lineTo(cx - s * 0.6f, cy + s); close()
        }, LibanonColors.Red)
    }
}

@Composable
private fun ClapperIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(
            Color.White, Offset(w * 0.05f, h * 0.28f), Size(w * 0.9f, h * 0.66f),
            CornerRadius(w * 0.08f, w * 0.08f), style = Stroke(width = strokeWidth),
        )
        drawLine(Color.White, Offset(w * 0.05f, h * 0.28f), Offset(w * 0.95f, h * 0.10f), strokeWidth = strokeWidth)
        drawLine(Color.White, Offset(w * 0.05f, h * 0.46f), Offset(w * 0.95f, h * 0.28f), strokeWidth = strokeWidth)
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

@Composable
private fun FilmStripIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(
            Color.White, Offset(w * 0.08f, h * 0.12f), Size(w * 0.84f, h * 0.76f),
            CornerRadius(w * 0.08f, w * 0.08f), style = Stroke(width = strokeWidth),
        )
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

@Composable
private fun HistoryIcon(size: Dp, strokeWidth: Float = 9f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val cx = w * 0.52f; val cy = h * 0.52f; val r = w * 0.36f
        drawArc(
            Color.White, startAngle = -40f, sweepAngle = 300f, useCenter = false,
            topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2), style = Stroke(width = strokeWidth),
        )
        drawPath(Path().apply {
            moveTo(cx - r * 0.55f, cy - r - h * 0.02f)
            lineTo(cx - r * 0.05f, cy - r - h * 0.14f)
            lineTo(cx + r * 0.15f, cy - r + h * 0.06f); close()
        }, Color.White)
        drawLine(LibanonColors.Red, Offset(cx, cy), Offset(cx, cy - r * 0.55f), strokeWidth = strokeWidth)
        drawLine(LibanonColors.Red, Offset(cx, cy), Offset(cx + r * 0.35f, cy + r * 0.15f), strokeWidth = strokeWidth)
    }
}

/** Lebanese flag: red / white / red bands with an upright green cedar. */
@Composable
private fun LebanonFlag(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFF9E1B28), Offset(0f, 0f), Size(w, h * 0.25f))
        drawRect(Color(0xFFD8D2C4), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
        drawRect(Color(0xFF8F1622), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
        val cx = w * 0.5f
        val green = Color(0xFF0B6B3A)
        val layers = listOf(
            Triple(0.33f, 0.16f, 0.47f), Triple(0.41f, 0.21f, 0.56f), Triple(0.49f, 0.26f, 0.65f),
        )
        layers.forEach { (apex, halfW, base) ->
            drawPath(Path().apply {
                moveTo(cx, h * apex)
                lineTo(cx + w * halfW, h * base)
                lineTo(cx - w * halfW, h * base); close()
            }, green)
        }
        drawRect(green, Offset(cx - w * 0.015f, h * 0.65f), Size(w * 0.03f, h * 0.07f))
        // Waving shading: soft vertical light/shadow folds over the cloth.
        val folds = 14
        for (i in 0 until folds) {
            val x = w * i / folds
            val phase = kotlin.math.sin(i * 1.35).toFloat()
            val shade = if (phase > 0) Color.White.copy(alpha = 0.10f * phase)
            else Color.Black.copy(alpha = -0.22f * phase)
            drawRect(shade, Offset(x, 0f), Size(w / folds + 1f, h))
        }
        // Overall dark veil so the flag sits in the navy scene, not on it.
        drawRect(Color(0x38020A2A), Offset(0f, 0f), Size(w, h))
    }
}

/** Dark navy background with the flag on the right, fading into the navy on its left. */
@Composable
private fun LibanonBackground(modifier: Modifier = Modifier) {
    Box(
        modifier.background(
            Brush.verticalGradient(listOf(LibanonColors.NavyDeep, LibanonColors.Navy, LibanonColors.NavyDeep)),
        ),
    ) {
        Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(0.60f).fillMaxHeight(0.66f)) {
            LebanonFlag(Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to LibanonColors.NavyDeep,
                        0.45f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                ),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.75f to Color.Transparent,
                        1f to LibanonColors.NavyDeep,
                    ),
                ),
            )
            Box(Modifier.fillMaxSize().background(Color(0x2E02061F)))
        }
    }
}

@Composable
private fun LibanonPillButton(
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
                else Brush.horizontalGradient(listOf(LibanonColors.PillBlue, LibanonColors.Navy)),
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) LibanonColors.PurpleBorder else LibanonColors.NeonBorder.copy(alpha = 0.65f),
                shape = shape,
            )
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable { onClick() }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            if (leading != null) Spacer(Modifier.width(8.dp))
            BasicText(
                text,
                style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            )
        }
    }
}

@Composable
private fun LibanonHomeCard(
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
                Brush.verticalGradient(listOf(LibanonColors.CardGradientTop, LibanonColors.CardGradientBottom)),
            )
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) LibanonColors.PurpleBorder else LibanonColors.NeonBorder.copy(alpha = 0.8f),
                shape = shape,
            )
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable { onClick() }
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon()
            Spacer(Modifier.height(20.dp))
            BasicText(
                title,
                style = TextStyle(
                    color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp, textAlign = TextAlign.Center,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .width(90.dp).height(4.dp)
                    .background(
                        if (focused) Brush.horizontalGradient(
                            listOf(LibanonColors.PurpleGlow, LibanonColors.PurpleBorder),
                        ) else Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.Transparent),
                        ),
                        RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}
