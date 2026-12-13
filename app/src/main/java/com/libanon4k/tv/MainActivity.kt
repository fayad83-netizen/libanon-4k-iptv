package com.libanon4k.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.Episode
import com.libanon4k.tv.data.model.VodItem
import com.libanon4k.tv.data.network.XtreamApi
import com.libanon4k.tv.ui.LibanonViewModel
import com.libanon4k.tv.ui.components.initialTvFocus
import com.libanon4k.tv.ui.navigation.Routes
import com.libanon4k.tv.ui.screens.AddPlaylistScreen
import com.libanon4k.tv.ui.screens.CatchUpScreen
import com.libanon4k.tv.ui.screens.ChangeServerScreen
import com.libanon4k.tv.ui.screens.DeviceScreen
import com.libanon4k.tv.ui.screens.HomeScreen
import com.libanon4k.tv.ui.screens.LiveTvScreen
import com.libanon4k.tv.ui.screens.PlayerScreen
import com.libanon4k.tv.ui.screens.SettingsScreen
import com.libanon4k.tv.ui.screens.VodDetailsScreen
import com.libanon4k.tv.ui.screens.VodGridScreen
import com.libanon4k.tv.ui.theme.LibanonTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: LibanonViewModel = viewModel(factory = ViewModelProvider.AndroidViewModelFactory(application))
            var theme by remember { mutableStateOf(vm.settings.theme) }
            // التصميم مرسوم باتجاه LTR كما في الصورة المرجعية؛ بدون هذا
            // تنعكس الواجهة كلها عندما تكون لغة التلفاز عربية (RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LibanonTheme(theme = theme) {
                    Surface(Modifier.fillMaxSize()) { LibanonNav(vm, onThemeChange = { theme = it; vm.settings.theme = it }) }
                }
            }
            LaunchedEffect(Unit) {
                if (vm.settings.autoLoadLastPlaylist) vm.loadLastPlaylistIfAny()
            }
        }
    }
}

