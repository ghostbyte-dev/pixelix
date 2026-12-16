package com.daniebeler.pfpixelix.domain.service.vernissage.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonIgnoreUnknownKeys
data class VernissagePushSubscriptionDto(
    @SerialName("id") val id: String? = null
)
