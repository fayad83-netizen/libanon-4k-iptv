package com.libanon4k.tv.data.model

/** نوع قائمة التشغيل — M3U أو Xtream Codes */
enum class PlaylistType { M3U_URL, M3U_FILE, XTREAM }

data class Playlist(
    val id: Long = 0,
    val name: String,
    val type: PlaylistType,
    /** M3U: رابط الملف. Xtream: رابط السيرفر بدون /player_api.php */
    val url: String = "",
    val username: String = "",
    val password: String = "",
    /** رابط EPG XMLTV اختياري (لـ M3U) */
    val epgUrl: String = "",
    val addedAt: Long = System.currentTimeMillis(),
)

data class Category(
    val id: String,
    val name: String,
    val type: CategoryType,
)

enum class CategoryType { LIVE, MOVIE, SERIES }

data class Channel(
    val id: String,                 // tvg-id أو stream_id
    val name: String,
    val group: String,              // اسم التصنيف
    val logoUrl: String = "",
    val streamUrl: String,
    val epgChannelId: String = "",
    val isFavorite: Boolean = false,
)

data class VodItem(
    val id: String,
    val title: String,
    val type: CategoryType,         // MOVIE أو SERIES
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val plot: String = "",
    val year: String = "",
    val rating: String = "",
    val genre: String = "",
    val duration: String = "",
    val streamUrl: String = "",     // للأفلام
    val categoryId: String = "",
    val categoryName: String = "",
    val isFavorite: Boolean = false,
)

data class Episode(
    val id: String,
    val seriesId: String,
    val season: Int,
    val episodeNum: Int,
    val title: String,
    val streamUrl: String,
    val duration: String = "",
)

data class EpgProgramme(
    val channelId: String,
    val title: String,
    val description: String = "",
    val startEpochMs: Long,
    val stopEpochMs: Long,
) {
    val isNow: Boolean get() {
        val now = System.currentTimeMillis()
        return now in startEpochMs until stopEpochMs
    }
}

/** حالة التفعيل — placeholder فقط، لا يوجد دفع حقيقي في هذا الإصدار */
data class ActivationState(
    val deviceId: String,
    val macAddress: String,
    val trialStartEpochMs: Long,
    val trialDays: Int = 7,
    val activated: Boolean = false,
) {
    val trialEndsEpochMs: Long get() = trialStartEpochMs + trialDays * 24L * 60 * 60 * 1000
    val trialActive: Boolean get() = !activated && System.currentTimeMillis() < trialEndsEpochMs
    val trialDaysLeft: Int get() {
        val left = (trialEndsEpochMs - System.currentTimeMillis()) / (24L * 60 * 60 * 1000)
        return left.coerceAtLeast(0).toInt()
    }
}

enum class AppTheme(val label: String) { DARK("Dark"), LIGHT("Light"), BLUE("Blue") }
