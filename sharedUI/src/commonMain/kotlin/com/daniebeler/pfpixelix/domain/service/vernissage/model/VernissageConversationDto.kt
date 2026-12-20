package com.daniebeler.pfpixelix.domain.service.vernissage.model

import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageConversationDto(
    @SerialName("id") val id: String,
    @SerialName("hasUnreadMessages") val hasUnreadMessages: Boolean = false,
    @SerialName("isMuted") val isMuted: Boolean? = null,
    @SerialName("lastActivityAt") val lastActivityAt: String? = null,
    @SerialName("lastReadAt") val lastReadAt: String? = null,
    @SerialName("lastStatusId") val lastStatusId: String? = null,
    @SerialName("participants") val participants: List<VernissageAccountDto> = emptyList(),
    @SerialName("summary") val summary: String? = null
) : DtoMappable<Conversation> {
    override fun toDomain(): Conversation {
        return Conversation(
            id = this.id,
            unread = this.hasUnreadMessages,
            unreadCount = if (this.hasUnreadMessages) 1 else 0,
            accounts = this.participants.map { it.toDomain() },
            lastMessageText = this.summary,
            lastActivityAt = this.lastActivityAt,
            isMuted = this.isMuted ?: false,
            lastPost = null
        )
    }
}