@Composable
private fun LibanonNav(vm: LibanonViewModel, onThemeChange: (com.libanon4k.tv.data.model.AppTheme) -> Unit) {
    val nav = rememberNavController()
    val playlists by vm.playlists.collectAsState()
    val channels by vm.channels.collectAsState()
    val liveCats by vm.liveCategories.collectAsState()
    val movies by vm.movies.collectAsState()
    val series by vm.series.collectAsState()
    val expiry by vm.expiryText.collectAsState()
    val isTrialExpiry by vm.isTrialExpiry.collectAsState()
    val locked by vm.lockedCategories.collectAsState()
    val loading by vm.loading.collectAsState()
    val loadError by vm.error.collectAsState()
    val allFavorites by vm.favorites.collectAsState()
    val favoriteIds = allFavorites.map { it.itemId }.toSet()
    val continueWatching by vm.continueWatching.collectAsState()
    val recentChannelIds = continueWatching.filter { it.itemType == "LIVE" }.map { it.itemId }
    val lockedGroups = remember(locked) { locked.map { it.categoryId }.toSet() }

    // PIN dialog state — يظهر عند محاولة فتح قناة في تصنيف مقفل
    var pendingChannel by remember { mutableStateOf<Channel?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    fun openChannel(ch: Channel) {
        if (ch.group in lockedGroups && vm.settings.parentalLockEnabled) {
            pendingChannel = ch; pinInput = ""; pinError = false
        } else {
            nav.navigate(Routes.player(ch.streamUrl, ch.name, ch.id, "LIVE", ch.logoUrl))
        }
    }

    pendingChannel?.let { ch ->
        AlertDialog(
            onDismissRequest = { pendingChannel = null },
            title = { Text("Parental PIN required") },
            text = {
                Column {
                    Text("This category is locked. Enter the 4-digit PIN.")
                    OutlinedTextField(pinInput, { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                        modifier = Modifier.initialTvFocus(), label = { Text("PIN") })
                    if (pinError) Text("Wrong PIN", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == vm.settings.parentalPin) {
                        pendingChannel = null
                        nav.navigate(Routes.player(ch.streamUrl, ch.name, ch.id, "LIVE", ch.logoUrl))
                    } else pinError = true
                }) { Text("Unlock") }
            },
            dismissButton = { Button(onClick = { pendingChannel = null }) { Text("Cancel") } }
        )
    }

    LaunchedEffect(Unit) {
        if (vm.settings.startScreen == "LIVE") nav.navigate(Routes.LIVE)
    }

    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                isConnected = vm.isConnected,
                expiryText = expiry.ifBlank { "—" },
                isTrialExpiry = isTrialExpiry,
                clock24h = vm.settings.clock24h,
                loading = loading,
                loadError = loadError,
                onAddPlaylist = { nav.navigate(Routes.ADD_PLAYLIST) },
                onChangeServer = { nav.navigate(Routes.CHANGE_SERVER) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onLiveTv = { nav.navigate(Routes.LIVE) },
                onMovies = { nav.navigate(Routes.MOVIES) },
                onSeries = { nav.navigate(Routes.SERIES) },
                onCatchUp = { nav.navigate(Routes.CATCH_UP) },
                onDeviceInfo = { nav.navigate(Routes.DEVICE) },
            )
        }
        composable(Routes.DEVICE) {
            DeviceScreen(
                state = vm.settings.activationState(),
                onActivatePlaceholder = { vm.settings.setActivated(true) },
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.ADD_PLAYLIST) {
            AddPlaylistScreen(
                onSave = { p -> vm.addPlaylist(p) { nav.popBackStack() } },
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.CHANGE_SERVER) {
            ChangeServerScreen(
                playlists = playlists,
                onSave = { p -> vm.addPlaylist(p) { nav.popBackStack() } },
                onLoad = { vm.loadPlaylist(it); nav.popBackStack() },
                onDelete = { vm.deletePlaylist(it) },
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.LIVE) {
            LiveTvScreen(
                categories = liveCats.map { it.name }.ifEmpty { channels.map { it.group }.distinct() },
                channels = channels,
                epgForChannel = { vm.programmesFor(it) },
                lockedGroups = lockedGroups,
                loading = loading,
                loadError = loadError,
                onRetry = { vm.loadLastPlaylistIfAny() },
                favoriteIds = favoriteIds,
                recentIds = recentChannelIds,
                onToggleFavorite = { ch -> vm.toggleFavorite(ch.id, "LIVE", ch.name, ch.logoUrl, ch.streamUrl) },
                onChannelClick = ::openChannel,
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.MOVIES) {
            VodGridScreen("Movies", movies, favoriteIds = favoriteIds,
                onItemClick = { nav.navigate(Routes.details("movie", it.id)) },
                onBack = { nav.popBackStack() })
        }
        composable(Routes.SERIES) {
            VodGridScreen("TV Series", series, favoriteIds = favoriteIds,
                onItemClick = { nav.navigate(Routes.details("series", it.id)) },
                onBack = { nav.popBackStack() })
        }
        composable(Routes.CATCH_UP) {
            CatchUpScreen(
                programmes = vm.catchUpList(),
                onProgrammeClick = { /* Catch-up playback needs an Xtream archive URL — see README. No-op for now. */ },
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            val lockedNames = locked.map { it.categoryName }
            val context = LocalContext.current
            SettingsScreen(
                currentTheme = vm.settings.theme,
                parentalLockEnabled = vm.settings.parentalLockEnabled,
                parentalPin = vm.settings.parentalPin,
                lockedCategories = lockedNames,
                bufferSeconds = vm.settings.bufferSeconds,
                subtitlesDefault = vm.settings.subtitlesDefault,
                clock24h = vm.settings.clock24h,
                startScreen = vm.settings.startScreen,
                autoLoadLastPlaylist = vm.settings.autoLoadLastPlaylist,
                versionName = runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull() ?: "—",
                onThemeChange = onThemeChange,
                onLockEnabledChange = { vm.settings.parentalLockEnabled = it },
                onPinChange = { vm.settings.parentalPin = it },
                onBufferChange = { vm.settings.bufferSeconds = it },
                onSubtitlesDefaultChange = { vm.settings.subtitlesDefault = it },
                onClock24hChange = { vm.settings.clock24h = it },
                onStartScreenChange = { vm.settings.startScreen = it },
                onAutoLoadChange = { vm.settings.autoLoadLastPlaylist = it },
                onClearFavoritesAndHistory = { vm.clearFavoritesAndHistory() },
                onClearCache = {
                    CoroutineScope(Dispatchers.IO).launch {
                        runCatching {
                            coil.Coil.imageLoader(context).memoryCache?.clear()
                            coil.Coil.imageLoader(context).diskCache?.clear()
                            context.cacheDir.deleteRecursively()
                        }
                    }
                },
                onUnlockCategory = { name ->
                    val id = locked.firstOrNull { it.categoryName == name }?.categoryId ?: return@SettingsScreen
                    CoroutineScope(Dispatchers.IO).launch { vm.repo.setCategoryLocked(id, name, false) }
                },
                onDeviceInfo = { nav.navigate(Routes.DEVICE) },
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            Routes.DETAILS,
            arguments = listOf(navArgument("type") { type = NavType.StringType }, navArgument("id") { type = NavType.StringType })
        ) { backStack ->
            val type = backStack.arguments?.getString("type") ?: "movie"
            val id = backStack.arguments?.getString("id") ?: ""
            val item: VodItem? = (if (type == "series") series else movies).firstOrNull { it.id == id }
            var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
            val favorites by vm.favorites.collectAsState()
            val isFav = favorites.any { it.itemId == id }
            if (item != null) {
                VodDetailsScreen(
                    item = item, episodes = episodes, isFavorite = isFav,
                    onPlayMovie = { nav.navigate(Routes.player(it.streamUrl, it.title, it.id, "MOVIE", it.posterUrl)) },
                    onPlayEpisode = { ep -> nav.navigate(Routes.player(ep.streamUrl, ep.title, ep.id, "SERIES", item.posterUrl)) },
                    onToggleFavorite = { vm.toggleFavorite(item.id, item.type.name, item.title, item.posterUrl, item.streamUrl) },
                    onLoadEpisodes = {
                        // حلقات المسلسل من آخر قائمة Xtream
                        val last = playlists.firstOrNull { it.type == "XTREAM" }
                        if (last != null) {
                            CoroutineScope(Dispatchers.IO).launch {
                                episodes = XtreamApi(last.url, last.username, last.password).seriesEpisodes(id)
                            }
                        }
                    },
                    onBack = { nav.popBackStack() }
                )
            } else {
                Text("Item not found")
            }
        }
        composable(
            Routes.PLAYER,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType },
                navArgument("poster") { type = NavType.StringType; defaultValue = "" },
            )
        ) { backStack ->
            val args = backStack.arguments!!
            val url = args.getString("url") ?: ""
            val title = args.getString("title") ?: ""
            val id = args.getString("id") ?: ""
            val type = args.getString("type") ?: "LIVE"
            val poster = args.getString("poster") ?: ""
            var startPos by remember { mutableStateOf(0L) }
            var resumeLoaded by remember { mutableStateOf(false) }
            LaunchedEffect(id) {
                startPos = vm.repo.resumePosition(id)
                resumeLoaded = true
            }
            if (resumeLoaded) {
                val zap: (Int) -> Unit = { delta ->
                    val idx = channels.indexOfFirst { it.id == id }
                    if (idx >= 0 && channels.isNotEmpty()) {
                        val next = channels[(idx + delta).mod(channels.size)]
                        nav.navigate(Routes.player(next.streamUrl, next.name, next.id, "LIVE", next.logoUrl)) {
                            popUpTo(Routes.PLAYER) { inclusive = true }
                        }
                    }
                }
                PlayerScreen(
                    streamUrl = url, title = title, startPositionMs = startPos,
                    onExit = { pos, dur -> vm.saveProgress(id, type, title, poster, url, pos, dur) },
                    onBack = { nav.popBackStack() },
                    onZapUp = if (type == "LIVE") ({ zap(-1) }) else null,
                    onZapDown = if (type == "LIVE") ({ zap(1) }) else null,
                )
            } else {
                Text("Loading…")
            }
        }
    }
}
