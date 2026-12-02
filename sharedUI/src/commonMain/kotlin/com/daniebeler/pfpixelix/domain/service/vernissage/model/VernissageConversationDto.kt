package com.daniebeler.pfpixelix.domain.service.vernissage.model

import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.PixelfedAccountDto
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.PixelfedPostDto
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageConversationDto(
    @SerialName("id") val id: String,
    @SerialName("hasUnreadMessages") val hasUnreadMessages: Boolean,
    @SerialName("participants") val participants: List<VernissageAccountDto>,
)

fun VernissageConversationDto.toDomain(): Conversation {
    return Conversation(
        id = this.id,
        unread = this.hasUnreadMessages,
        accounts = this.participants.map { it.toDomain() },
        lastPost = null
    )
}