package com.daniebeler.pfpixelix.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MediaAttachmentTest {
    private fun attachment(type: String, previewUrl: String?) = MediaAttachment(
        id = "1", url = "original", previewUrl = previewUrl, thumbnail = "thumbnail", aspectRatio = null,
        metadata = null, blurHash = null, type = type, description = null, license = null, place = null
    )

    @Test
    fun gifWithoutPreviewUsesThumbnailInsteadOfVideo() {
        assertEquals("thumbnail", attachment(MediaAttachment.TYPE_GIFV, previewUrl = null).stillUrl)
    }

    @Test
    fun otherMediaKeepsPreviewOrOriginal() {
        assertEquals("preview", attachment("image", previewUrl = "preview").stillUrl)
        assertEquals("original", attachment("image", previewUrl = null).stillUrl)
    }
}
