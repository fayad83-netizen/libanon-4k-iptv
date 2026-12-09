package com.libanon4k.tv.data.parser

import com.libanon4k.tv.data.model.Category
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Channel

/**
 * محلّل M3U / M3U8.
 * يدعم صيغة:
 *   #EXTM3U
 *   #EXTINF:-1 tvg-id="..." tvg-name="..." tvg-logo="..." group-title="News",Channel Name
 *   http://server/stream.m3u8
 * وكذلك الأسطر بدون EXTINF (رابط فقط).
 * Pure Kotlin — بدون مكتبات خارجية، وقابل للاختبار وحدوياً.
 */
object M3uParser {

    data class ParseResult(
        val channels: List<Channel>,
        val categories: List<Category>,
    )

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String): ParseResult {
        val channels = mutableListOf<Channel>()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        var i = 0
        var counter = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val attrs = attrRegex.findAll(line).associate { it.groupValues[1] to it.groupValues[2] }
                // الاسم بعد آخر فاصلة
                val displayName = line.substringAfterLast(",", "").trim()
                    .ifEmpty { attrs["tvg-name"] ?: "Channel ${++counter}" }
                // الرابط هو السطر التالي غير التعليقي
                var url = ""
                var j = i + 1
                while (j < lines.size) {
                    val next = lines[j]
                    if (!next.startsWith("#")) { url = next; break }
                    j++
                }
                if (url.isNotBlank()) {
                    val group = attrs["group-title"] ?: "All Channels"
                    channels += Channel(
                        id = attrs["tvg-id"]?.ifBlank { null } ?: "m3u-$counter",
                        name = displayName,
                        group = group,
                        logoUrl = attrs["tvg-logo"] ?: "",
                        streamUrl = url,
                        epgChannelId = attrs["tvg-id"] ?: "",
                    )
                    counter++
                    i = j
                }
            } else if (!line.startsWith("#")) {
                // رابط وحيد بدون EXTINF — اسم افتراضي من الرابط
                channels += Channel(
                    id = "m3u-$counter",
                    name = line.substringAfterLast("/").substringBefore("?").ifBlank { "Channel $counter" },
                    group = "All Channels",
                    streamUrl = line,
                )
                counter++
            }
            i++
        }
        val categories = channels.map { it.group }.distinct().map {
            Category(id = it, name = it, type = CategoryType.LIVE)
        }
        return ParseResult(channels, categories)
    }
}
