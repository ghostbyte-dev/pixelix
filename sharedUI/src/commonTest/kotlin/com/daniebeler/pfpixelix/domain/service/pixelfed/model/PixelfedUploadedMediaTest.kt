package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class PixelfedUploadedMediaTest {

    @Test
    fun parsesUploadResponse() {
        // Same null handling as the app: the response omits optimized_url, meta and license.
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
        val attachment = json.decodeFromString<PixelfedMediaAttachmentDto>(
            """{"id":"198892","type":"document","url":"https://example.com/a.png?v=1","preview_url":"https://example.com/a.png?v=1","remote_url":null,"text_url":"https://example.com/a.png","description":"","blurhash":"U4Rfzst8?bt7ogayj[j[~pfQ9Goe%Mj[WBay"}"""
        ).toDomain()

        assertEquals("198892", attachment.id)
        assertEquals("https://example.com/a.png?v=1", attachment.url)
    }
}
