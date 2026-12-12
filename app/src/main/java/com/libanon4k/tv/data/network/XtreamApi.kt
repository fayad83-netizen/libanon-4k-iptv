package com.libanon4k.tv.data.network

import com.libanon4k.tv.data.model.Category
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Channel
import com.libanon4k.tv.data.model.Episode
import com.libanon4k.tv.data.model.VodItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * عميل Xtream Codes API — بدون Retrofit لتقليل الاعتماديات.
 * النهايات المستخدمة (القياسية في Xtream):
 *   GET {server}/player_api.php?username=X&password=Y
 *   GET {server}/player_api.php?username=X&password=Y&action=get_live_categories
 *   GET ...&action=get_live_streams&category_id=ID
 *   GET ...&action=get_vod_categories / get_vod_streams / get_series_categories
 *   GET ...&action=get_series_info&series_id=ID
 *   GET ...&action=get_simple_data_table&stream_id=ID  (EPG قصير)
 * روابط التشغيل:
 *   Live: {server}/live/{user}/{pass}/{stream_id}.ts
 *   VOD:  {server}/movie/{user}/{pass}/{stream_id}.{ext}
 *   Series:{server}/series/{user}/{pass}/{episode_id}.{ext}
 */
class XtreamApi(
    private val server: String,
    private val username: String,
    private val password: String,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "IPTVSmartersPlayer")
                    .header("Accept", "*/*")
                    .build()
            )
        }
        .build(),
) {
    // تطبيع الرابط: إضافة http:// إن غابت، وحذف /player_api.php إن لصقه المستخدم
    private val base = server.trim().trimEnd('/')
        .removeSuffix("/player_api.php").trimEnd('/')
        .let { if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it" }

    private fun enc(v: String): String =
        java.net.URLEncoder.encode(v, "UTF-8").replace("+", "%20")

    @Volatile private var lastError: String = ""

    data class AuthResult(val ok: Boolean, val message: String, val expDateEpochSec: Long? = null)

    private suspend fun getJson(url: String): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    lastError = "HTTP ${resp.code} من السيرفر"
                    return@withContext null
                }
                resp.body?.string()?.let { JSONObject(it) }
            }
        } catch (e: Exception) {
            lastError = e.message ?: e.javaClass.simpleName
            null
        }
    }

    private suspend fun getArray(url: String): JSONArray = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext JSONArray()
                val body = resp.body?.string() ?: return@withContext JSONArray()
                // بعض السيرفرات ترجع {} بدل [] عند عدم وجود عناصر
                if (body.trim().startsWith("{")) JSONArray() else JSONArray(body)
            }
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun api(action: String? = null, extra: Map<String, String> = emptyMap()): String {
        val url = "$base/player_api.php?username=${enc(username)}&password=${enc(password)}"
        if (action == null) return url
        val extras = extra.entries.joinToString("&") { "${it.key}=${it.value}" }
        return "$url&action=$action" + if (extras.isNotEmpty()) "&$extras" else ""
    }

    /** التحقق من الحساب — يرجع user_info.auth و exp_date */
    suspend fun authenticate(): AuthResult {
        val json = getJson(api()) ?: return AuthResult(false, lastError.ifBlank { "No response from server" })
        val userInfo = json.optJSONObject("user_info") ?: return AuthResult(false, "Invalid response")
        val auth = userInfo.optInt("auth", 0) == 1
        val status = userInfo.optString("status", "")
        val exp = userInfo.optString("exp_date", "").toLongOrNull()
        return if (auth) AuthResult(true, status.ifBlank { "OK" }, exp)
        else AuthResult(false, userInfo.optString("message", "Authentication failed"))
    }

    suspend fun liveCategories(): List<Category> {
        val arr = getArray(api("get_live_categories"))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Category(o.optString("category_id"), o.optString("category_name"), CategoryType.LIVE)
        }
    }

    suspend fun liveStreams(categoryId: String? = null, categoryNames: Map<String, String> = emptyMap()): List<Channel> {
        val extra = if (categoryId != null) mapOf("category_id" to categoryId) else emptyMap()
        val arr = getArray(api("get_live_streams", extra))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val streamId = o.optString("stream_id")
            // stream_type يرجع "live" وليس امتداداً — رابط التشغيل الصحيح ينتهي بـ .ts
            Channel(
                id = streamId,
                name = o.optString("name"),
                group = categoryNames[o.optString("category_id")] ?: o.optString("category_id"),
                logoUrl = o.optString("stream_icon"),
                streamUrl = "$base/live/${enc(username)}/${enc(password)}/$streamId.ts",
                epgChannelId = o.optString("epg_channel_id"),
            )
        }
    }

    suspend fun vodCategories(): List<Category> {
        val arr = getArray(api("get_vod_categories"))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Category(o.optString("category_id"), o.optString("category_name"), CategoryType.MOVIE)
        }
    }

    suspend fun vodStreams(categoryId: String? = null, categoryNames: Map<String, String> = emptyMap()): List<VodItem> {
        val extra = if (categoryId != null) mapOf("category_id" to categoryId) else emptyMap()
        val arr = getArray(api("get_vod_streams", extra))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val streamId = o.optString("stream_id")
            val ext = o.optString("container_extension", "mp4").ifBlank { "mp4" }
            VodItem(
                id = streamId,
                title = o.optString("name"),
                type = CategoryType.MOVIE,
                posterUrl = o.optString("stream_icon"),
                backdropUrl = o.optString("backdrop_path").let { if (it.isNotBlank()) it else o.optString("stream_icon") },
                plot = o.optString("plot"),
                year = o.optString("year"),
                rating = o.optString("rating"),
                genre = o.optString("genre"),
                duration = o.optString("duration"),
                streamUrl = "$base/movie/${enc(username)}/${enc(password)}/$streamId.$ext",
                categoryId = o.optString("category_id"),
                categoryName = categoryNames[o.optString("category_id")] ?: "",
            )
        }
    }

    suspend fun seriesCategories(): List<Category> {
        val arr = getArray(api("get_series_categories"))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Category(o.optString("category_id"), o.optString("category_name"), CategoryType.SERIES)
        }
    }

    suspend fun seriesList(categoryId: String? = null, categoryNames: Map<String, String> = emptyMap()): List<VodItem> {
        val extra = if (categoryId != null) mapOf("category_id" to categoryId) else emptyMap()
        val arr = getArray(api("get_series", extra))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            VodItem(
                id = o.optString("series_id"),
                title = o.optString("name"),
                type = CategoryType.SERIES,
                posterUrl = o.optString("cover"),
                backdropUrl = o.optString("backdrop_path").let { if (it.isNotBlank()) it else o.optString("cover") },
                plot = o.optString("plot"),
                year = o.optString("year"),
                rating = o.optString("rating"),
                genre = o.optString("genre"),
                categoryId = o.optString("category_id"),
                categoryName = categoryNames[o.optString("category_id")] ?: "",
            )
        }
    }

    /** حلقات مسلسل: get_series_info -> episodes { season: [ {id, episode_num, title, container_extension} ] } */
    suspend fun seriesEpisodes(seriesId: String): List<Episode> {
        val json = getJson(api("get_series_info", mapOf("series_id" to seriesId))) ?: return emptyList()
        val episodesObj = json.optJSONObject("episodes") ?: return emptyList()
        val out = mutableListOf<Episode>()
        val seasons = episodesObj.keys()
        while (seasons.hasNext()) {
            val seasonKey = seasons.next()
            val seasonNum = seasonKey.toIntOrNull() ?: 1
            val arr = episodesObj.optJSONArray(seasonKey) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val epId = o.optString("id")
                val ext = o.optString("container_extension", "mp4").ifBlank { "mp4" }
                out += Episode(
                    id = epId,
                    seriesId = seriesId,
                    season = seasonNum,
                    episodeNum = o.optInt("episode_num", i + 1),
                    title = o.optString("title").ifBlank { "Episode ${o.optInt("episode_num", i + 1)}" },
                    streamUrl = "$base/series/${enc(username)}/${enc(password)}/$epId.$ext",
                    duration = o.optString("duration"),
                )
            }
        }
        return out.sortedWith(compareBy({ it.season }, { it.episodeNum }))
    }

    companion object {
        fun isValidServerUrl(url: String): Boolean {
            val parsed = url.trim().toHttpUrlOrNull() ?: return false
            return parsed.scheme in listOf("http", "https")
        }
    }
}
