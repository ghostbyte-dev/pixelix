package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Message
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedDirectMessagesResponseDto(
    @SerialName("data") val data: List<PixelfedDirectMessageItemDto> = emptyList(),
    @SerialName("meta") val meta: PixelfedDirectMessagesMetaDto? = null
)

@Serializable
data class PixelfedDirectMessagesMetaDto(
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("newest_id") val newestId: String? = null,
    @SerialName("oldest_id") val oldestId: String? = null
)

@Serializable
data class PixelfedDirectMessageItemDto(
    @SerialName("id") val id: String,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("sender_id") val senderId: String? = null,
    @SerialName("is_author") val isAuthor: Boolean? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("text") val text: String? = null,
    @SerialName("media") val media: List<PixelfedMediaAttachmentDto> = emptyList(),
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("in_reply_to_id") val inReplyToId: String? = null,
    @SerialName("edited_at") val editedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("likes_count") val likesCount: Int = 0,
    @SerialName("liked") val liked: Boolean = false,
    @SerialName("liked_by") val likedBy: List<String> = emptyList()
)

fun PixelfedDirectMessageItemDto.toDomain(): Message {
    val attachment = this.media.firstOrNull()
    val originalMedia = attachment?.meta?.original
    return Message(
        hidden = this.sensitive ?: false,
        id = this.id,
        isAuthor = this.isAuthor ?: false,
        reportId = this.id,
        seen = true,
        text = this.text ?: "",
        timeAgo = this.createdAt ?: "",
        // Pixelfed converts GIFs to videos, only the attachment tells them apart
        type = if (attachment?.type == Message.TYPE_GIFV) Message.TYPE_GIFV else this.type ?: "text",
        media = attachment?.url,
        senderId = this.senderId,
        timestamp = this.createdAt.orEmpty(),
        likesCount = maxOf(this.likesCount, if (this.liked) 1 else 0),
        liked = this.liked,
        likedByIds = this.likedBy,
        mediaWidth = originalMedia?.width,
        mediaHeight = originalMedia?.height
    )
}

fun PixelfedDirectMessagesResponseDto.toDomain(conversationId: String): Chat {
    return Chat(
        avatar = "",
        id = conversationId,
        isLocal = true,
        messages = this.data.map { it.toDomain() },
        muted = false,
        name = "",
        timeAgo = "",
        url = "",
        username = "",
        hasMore = this.meta?.hasMore ?: false
    )
}
