package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

/**
 * Whether the server is known to reject [mimeType]. If the file's type or the server's
 * [supportedMimeTypes] are unknown, the server has to decide during the upload.
 */
internal fun isUnsupportedMediaType(mimeType: String, supportedMimeTypes: List<String>?): Boolean =
    '/' in mimeType &&
            !supportedMimeTypes.isNullOrEmpty() &&
            supportedMimeTypes.none { it.equals(mimeType, ignoreCase = true) }
