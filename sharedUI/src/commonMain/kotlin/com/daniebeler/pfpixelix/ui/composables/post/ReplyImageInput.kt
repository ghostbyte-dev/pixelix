package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.ui.composables.direct_messages.chat.SelectedImagePreview
import com.daniebeler.pfpixelix.utils.receiveImages
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.photo
import pixelix.app.generated.resources.select_from_gallery

/** The image or GIF attached to the comment being written, if there is one. */
@Composable
internal fun ReplyImagePreview(viewModel: PostViewModel) {
    viewModel.selectedReplyImage?.let { image ->
        SelectedImagePreview(
            image = image,
            onRemove = { viewModel.removeSelectedReplyImage() },
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

/** A button to attach an image or GIF to a comment, or null if the server doesn't support that. */
@Composable
internal fun attachReplyImageButton(viewModel: PostViewModel): (@Composable () -> Unit)? {
    val capabilities by viewModel.capabilities.collectAsState()
    if (!capabilities.post.supportsMediaInComments) return null

    val imagePicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Single,
        onError = { viewModel.replyAttachmentError = it.message.orEmpty() },
        onResult = { image -> image?.let { viewModel.selectReplyImage(it) } }
    )
    return {
        IconButton(
            onClick = { imagePicker.launch() },
            enabled = !viewModel.ownReplyState.isLoading
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.photo),
                contentDescription = stringResource(Res.string.select_from_gallery)
            )
        }
    }
}

/** Accepts images and GIFs from the keyboard, if the server supports them in comments. */
@Composable
internal fun Modifier.receiveReplyImages(viewModel: PostViewModel): Modifier {
    val capabilities by viewModel.capabilities.collectAsState()
    if (!capabilities.post.supportsMediaInComments) return this
    return receiveImages(
        onImage = { viewModel.selectReplyImage(it) },
        onError = { viewModel.replyAttachmentError = it.message.orEmpty() }
    )
}
