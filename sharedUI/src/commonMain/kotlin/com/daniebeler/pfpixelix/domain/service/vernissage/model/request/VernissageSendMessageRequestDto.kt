package com.daniebeler.pfpixelix.domain.service.vernissage.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VernissageSendMessageRequestDto(
    @SerialName("recipientIds") val recipientIds: List<String>,
    @SerialName("note") val note: String,
    @SerialName("attachmentIds") val attachmentIds: List<String> = emptyList(),
    @SerialName("replyToStatusId") val replyToStatusId: String? = null,
    @SerialName("sensitive") val sensitive: Boolean = false
)
