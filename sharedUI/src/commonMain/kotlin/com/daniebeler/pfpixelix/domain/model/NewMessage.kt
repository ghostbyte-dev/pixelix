package com.daniebeler.pfpixelix.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NewMessage(
    @SerialName("to_id") val toId: String,
    @SerialName("message") val message: String? = null,
    @SerialName("type") val type: String = "text",
    @SerialName("media_ids") val mediaIds: List<String>? = null,
    @SerialName("in_reply_to_id") val inReplyToId: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null
)