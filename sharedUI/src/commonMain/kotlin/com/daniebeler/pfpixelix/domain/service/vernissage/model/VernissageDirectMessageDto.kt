package com.daniebeler.pfpixelix.domain.service.vernissage.model

import com.daniebeler.pfpixelix.domain.model.Message
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageDirectMessageDto(
    @SerialName("id") val id: String,
    @SerialName("conversationId") val conversationId: String,
    @SerialName("publishedAt") val publishedAt: String? = null,
    @SerialName("deletedAt") val deletedAt: String? = null,
    @SerialName("author") val author: VernissageAccountDto,
    @SerialName("recipients") val recipients: List<VernissageAccountDto> = emptyList(),
    @SerialName("status") val status: VernissagePostDto? = null
)

fun VernissageDirectMessageDto.toDomain(
    currentAccountId: String?,
    formattedTime: String
): Message {
    val text = this.status?.let { status ->
        status.content?.takeIf { it.isNotBlank() } ?: status.contentText
    }.orEmpty()

    val mediaUrl = this.status?.mediaAttachments?.firstOrNull()?.originalFile?.url
    val type = if (mediaUrl != null) "photo" else "text"

    val senderName = this.author.displayname?.takeIf { it.isNotBlank() }
        ?: this.author.username

    val timestamp = this.publishedAt ?: this.status?.createdAt.orEmpty()
    val statusId = this.status?.id?.takeIf { it.isNotBlank() } ?: this.id
    val isDeleted = !this.deletedAt.isNullOrBlank() || !this.status?.deletedAt.isNullOrBlank()

    // The count can lag behind the user's own like, so count that one at least
    val likesCount = this.status?.let { status ->
        if (status.favourited) maxOf(status.favouritesCount, 1) else status.favouritesCount
    } ?: 0

    return Message(
        hidden = this.status?.sensitive ?: false,
        id = statusId,
        isAuthor = currentAccountId != null && this.author.id == currentAccountId,
        reportId = statusId,
        seen = false,
        text = text,
        timeAgo = formattedTime,
        type = type,
        media = mediaUrl,
        senderId = this.author.id,
        senderName = senderName,
        senderAvatar = this.author.avatar,
        timestamp = timestamp,
        isDeleted = isDeleted,
        likesCount = likesCount,
        liked = this.status?.favourited ?: false
    )
}
