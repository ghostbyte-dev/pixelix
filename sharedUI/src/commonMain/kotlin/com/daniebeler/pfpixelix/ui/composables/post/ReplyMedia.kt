package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.MediaAttachment
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.utils.rememberBlurHashBitmap
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.autoplay
import pixelix.app.generated.resources.delete_reply
import pixelix.app.generated.resources.eye_off
import pixelix.app.generated.resources.sensitive_nsfw_media

/** Media previews of a reply; tapping one opens it fullscreen. */
@Composable
internal fun ReplyMedia(
    reply: Post,
    viewModel: PostViewModel,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val attachments = reply.mediaAttachments
    if (attachments.isEmpty()) return

    // Saveable, so that revealed media stays revealed when scrolled out of the lazy list.
    var revealed by rememberSaveable(reply.id) { mutableStateOf(false) }
    var openedMedia by remember(reply.id) { mutableStateOf<MediaAttachment?>(null) }
    val hidden = reply.sensitive && viewModel.blurSensitiveContent && !revealed

    val onClick: (MediaAttachment) -> Unit = { attachment ->
        if (hidden) revealed = true else openedMedia = attachment
    }

    if (attachments.size == 1) {
        val attachment = attachments.first()
        ReplyMediaPreview(
            attachment = attachment,
            hidden = hidden,
            onClick = { onClick(attachment) },
            onLongClick = onLongClick,
            modifier = modifier.heightIn(max = 220.dp).aspectRatio(attachment.previewAspectRatio())
        )
    } else {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            attachments.forEach { attachment ->
                ReplyMediaPreview(
                    attachment = attachment,
                    hidden = hidden,
                    onClick = { onClick(attachment) },
                    onLongClick = onLongClick,
                    modifier = Modifier.height(150.dp).aspectRatio(attachment.previewAspectRatio())
                )
            }
        }
    }

    openedMedia?.let {
        MediaDialog(it, closeDialog = { openedMedia = null }, postViewModel = viewModel)
    }
}

@Composable
private fun ReplyMediaPreview(
    attachment: MediaAttachment,
    hidden: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier
) {
    val blurHashBitmap = rememberBlurHashBitmap(attachment.blurHash)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .combinedClickable(
                onLongClickLabel = onLongClick?.let { stringResource(Res.string.delete_reply) },
                onLongClick = onLongClick,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (blurHashBitmap != null) {
            Image(
                blurHashBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }

        if (hidden) {
            Icon(
                imageVector = vectorResource(Res.drawable.eye_off),
                contentDescription = stringResource(Res.string.sensitive_nsfw_media),
                modifier = Modifier.size(36.dp)
            )
        } else if (attachment.isGif) {
            GifVideo(
                url = attachment.url,
                onSizeKnown = {},
                modifier = Modifier.matchParentSize().semantics {
                    attachment.description?.let { contentDescription = it }
                }
            )
        } else {
            AsyncImage(
                model = attachment.previewUrl ?: attachment.url,
                contentDescription = attachment.description,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            if (attachment.type == "video") {
                Icon(
                    imageVector = vectorResource(Res.drawable.autoplay),
                    contentDescription = null,
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
                            CircleShape
                        )
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
        }
    }
}

// Clamped so that extreme panoramas or screenshots remain recognizable and tappable.
private fun MediaAttachment.previewAspectRatio(): Float =
    aspectRatio?.toFloat()?.takeIf { it.isFinite() && it > 0f }?.coerceIn(0.5f, 2.5f)
        ?: if (type == "video") 16f / 9f else 1f
