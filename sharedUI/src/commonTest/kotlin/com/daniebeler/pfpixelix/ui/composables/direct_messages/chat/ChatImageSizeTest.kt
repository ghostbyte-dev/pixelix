package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatImageSizeTest {
    @Test
    fun smallImageKeepsItsOwnSize() {
        assertEquals(DpSize(80.dp, 60.dp), chatImageSize(80f, 60f))
    }

    @Test
    fun highImageIsScaledDown() {
        assertEquals(DpSize(210.dp, 420.dp), chatImageSize(1000f, 2000f))
    }

    @Test
    fun extremelyHighImageIsCropped() {
        assertEquals(DpSize(105.dp, 420.dp), chatImageSize(100f, 3600f))
    }

    @Test
    fun imageWithTextIsAtLeastMinWidth() {
        assertEquals(DpSize(200.dp, 200.dp), chatImageSize(100f, 100f, minWidth = 200.dp))
        assertEquals(DpSize(200.dp, 420.dp), chatImageSize(100f, 3600f, minWidth = 200.dp))
    }
}
