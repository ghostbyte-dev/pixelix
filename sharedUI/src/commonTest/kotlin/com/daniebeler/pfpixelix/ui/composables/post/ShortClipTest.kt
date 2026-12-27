package com.daniebeler.pfpixelix.ui.composables.post

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortClipTest {
    @Test
    fun onlyShortVideosCountAsClips() {
        assertTrue(isShortClip(5_000))
        assertTrue(isShortClip(10_000))
        assertFalse(isShortClip(10_001))
    }

    @Test
    fun unknownDurationIsNotAClip() {
        assertFalse(isShortClip(null))
        assertFalse(isShortClip(0))
    }
}
