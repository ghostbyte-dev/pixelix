package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedStartConversationRequestDto(
    @SerialName("recipient_ids") val recipientIds: List<String>
)
