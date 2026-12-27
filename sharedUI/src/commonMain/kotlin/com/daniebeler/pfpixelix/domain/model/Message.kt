package com.daniebeler.pfpixelix.domain.model

data class Message(
    val hidden: Boolean,
    val id: String,
    val isAuthor: Boolean,
    val reportId: String,
    val seen: Boolean,
    val text: String = "",
    val timeAgo: String,
    val type: String,
    val media: String?,
    val senderId: String? = null,
    val senderName: String? = null,
    val senderAvatar: String? = null,
    val timestamp: String = "",
    val isDeleted: Boolean = false,
    val likesCount: Int = 0,
    /** Whether the current user likes this message. */
    val liked: Boolean = false,
    /** Only filled if the server sends the likers along with the message. */
    val likedByIds: List<String> = emptyList(),
    /** The dimensions of the media in pixels, if the server sends them. */
    val mediaWidth: Int? = null,
    val mediaHeight: Int? = null
) {
    companion object {
        /** A GIF that the server converted to a video. */
        const val TYPE_GIFV = MediaAttachment.TYPE_GIFV
    }
}