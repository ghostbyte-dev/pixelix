package com.daniebeler.pfpixelix.domain.service.pixelfed.model.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedNewReportRequest (
    @SerialName("report_type") val reportType: String,
    @SerialName("object_id") val objectId: String,
    @SerialName("object_type") val objectType: PixelfedReportObjectType
)

@Serializable
enum class PixelfedReportObjectType {
    @SerialName("post") POST, @SerialName("user") USER
}