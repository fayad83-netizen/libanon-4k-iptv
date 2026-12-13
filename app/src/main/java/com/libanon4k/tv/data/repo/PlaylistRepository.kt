package com.libanon4k.tv.data.repo

import android.content.Context
import com.libanon4k.tv.data.db.AppDatabase
import com.libanon4k.tv.data.db.ContinueWatchingEntity
import com.libanon4k.tv.data.db.FavoriteEntity
import com.libanon4k.tv.data.db.PlaylistEntity
import com.libanon4k.tv.data.model.Category
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.EpgProgramme
import com.libanon4k.tv.data.model.Playlist
import com.libanon4k.tv.data.model.PlaylistType
import com.libanon4k.tv.data.model.VodItem
import com.libanon4k.tv.data.network.XtreamApi
import com.libanon4k.tv.data.parser.EpgParser
import com.libanon4k.tv.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * المستودع المركزي: يجمع M3U + Xtream + EPG + Room في واجهة واحدة للشاشات.
 * لا يحتوي على أي قناة أو قائمة مدمجة — كل المحتوى يأتي من قائمة المستخدم.
 */
class PlaylistRepository(private val appContext: Context) {
    private val context: Context get() = appContext

    private val db = AppDatabase.get(context)
    // بعض سيرفرات IPTV ترفض طلبات OkHttp الافتراضية (مثل HTTP 884)،
    // فنرسل User-Agent مثل مشغلات IPTV المعروفة
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "IPTVSmartersPlayer")
                    .header("Accept", "*/*")
                    .build()
            )
        }
        .build()

    // ---- Playlists (Room) ----
    fun observePlaylists(): Flow<List<PlaylistEntity>> = db.playlistDao().observeAll()
    suspend fun getPlaylists(): List<PlaylistEntity> = db.playlistDao().getAll()
    suspend fun savePlaylist(p: Playlist): Long = db.playlistDao().insert(
        PlaylistEntity(0, p.name, p.type.name, p.url, p.username, p.password, p.epgUrl)
    )
    suspend fun deletePlaylist(id: Long) = db.playlistDao().deleteById(id)

    // ---- Favourites / Continue watching / Locked categories ----
    fun observeFavorites(): Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
    suspend fun toggleFavorite(id: String, type: String, title: String, poster: String, stream: String) {
        if (db.favoriteDao().exists(id)) db.favoriteDao().deleteById(id)
        else db.favoriteDao().insert(FavoriteEntity(id, type, title, poster, stream))
    }
    suspend fun isFavorite(id: String): Boolean = db.favoriteDao().exists(id)

    /** مسح المفضلة وسجل متابعة المشاهدة (من الإعدادات) */
    suspend fun clearFavoritesAndHistory() {
        db.favoriteDao().deleteAll()
        db.continueWatchingDao().deleteAll()
    }

    fun observeContinueWatching(): Flow<List<ContinueWatchingEntity>> =
        db.continueWatchingDao().observeAll()

    suspend fun saveProgress(id: String, type: String, title: String, poster: String, stream: String, posMs: Long, durMs: Long) {
        if (posMs < 5_000) return // تجاهل المشاهدات القصيرة جداً
        if (durMs > 0 && posMs > durMs - 10_000) {
            db.continueWatchingDao().deleteById(id) // انتهى تقريباً -> احذفه من المتابعة
            return
        }
        db.continueWatchingDao().upsert(
            ContinueWatchingEntity(id, type, title, poster, stream, posMs, durMs)
        )
    }
    suspend fun resumePosition(id: String): Long = db.continueWatchingDao().getById(id)?.positionMs ?: 0L

    fun observeLockedCategories() = db.lockedCategoryDao().observeAll()
    suspend fun setCategoryLocked(id: String, name: String, locked: Boolean) {
        if (locked) db.lockedCategoryDao().insert(
            com.libanon4k.tv.data.db.LockedCategoryEntity(id, name)
        ) else db.lockedCategoryDao().deleteById(id)
    }
    suspend fun isCategoryLocked(id: String): Boolean = db.lockedCategoryDao().exists(id)

    // ---- Loading content ----
    data class LoadedContent(
        val liveCategories: List<Category>,
        val channels: List<Channel>,
        val movies: List<VodItem>,
        val series: List<VodItem>,
        val epg: List<EpgProgramme>,
    )


    // ---- ذاكرة محلية: فتح فوري من آخر تحميل ثم تحديث من السيرفر ----
    private val cacheFile get() = java.io.File(appContext.filesDir, "content-cache.json")

    suspend fun saveCache(content: LoadedContent) = withContext(Dispatchers.IO) {
        runCatching {
            val root = org.json.JSONObject()
            root.put("liveCats", org.json.JSONArray().apply {
                content.liveCategories.forEach { put(org.json.JSONObject().put("id", it.id).put("name", it.name)) }
            })
            root.put("channels", org.json.JSONArray().apply {
                content.channels.forEach { put(org.json.JSONObject()
                    .put("id", it.id).put("name", it.name).put("group", it.group)
                    .put("logo", it.logoUrl).put("url", it.streamUrl).put("epg", it.epgChannelId)) }
            })
            fun vodArray(items: List<VodItem>) = org.json.JSONArray().apply {
                items.forEach { put(org.json.JSONObject()
                    .put("id", it.id).put("title", it.title).put("type", it.type.name)
                    .put("poster", it.posterUrl).put("backdrop", it.backdropUrl).put("plot", it.plot)
                    .put("year", it.year).put("rating", it.rating).put("genre", it.genre)
                    .put("duration", it.duration).put("url", it.streamUrl)
                    .put("catId", it.categoryId).put("catName", it.categoryName)) }
            }
            root.put("movies", vodArray(content.movies))
            root.put("series", vodArray(content.series))
            cacheFile.writeText(root.toString())
        }
        Unit
    }

    suspend fun loadCache(): LoadedContent? = withContext(Dispatchers.IO) {
        runCatching {
            if (!cacheFile.exists()) return@withContext null
            val root = org.json.JSONObject(cacheFile.readText())
            fun vodList(key: String): List<VodItem> {
                val arr = root.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    VodItem(o.optString("id"), o.optString("title"),
                        runCatching { CategoryType.valueOf(o.optString("type")) }.getOrDefault(CategoryType.MOVIE),
                        o.optString("poster"), o.optString("backdrop"), o.optString("plot"),
                        o.optString("year"), o.optString("rating"), o.optString("genre"),
                        o.optString("duration"), o.optString("url"), o.optString("catId"), o.optString("catName"))
                }
            }
            val catsArr = root.optJSONArray("liveCats")
            val cats = if (catsArr == null) emptyList() else (0 until catsArr.length()).mapNotNull { i ->
                val o = catsArr.optJSONObject(i) ?: return@mapNotNull null
                Category(o.optString("id"), o.optString("name"), CategoryType.LIVE)
            }
            val chArr = root.optJSONArray("channels")
            val channels = if (chArr == null) emptyList() else (0 until chArr.length()).mapNotNull { i ->
                val o = chArr.optJSONObject(i) ?: return@mapNotNull null
                Channel(o.optString("id"), o.optString("name"), o.optString("group"),
                    o.optString("logo"), o.optString("url"), o.optString("epg"))
            }
            LoadedContent(cats, channels, vodList("movies"), vodList("series"), emptyList())
        }.getOrNull()
    }

    /** تحميل قائمة واحدة كاملة (M3U أو Xtream) */
    suspend fun loadPlaylist(entity: PlaylistEntity): LoadedContent = withContext(Dispatchers.IO) {
        when (PlaylistType.valueOf(entity.type)) {
            PlaylistType.XTREAM -> loadXtream(entity)
            PlaylistType.M3U_URL, PlaylistType.M3U_FILE -> loadM3u(entity)
        }
    }

    private suspend fun loadXtream(entity: PlaylistEntity): LoadedContent =
        kotlinx.coroutines.coroutineScope {
            val api = XtreamApi(entity.url, entity.username, entity.password, http)
            val auth = api.authenticate()
            if (!auth.ok) throw IllegalStateException("Xtream login failed: ${auth.message}")
            // تحميل متوازٍ بدل المتسلسل — القوائم كبيرة والانتظار كان طويلاً
            val liveCatsD = async { api.liveCategories() }
            val vodCatsD = async { api.vodCategories() }
            val seriesCatsD = async { api.seriesCategories() }
            val liveCats = liveCatsD.await()
            val channelsD = async { api.liveStreams(categoryNames = liveCats.associate { it.id to it.name }) }
            val moviesD = async { api.vodStreams(categoryNames = vodCatsD.await().associate { it.id to it.name }) }
            val seriesD = async { api.seriesList(categoryNames = seriesCatsD.await().associate { it.id to it.name }) }
            LoadedContent(liveCats, channelsD.await(), moviesD.await(), seriesD.await(), emptyList())
        }

    private suspend fun loadM3u(entity: PlaylistEntity): LoadedContent {
        // رابط get.php يحتوي بيانات Xtream كاملة: جرّب واجهة Xtream أولاً
        // (تعطي قنوات + أفلام + مسلسلات وتتجاوز رفض تحميل ملف M3U)،
        // وإن فشلت ارجع لتحميل ملف M3U نفسه
        xtreamFromGetPhp(entity.url)?.let { xtreamEntity ->
            runCatching { return loadXtream(xtreamEntity) }
        }
        // ملف M3U مستورد محلياً (مسار ملف) أو رابط http(s)
        val content = if (entity.url.startsWith("/") || entity.url.startsWith("file://")) {
            withContext(Dispatchers.IO) {
                java.io.File(entity.url.removePrefix("file://")).readText()
            }
        } else downloadText(entity.url)
        val parsed = M3uParser.parse(content)
        val epg = if (entity.epgUrl.isNotBlank()) {
            runCatching { downloadStream(entity.epgUrl).use { EpgParser.parse(it) } }.getOrDefault(emptyList())
        } else emptyList()
        // تصنيف الأفلام/المسلسلات من M3U يكون عبر group-title، وهنا نتركها فارغة
        // لأن M3U القياسي لا يفرّق VOD — التطبيق يعرض القنوات فقط من M3U.
        return LoadedContent(parsed.categories, parsed.channels, emptyList(), emptyList(), epg)
    }

    /** استخراج بيانات Xtream من رابط get.php?username=..&password=.. إن وُجدت */
    private fun xtreamFromGetPhp(url: String): PlaylistEntity? {
        if (!url.contains("get.php")) return null
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        val params = uri.rawQuery?.split('&')?.mapNotNull { pair ->
            val i = pair.indexOf('=')
            if (i < 0) null else pair.substring(0, i) to
                java.net.URLDecoder.decode(pair.substring(i + 1), "UTF-8")
        }?.toMap() ?: return null
        val user = params["username"]?.takeIf { it.isNotBlank() } ?: return null
        val pass = params["password"]?.takeIf { it.isNotBlank() } ?: return null
        val base = "${uri.scheme}://${uri.authority}"
        return PlaylistEntity(0, "Xtream", PlaylistType.XTREAM.name, base, user, pass, "")
    }

    suspend fun downloadText(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).build()
        http.newCall(req).execute().use { resp ->
            // لا نعرض الرابط كاملاً في الخطأ حتى لا تظهر كلمة المرور على الشاشة
            if (!resp.isSuccessful) {
                val host = runCatching { java.net.URI(url).host }.getOrNull() ?: "السيرفر"
                throw IllegalStateException("HTTP ${resp.code} من $host")
            }
            resp.body?.string() ?: ""
        }
    }

    private fun downloadStream(url: String) = run {
        val req = Request.Builder().url(url).build()
        val resp = http.newCall(req).execute()
        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} من السيرفر")
        resp.body!!.byteStream()
    }

    /** EPG لقناة معينة — برامج اليوم مرتبة حسب البداية */
    fun programmesFor(epg: List<EpgProgramme>, channelId: String, now: Long = System.currentTimeMillis()): List<EpgProgramme> =
        epg.filter { it.epgChannelIdMatches(channelId) }
            .filter { it.stopEpochMs > now - 2 * 60 * 60 * 1000 }
            .sortedBy { it.startEpochMs }

    private fun EpgProgramme.epgChannelIdMatches(id: String): Boolean =
        channelId == id || channelId.equals(id, ignoreCase = true)

    /** Catch-up: برامج انتهت خلال آخر 24 ساعة ولها رابط قابل لإعادة التشغيل عبر Xtream */
    fun catchUpProgrammes(epg: List<EpgProgramme>, now: Long = System.currentTimeMillis()): List<EpgProgramme> =
        epg.filter { it.stopEpochMs in (now - 24 * 60 * 60 * 1000) until now }
            .sortedByDescending { it.startEpochMs }
            .take(200)
}
