package com.libanon4k.tv.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class EpgParserTest {
    @Test
    fun parsesXmlTvProgramme() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <tv><programme start="20261208150000 +0000" stop="20261208160000 +0000" channel="cnn">
            <title>Evening News</title><desc>Top stories</desc></programme></tv>"""
        val list = EpgParser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals(1, list.size)
        assertEquals("Evening News", list[0].title)
        assertEquals("cnn", list[0].channelId)
        assertTrue(list[0].stopEpochMs > list[0].startEpochMs)
    }

    @Test
    fun parseDateHandlesOffset() {
        // 15:00 +0300 == 12:00 UTC
        val withOffset = EpgParser.parseDate("20261208150000 +0300")
        val utc = EpgParser.parseDate("20261208120000 +0000")
        assertEquals(utc, withOffset)
    }
}
