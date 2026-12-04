package com.daniebeler.pfpixelix.domain.service.pixelfed.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedCreateCollectionRequest(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("visibility") val visibility: String? = null,
    @SerialName("sort") val sort: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("status_ids") val statusIds: List<String>? = null
)
