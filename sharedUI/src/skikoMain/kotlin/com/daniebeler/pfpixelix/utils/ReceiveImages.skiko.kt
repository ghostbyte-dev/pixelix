package com.daniebeler.pfpixelix.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.vinceglb.filekit.PlatformFile

@Composable
actual fun Modifier.receiveImages(
    onImage: (PlatformFile) -> Unit,
    onError: (Throwable) -> Unit
): Modifier = this
