package com.daniebeler.pfpixelix.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.vinceglb.filekit.PlatformFile

/**
 * Lets a `TextFieldState` based text field accept images and GIFs inserted from the keyboard, the
 * clipboard or by drag and drop. Only supported on Android, a no-op everywhere else.
 */
@Composable
expect fun Modifier.receiveImages(
    onImage: (PlatformFile) -> Unit,
    onError: (Throwable) -> Unit
): Modifier
