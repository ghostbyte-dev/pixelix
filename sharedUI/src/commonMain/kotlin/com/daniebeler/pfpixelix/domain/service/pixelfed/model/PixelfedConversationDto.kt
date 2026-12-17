package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.domain.model.Visibility
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedDirectConversationsResponseDto(
    @SerialName("data") val data: List<PixelfedConversationDto> = emptyList(),
    @SerialName("meta") val meta: PixelfedDirectConversationMetaDto? = null
)

@Serializable
data class PixelfedDirectConversationMetaDto(
    @SerialName("filter") val filter: String? = null,
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("prev_cursor") val prevCursor: String? = null
)

@Serializable
data class PixelfedConversationDto(
    @SerialName("id") val id: String,
    @SerialName("type") val type: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("participants") val participants: List<PixelfedAccountDto> = emptyList(),
    @SerialName("participant_count") val participantCount: Int? = null,
    @SerialName("state") val state: String? = null,
    @SerialName("unread_count") val unreadCount: Int? = null,
    @SerialName("muted") val muted: Boolean? = null,
    @SerialName("hidden") val hidden: Boolean? = null,
    @SerialName("last_read_message_id") val lastReadMessageId: String? = null,
    @SerialName("last_message") val lastMessage: PixelfedDirectMessageDto? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class PixelfedDirectMessageDto(
    @SerialName("id") val id: String,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("sender_id") val senderId: String? = null,
    @SerialName("is_author") val isAuthor: Boolean? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("text") val text: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("in_reply_to_id") val inReplyToId: String? = null,
    @SerialName("edited_at") val editedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

fun PixelfedDirectMessageDto.toPost(): Post {
    return Post(
        id = this.id,
        mediaAttachments = emptyList(),
        account = Account(
            id = this.senderId ?: ""
        ),
        tags = emptyList(),
        favouritesCount = 0,
        content = this.text ?: "",
        replyCount = 0,
        createdAt = this.createdAt ?: "",
        url = "",
        sensitive = this.sensitive ?: false,
        spoilerText = "",
        favourited = false,
        reblogged = false,
        bookmarked = false,
        mentions = emptyList(),
        place = null,
        likedBy = null,
        visibility = Visibility.PUBLIC,
        inReplyToId = this.inReplyToId,
        reblogCount = 0,
        emojis = emptyList(),
        commentsDisabled = false,
        category = null
    )
}

fun PixelfedConversationDto.toDomain(): Conversation {
    val count = this.unreadCount ?: 0
    val unread = count > 0
    return Conversation(
        id = this.id,
        unread = unread,
        unreadCount = count,
        accounts = this.participants.map { it.toDomain() },
        lastMessageText = this.lastMessage?.text,
        lastActivityAt = this.lastMessage?.createdAt ?: this.updatedAt,
        isMuted = this.muted ?: false,
        lastPost = this.lastMessage?.toPost(),
        isRequest = this.state == "request",
        isHidden = this.hidden ?: false
    )
}