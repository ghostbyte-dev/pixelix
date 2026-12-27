package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaTypeSupportTest {
    private val withoutGif = listOf("image/jpeg", "image/png", "image/webp", "video/mp4")

    @Test
    fun rejectsTypeMissingFromServerList() {
        assertTrue(isUnsupportedMediaType("image/gif", withoutGif))
    }

    @Test
    fun acceptsListedType() {
        assertFalse(isUnsupportedMediaType("image/gif", withoutGif + "image/gif"))
        assertFalse(isUnsupportedMediaType("IMAGE/PNG", withoutGif))
    }

    @Test
    fun leavesUnknownCasesToTheServer() {
        assertFalse(isUnsupportedMediaType("image/gif", null))
        assertFalse(isUnsupportedMediaType("image/gif", emptyList()))
        // FileService.getMimeType returns "null" if the type can't be determined
        assertFalse(isUnsupportedMediaType("null", withoutGif))
    }
}
