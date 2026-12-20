package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedReadConversationRequest(
    @SerialName("message_id") val messageId: String? = null
)

@Serializable
data class PixelfedReadConversationResponseDto(
    @SerialName("id") val id: String,
    @SerialName("state") val state: String? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("muted") val muted: Boolean = false,
    @SerialName("hidden") val hidden: Boolean = false,
    @SerialName("last_read_message_id") val lastReadMessageId: String? = null
)
