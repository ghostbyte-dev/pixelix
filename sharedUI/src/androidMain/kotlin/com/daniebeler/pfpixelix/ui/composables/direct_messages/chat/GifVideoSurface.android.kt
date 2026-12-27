package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import org.openani.mediamp.MediampPlayer
import org.openani.mediamp.compose.MediampPlayerSurface
import org.openani.mediamp.exoplayer.ExoPlayerMediampPlayer
import kotlin.math.roundToInt

/**
 * Mediamp's own surface is a SurfaceView, which is drawn outside of the view hierarchy and can't be
 * relied on to follow the rounded corners of a message. A TextureView is drawn like any other view.
 */
@Composable
internal actual fun GifVideoSurface(player: MediampPlayer, modifier: Modifier) {
    val exoPlayer = (player as? ExoPlayerMediampPlayer)?.impl
    if (exoPlayer == null) {
        MediampPlayerSurface(player, modifier)
        return
    }
    // Restarting through Mediamp when the media ends doesn't work here: it pauses ExoPlayer at the end,
    // and the delayed report of that pause cancels the restart.
    LaunchedEffect(exoPlayer) { exoPlayer.repeatMode = Player.REPEAT_MODE_ONE }
    val properties by player.mediaProperties.collectAsState()
    val width = properties?.videoWidth ?: 0
    val height = properties?.videoHeight ?: 0

    Box(modifier.clipToBounds()) {
        AndroidView(
            factory = { context -> TextureView(context).apply { isOpaque = false } },
            update = { exoPlayer.setVideoTextureView(it) },
            onRelease = { exoPlayer.clearVideoTextureView(it) },
            modifier = Modifier.cover(if (width > 0 && height > 0) width.toFloat() / height else null)
        )
    }
}

/** Fills the parent and exceeds it where needed to keep the [ratio], as a TextureView would stretch. */
private fun Modifier.cover(ratio: Float?) = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val placeable = measurable.measure(
        when {
            ratio == null -> Constraints.fixed(width, height)
            width > height * ratio -> Constraints.fixed(width, (width / ratio).roundToInt())
            else -> Constraints.fixed((height * ratio).roundToInt(), height)
        }
    )
    layout(width, height) {
        placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
    }
}
