package com.daniebeler.pfpixelix.utils

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import co.touchlab.kermit.Logger
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

@OptIn(ExperimentalFoundationApi::class)
@Composable
actual fun Modifier.receiveImages(
    onImage: (PlatformFile) -> Unit,
    onError: (Throwable) -> Unit
): Modifier {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnImage by rememberUpdatedState(onImage)
    val currentOnError by rememberUpdatedState(onError)

    val listener = remember(context, scope) {
        ReceiveContentListener { content ->
            if (!content.hasMediaType(MediaType.Image)) return@ReceiveContentListener content

            var image: Uri? = null
            val remaining = content.consume { item ->
                val uri = item.uri?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
                // Only one image can be attached, further ones are dropped.
                if (uri != null && image == null) image = uri
                uri != null
            }
            image?.let { uri ->
                scope.launch {
                    try {
                        currentOnImage(copyToCache(context, uri, content))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Logger.e(e) { "Unable to read the received image" }
                        currentOnError(e)
                    }
                }
            }
            remaining
        }
    }
    return contentReceiver(listener)
}

/**
 * Access to a received [uri] is only temporary, so its bytes are copied right away. [content] owns
 * the read permission granted by the keyboard and has to stay referenced until that is done.
 */
@OptIn(ExperimentalFoundationApi::class)
private suspend fun copyToCache(
    context: Context,
    uri: Uri,
    content: TransferableContent
): PlatformFile = withContext(Dispatchers.IO) {
    val mimeType = context.contentResolver.getType(uri)
        ?: content.clipMetadata.clipDescription.filterMimeTypes("image/*")?.firstOrNull()
        ?: throw IOException("Unknown image type")
    // The upload derives the MIME type from the file extension.
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        ?: mimeType.substringAfter('/').substringBefore('.')

    val directory = File(context.cacheDir, "received_images").apply { mkdirs() }
    val file = File.createTempFile("image", ".$extension", directory)
    try {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the received image")
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
    } catch (e: Exception) {
        file.delete()
        throw e
    }
    PlatformFile(file)
}
