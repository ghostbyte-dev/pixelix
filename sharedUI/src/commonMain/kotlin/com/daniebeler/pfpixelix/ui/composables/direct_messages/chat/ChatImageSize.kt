package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

private const val MaxImageHeight = 420f

/** Images narrower than this width to height ratio are cropped. */
private const val MinImageRatio = 1f / 4f

/**
 * The size of an image in a chat, following its own dimensions with one pixel shown as one dp.
 * High images are scaled down, and images narrower than [minWidth] are scaled up as far as the
 * maximum height allows. The width can still exceed the space that is available.
 */
internal fun chatImageSize(imageWidth: Float, imageHeight: Float, minWidth: Dp = 0.dp): DpSize {
    val scale = minOf(MaxImageHeight / imageHeight, maxOf(1f, minWidth.value / imageWidth))
    val height = imageHeight * scale
    val width = maxOf(imageWidth * scale, height * MinImageRatio, minWidth.value)
    return DpSize(width.dp, height.dp)
}
