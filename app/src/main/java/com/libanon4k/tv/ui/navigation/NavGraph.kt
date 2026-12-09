package com.libanon4k.tv.ui.navigation

/** مسارات التنقل في التطبيق — كلها تُفتح من الشاشة الرئيسية */
object Routes {
    const val HOME = "home"
    const val DEVICE = "device"               // شاشة الجهاز / التفعيل
    const val ADD_PLAYLIST = "add_playlist"   // إضافة قائمة M3U / Xtream
    const val CHANGE_SERVER = "change_server" // تغيير سيرفر Xtream
    const val LIVE = "live"
    const val MOVIES = "movies"
    const val SERIES = "series"
    const val CATCH_UP = "catch_up"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val DETAILS = "details/{type}/{id}" // type: movie|series, id: stream/series id
    const val PLAYER = "player?url={url}&title={title}&id={id}&type={type}&poster={poster}"

    fun details(type: String, id: String) = "details/$type/$id"
    fun player(url: String, title: String, id: String, type: String, poster: String = ""): String {
        val enc = { s: String -> java.net.URLEncoder.encode(s, "UTF-8") }
        return "player?url=${enc(url)}&title=${enc(title)}&id=${enc(id)}&type=$type&poster=${enc(poster)}"
    }
}
