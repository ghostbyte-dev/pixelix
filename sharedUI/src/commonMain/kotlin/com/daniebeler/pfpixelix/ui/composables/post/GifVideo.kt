package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.domain.model.MediaAttachment
import com.daniebeler.pfpixelix.domain.service.general.NetworkProxy
import kotlinx.coroutines.flow.filterIsInstance
import org.openani.mediamp.MediampPlayer
import org.openani.mediamp.PlaybackEvent
import org.openani.mediamp.PlaybackException
import org.openani.mediamp.compose.rememberMediampPlayer
import org.openani.mediamp.features.AudioLevelController
import org.openani.mediamp.playUri

/**
 * Plays a GIF that the server converted to a video. It behaves like an animated image: muted,
 * looping and without controls. Independent of the coordinator for normal videos, so several GIFs
 * can play at once. [onSizeKnown] reports the dimensions of the video once it is loaded.
 */
@Composable
internal fun GifVideo(url: String, onSizeKnown: (Size) -> Unit, modifier: Modifier = Modifier) {
    val player = rememberMediampPlayer()
    var isVisible by remember { mutableStateOf(false) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val shouldPlay = isVisible && lifecycleState == Lifecycle.State.RESUMED
    val latestShouldPlay by rememberUpdatedState(shouldPlay)
    val latestOnSizeKnown by rememberUpdatedState(onSizeKnown)

    // Subscribe before opening: end events are not replayed by Mediamp.
    LaunchedEffect(player) {
        player.events.filterIsInstance<PlaybackEvent.MediaEnded>().collect {
            if (latestShouldPlay) player.play()
        }
    }
    LaunchedEffect(player) {
        player.mediaProperties.collect { properties ->
            val width = properties?.videoWidth ?: 0
            val height = properties?.videoHeight ?: 0
            if (width > 0 && height > 0) latestOnSizeKnown(Size(width.toFloat(), height.toFloat()))
        }
    }
    LaunchedEffect(player, url) {
        player.features[AudioLevelController]?.setMute(true)
        try {
            player.playUri(NetworkProxy.url(url), playWhenReady = latestShouldPlay)
        } catch (error: PlaybackException) {
            Logger.e(error) { "Unable to open GIF: $url" }
        }
    }
    LaunchedEffect(player, shouldPlay) {
        if (shouldPlay) player.play() else player.pause()
    }

    GifVideoSurface(
        player = player,
        modifier = modifier.onVisibilityChanged(minFractionVisible = 0.1f) { isVisible = it }
    )
}

/** A GIF at its own aspect ratio, as large as the available space allows. */
@Composable
internal fun GifAttachment(
    attachment: MediaAttachment,
    onSizeKnown: (Size) -> Unit,
    modifier: Modifier = Modifier
) {
    var ratio by remember(attachment.url) {
        mutableStateOf(attachment.aspectRatio?.toFloat()?.takeIf { it.isFinite() && it > 0f })
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        GifVideo(
            url = attachment.url,
            onSizeKnown = {
                if (ratio == null) ratio = it.width / it.height
                onSizeKnown(it)
            },
            modifier = Modifier.fillMaxWidth().aspectRatio(ratio ?: 1f)
        )
    }
}

/** Shows the video of the [player], cropped to fill the available space. */
@Composable
internal expect fun GifVideoSurface(player: MediampPlayer, modifier: Modifier)
