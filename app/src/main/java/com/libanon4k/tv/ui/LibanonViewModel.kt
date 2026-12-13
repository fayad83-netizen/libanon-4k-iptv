package com.libanon4k.tv.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.libanon4k.tv.data.db.PlaylistEntity
import com.libanon4k.tv.data.model.Category
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.EpgProgramme
import com.libanon4k.tv.data.model.Playlist
import com.libanon4k.tv.data.model.VodItem
import com.libanon4k.tv.data.network.XtreamApi
import com.libanon4k.tv.data.prefs.SettingsStore
import com.libanon4k.tv.data.repo.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel مركزي: قوائم التشغيل + المحتوى المحمّل + حالة الاتصال + تاريخ الانتهاء.
 * الشاشات كلها تقرأ منه، فلا حاجة لتمرير المستودع يدوياً في كل مكان.
 */
class LibanonViewModel(app: Application) : AndroidViewModel(app) {

    val settings = SettingsStore(app)
    val repo = PlaylistRepository(app)

    val playlists: StateFlow<List<PlaylistEntity>> = repo.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites = repo.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val continueWatching = repo.observeContinueWatching()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lockedCategories = repo.observeLockedCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels: StateFlow<List<Channel>> = _channels
    private val _liveCategories = MutableStateFlow<List<Category>>(emptyList())
    val liveCategories: StateFlow<List<Category>> = _liveCategories
    private val _movies = MutableStateFlow<List<VodItem>>(emptyList())
    val movies: StateFlow<List<VodItem>> = _movies
    private val _series = MutableStateFlow<List<VodItem>>(emptyList())
    val series: StateFlow<List<VodItem>> = _series
    private val _epg = MutableStateFlow<List<EpgProgramme>>(emptyList())
    val epg: StateFlow<List<EpgProgramme>> = _epg

    /** تاريخ الانتهاء المعروض في الشاشة الرئيسية */
    private val _expiryText = MutableStateFlow("")
    val expiryText: StateFlow<String> = _expiryText

    /** true عندما يكون تاريخ الانتهاء المعروض فترة تجريبية فقط (وليس تاريخ اشتراك من الخادم).
     *  مع رابط M3U يبقى true — تاريخ الاشتراك يظهر فقط بعد تسجيل دخول Xtream ناجح. */
    private val _isTrialExpiry = MutableStateFlow(true)
    val isTrialExpiry: StateFlow<Boolean> = _isTrialExpiry

    val isConnected: Boolean get() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    init {
        refreshExpiryFromTrial()
        // عرض فوري من الذاكرة المحلية، والتحديث من السيرفر يأتي بعده
        viewModelScope.launch {
            repo.loadCache()?.let { cached ->
                if (_channels.value.isEmpty()) {
                    _channels.value = cached.channels
                    _liveCategories.value = cached.liveCategories
                    _movies.value = cached.movies
                    _series.value = cached.series
                }
            }
        }
    }

    /** افتراضياً: نهاية الفترة التجريبية (7 أيام) — يُستبدل بتاريخ Xtream عند تسجيل الدخول */
    fun refreshExpiryFromTrial() {
        val state = settings.activationState()
        _expiryText.value = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(state.trialEndsEpochMs))
        _isTrialExpiry.value = true
    }

    /** بعد تسجيل دخول Xtream ناجح: اجلب exp_date من السيرفر واعرضه */
    fun refreshExpiryFromXtream(server: String, user: String, pass: String) {
        viewModelScope.launch {
            runCatching {
                val auth = XtreamApi(server, user, pass).authenticate()
                auth.expDateEpochSec?.let {
                    _expiryText.value = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
                        .format(Date(it * 1000))
                    _isTrialExpiry.value = false
                }
            }
        }
    }

    fun loadPlaylist(entity: PlaylistEntity) {
        viewModelScope.launch { loadPlaylistNow(entity) }
    }

    /** تحميل فعلي ينتظر الانتهاء ويعيد النجاح — الخطأ يبقى في error ليُعرض على الشاشة */
    suspend fun loadPlaylistNow(entity: PlaylistEntity): Boolean {
        _loading.value = true; _error.value = null
        val ok = runCatching {
            val loaded = repo.loadPlaylist(entity)
            _channels.value = loaded.channels
            _liveCategories.value = loaded.liveCategories
            _movies.value = loaded.movies
            _series.value = loaded.series
            _epg.value = loaded.epg
            viewModelScope.launch { repo.saveCache(loaded) }
            settings.lastPlaylistId = entity.id
            if (entity.type == "XTREAM") refreshExpiryFromXtream(entity.url, entity.username, entity.password)
            else refreshExpiryFromTrial() // M3U / ملف: تاريخ الانتهاء يبقى فترة تجريبية فقط
            if (loaded.channels.isEmpty() && loaded.movies.isEmpty() && loaded.series.isEmpty()) {
                throw IllegalStateException("تم الاتصال لكن لم تصل أي قنوات — تحقق من بيانات السيرفر")
            }
        }.onFailure { _error.value = it.message ?: "Failed to load playlist" }.isSuccess
        _loading.value = false
        return ok
    }

    /** تحميل آخر قائمة تلقائياً عند الإقلاع */
    fun loadLastPlaylistIfAny() {
        viewModelScope.launch {
            val all = repo.getPlaylists()
            val last = all.firstOrNull { it.id == settings.lastPlaylistId } ?: all.firstOrNull()
            if (last != null) loadPlaylist(last)
        }
    }

    fun addPlaylist(p: Playlist, onDone: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            runCatching {
                val id = repo.savePlaylist(p)
                val entity = repo.getPlaylists().first { it.id == id }
                loadPlaylistNow(entity)
            }.onFailure { _error.value = it.message }
            onDone()
        }
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch { repo.deletePlaylist(id) }

    fun clearFavoritesAndHistory() = viewModelScope.launch { repo.clearFavoritesAndHistory() }

    fun saveProgress(id: String, type: String, title: String, poster: String, stream: String, posMs: Long, durMs: Long) {
        viewModelScope.launch { repo.saveProgress(id, type, title, poster, stream, posMs, durMs) }
    }

    fun toggleFavorite(id: String, type: String, title: String, poster: String, stream: String) {
        viewModelScope.launch { repo.toggleFavorite(id, type, title, poster, stream) }
    }

    fun programmesFor(channelId: String): List<EpgProgramme> =
        repo.programmesFor(_epg.value, channelId)

    fun catchUpList(): List<EpgProgramme> = repo.catchUpProgrammes(_epg.value)
}
