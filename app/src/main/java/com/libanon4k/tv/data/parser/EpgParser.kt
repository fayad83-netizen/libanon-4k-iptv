package com.libanon4k.tv.data.parser

import android.util.Xml
import com.libanon4k.tv.data.model.EpgProgramme
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * محلّل XMLTV EPG.
 * الصيغة: <tv><programme start="20261208150000 +0000" stop="..." channel="id">
 *             <title>News</title><desc>...</desc></programme></tv>
 * يستخدم XmlPullParser (متوفر في Android) ويتجاهل القنوات غير المطلوبة عند الحاجة.
 * الوقت بصيغة yyyyMMddHHmmss مع إزاحة المنطقة الزمنية.
 */
object EpgParser {

    private val dateFormat = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun parse(input: InputStream, maxProgrammes: Int = 20_000): List<EpgProgramme> {
        val programmes = mutableListOf<EpgProgramme>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, "UTF-8")
        var event = parser.eventType
        var channelId: String? = null
        var start = 0L
        var stop = 0L
        var title = ""
        var desc = ""
        var textTag: String? = null
        while (event != XmlPullParser.END_DOCUMENT && programmes.size < maxProgrammes) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "programme" -> {
                            channelId = parser.getAttributeValue(null, "channel")
                            start = parseDate(parser.getAttributeValue(null, "start"))
                            stop = parseDate(parser.getAttributeValue(null, "stop"))
                            title = ""; desc = ""
                        }
                        "title", "desc" -> textTag = parser.name
                    }
                }
                XmlPullParser.TEXT -> {
                    when (textTag) {
                        "title" -> title = parser.text
                        "desc" -> desc = parser.text
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "programme" -> {
                            if (channelId != null && title.isNotBlank() && start > 0 && stop > start) {
                                programmes += EpgProgramme(channelId!!, title, desc, start, stop)
                            }
                            channelId = null
                        }
                        "title", "desc" -> textTag = null
                    }
                }
            }
            event = parser.next()
        }
        return programmes
    }

    /** "20261208150000 +0000" -> epoch ms (مع احترام الإزاحة إن وُجدت) */
    fun parseDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        // أول 14 رقماً هي التاريخ/الوقت؛ ما بعدها إزاحة مثل +0300
        val digits = trimmed.take(14)
        return try {
            var base = dateFormat.parse(digits)?.time ?: 0L
            val offsetPart = trimmed.drop(14).trim() // "+0300" أو "-0500"
            if (offsetPart.length >= 5) {
                val sign = if (offsetPart[0] == '-') -1 else 1
                val hours = offsetPart.substring(1, 3).toIntOrNull() ?: 0
                val mins = offsetPart.substring(3, 5).toIntOrNull() ?: 0
                val offsetMs = sign * (hours * 60 + mins) * 60_000L
                base -= offsetMs // الوقت المعطى محلي لتلك الإزاحة -> حوّله إلى UTC
            }
            base
        } catch (e: Exception) {
            0L
        }
    }
}
