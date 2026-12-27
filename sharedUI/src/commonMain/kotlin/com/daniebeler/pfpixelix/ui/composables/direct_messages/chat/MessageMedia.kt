package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.ui.composables.post.GifVideo
import com.daniebeler.pfpixelix.ui.composables.post.VideoPlayerContent
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable

/** Resolution limit for loading images, independent of the size of the loading placeholder. */
private val MaxImageLoadSize = 480.dp

/**
 * The image, GIF or video of a message. A non-empty [time] is shown on top of it. Images are as wide as
 * their own dimensions require, but at least [minWidth]. [knownSize] avoids a size change once the
 * media is loaded. [onSilentClipDetected] is called for videos that are most likely converted GIFs.
 */
@Composable
fun MessageMedia(
    media: String,
    type: String,
    volumeOn: Boolean,
    onToggleVolume: () -> Unit,
    onClick: () -> Unit,
    time: String,
    minWidth: Dp = 0.dp,
    knownSize: Size? = null,
    onSilentClipDetected: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var imageSize by remember(media, type) { mutableStateOf(knownSize.takeIf { type == Message.TYPE_GIFV }) }
    val sizeModifier = if (type == "photo" || type == Message.TYPE_GIFV) {
        imageSize?.let {
            val size = chatImageSize(it.width, it.height, minWidth)
            // The aspect ratio keeps the height correct if the width doesn't fit
            Modifier.width(size.width).aspectRatio(size.width / size.height)
        } ?: Modifier.size(200.dp, 160.dp).background(MaterialTheme.colorScheme.surfaceContainer)
    } else {
        Modifier.fillMaxWidth()
    }

    Box(
        modifier = modifier
            .then(sizeModifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (type == "photo") {
            val context = LocalPlatformContext.current
            val loadSize = with(LocalDensity.current) { MaxImageLoadSize.roundToPx() }
            val request = remember(context, media, loadSize) {
                ImageRequest.Builder(context)
                    .data(media)
                    .size(loadSize)
                    .precision(Precision.INEXACT)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = "image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { state ->
                    val size = state.painter.intrinsicSize
                    imageSize = if (size.isSpecified && !size.isEmpty()) size else Size(200f, 200f)
                }
            )
            if (imageSize == null) {
                LoadingComposable(color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (type == Message.TYPE_GIFV) {
            GifVideo(
                url = media,
                onSizeKnown = { if (imageSize == null) imageSize = it },
                // Visible until the first frame is drawn
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)
            )
        } else if (type == "video") {
            VideoPlayerContent(
                id = "chat-${media}",
                url = media,
                aspectRatio = null,
                volumeOn = volumeOn,
                onToggleVolume = { onToggleVolume() },
                autoplay = false,
                allowFullscreenOnClick = true,
                onSilentClipDetected = onSilentClipDetected
            )
        }

        if (time.isNotEmpty()) {
            Text(
                text = time,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 1.2.em,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    // The video controls are at the bottom end
                    .align(if (type == "video") Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}