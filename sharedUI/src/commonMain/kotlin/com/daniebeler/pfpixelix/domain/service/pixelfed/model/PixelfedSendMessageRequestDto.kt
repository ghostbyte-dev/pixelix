package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedSendMessageRequestDto(
    @SerialName("message") val message: String? = null,
    @SerialName("media_ids") val mediaIds: List<String>? = null,
    @SerialName("in_reply_to_id") val inReplyToId: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("type") val type: String? = null
)
