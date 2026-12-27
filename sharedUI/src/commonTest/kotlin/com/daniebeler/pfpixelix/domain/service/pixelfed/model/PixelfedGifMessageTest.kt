package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import com.daniebeler.pfpixelix.domain.model.Message
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class PixelfedGifMessageTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun message(mediaType: String, meta: String) = json.decodeFromString<PixelfedDirectMessageItemDto>(
        """{"id":"1","type":"video","media":[{"id":"2","type":"$mediaType","url":"https://example.com/a.mp4",
            "preview_url":null,"optimized_url":null,"blurhash":null,"description":null,"license":null,"meta":$meta}]}"""
    ).toDomain()

    @Test
    fun convertedGifIsNotAVideo() {
        val message = message("gifv", """{"original":{"width":320,"height":240,"aspect":1.33}}""")
        assertEquals(Message.TYPE_GIFV, message.type)
        assertEquals(320, message.mediaWidth)
        assertEquals(240, message.mediaHeight)
    }

    @Test
    fun videoStaysAVideo() {
        val message = message("video", "null")
        assertEquals("video", message.type)
        assertEquals(null, message.mediaWidth)
    }
}
