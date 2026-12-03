package com.daniebeler.pfpixelix.domain.model

data class NewMessage(
    val conversationId: String,
    val message: String? = null,
    val type: String = "text",
    val mediaIds: List<String>? = null,
    val inReplyToId: String? = null,
    val sensitive: Boolean? = null
)