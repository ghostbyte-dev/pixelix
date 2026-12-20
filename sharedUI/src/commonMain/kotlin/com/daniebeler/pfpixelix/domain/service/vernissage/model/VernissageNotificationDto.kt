package com.daniebeler.pfpixelix.domain.service.vernissage.model

import com.daniebeler.pfpixelix.domain.model.Notification
import com.daniebeler.pfpixelix.domain.model.NotificationType
import com.daniebeler.pfpixelix.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageNotificationDto(
    @SerialName("byUser") val byUser: VernissageAccountDto,
    @SerialName("conversationId") val conversationId: String? = null,
    @SerialName("id") val id: String,
    @SerialName("notificationType") val type: VernissageNotificationType,
    @SerialName("status") val post: VernissagePostDto? = null,
    @SerialName("createdAt") val createdAt: String
): DtoMappable<Notification> {
    override fun toDomain(): Notification {
        return Notification(
            account = this.byUser.toDomain(),
            id = this.id,
            type = this.type.toDomain(),
            post = this.post?.toDomain(),
            createdAt = this.createdAt,
            conversationId = this.conversationId
        )
    }
}

@Serializable
enum class VernissageNotificationType {
    @SerialName("mention") MENTION,
    @SerialName("status") STATUS,
    @SerialName("reblog") REBLOG,
    @SerialName("follow") FOLLOW,
    @SerialName("followRequest") FOLLOW_REQUEST,
    @SerialName("favourite") FAVOURITE,
    @SerialName("update") UPDATE,
    @SerialName("newComment") NEW_COMMENT,
    @SerialName("directMessage") DIRECT_MESSAGE,
    UNDEFINED;

    fun toDomain(): NotificationType {
        return when (this) {
            MENTION -> NotificationType.MENTION
            STATUS -> NotificationType.STATUS
            REBLOG -> NotificationType.REBLOG
            FOLLOW -> NotificationType.FOLLOW
            FOLLOW_REQUEST -> NotificationType.FOLLOW_REQUEST
            FAVOURITE -> NotificationType.FAVOURITE
            UPDATE -> NotificationType.UPDATE
            NEW_COMMENT -> NotificationType.NEW_COMMENT
            DIRECT_MESSAGE -> NotificationType.DIRECT_MESSAGE
            UNDEFINED -> NotificationType.UNDEFINED
        }
    }
}