package com.libanon4k.tv.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {
    @Test
    fun parsesExtinfChannels() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="cnn" tvg-logo="http://x/logo.png" group-title="News",CNN HD
            http://example.com/cnn.m3u8
            #EXTINF:-1 group-title="Sports",BeIN Sports
            http://example.com/bein.ts
        """.trimIndent()
        val result = M3uParser.parse(m3u)
        assertEquals(2, result.channels.size)
        assertEquals("CNN HD", result.channels[0].name)
        assertEquals("News", result.channels[0].group)
        assertEquals("http://x/logo.png", result.channels[0].logoUrl)
        assertEquals("http://example.com/cnn.m3u8", result.channels[0].streamUrl)
        assertTrue(result.categories.map { it.name }.containsAll(listOf("News", "Sports")))
    }

    @Test
    fun parsesBareUrlLines() {
        val result = M3uParser.parse("http://example.com/stream.m3u8")
        assertEquals(1, result.channels.size)
    }
}
