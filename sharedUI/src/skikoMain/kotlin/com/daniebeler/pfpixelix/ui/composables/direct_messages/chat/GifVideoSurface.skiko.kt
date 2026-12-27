package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import org.openani.mediamp.MediampPlayer
import org.openani.mediamp.compose.MediampPlayerSurface
import org.openani.mediamp.features.AspectRatioMode
import org.openani.mediamp.features.VideoAspectRatio

@Composable
internal actual fun GifVideoSurface(player: MediampPlayer, modifier: Modifier) {
    LaunchedEffect(player) {
        player.features[VideoAspectRatio]?.setMode(AspectRatioMode.CROP)
    }
    MediampPlayerSurface(player, modifier)
}
