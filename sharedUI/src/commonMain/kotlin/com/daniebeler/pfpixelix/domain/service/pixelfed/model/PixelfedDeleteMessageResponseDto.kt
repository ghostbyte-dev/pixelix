package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedDeleteMessageResponseDto(
    @SerialName("deleted") val deleted: Boolean = false
)
