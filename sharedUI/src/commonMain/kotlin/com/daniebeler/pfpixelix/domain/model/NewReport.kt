package com.daniebeler.pfpixelix.domain.model

import com.daniebeler.pfpixelix.domain.service.pixelfed.model.request.PixelfedNewReportRequest
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.request.PixelfedReportObjectType

data class NewReport(
    val reportType: String,
    val objectId: String,
    val objectType: ReportObjectType
)

fun NewReport.toPixelfed(): PixelfedNewReportRequest {
    return PixelfedNewReportRequest(
        reportType = reportType,
        objectId = objectId,
        objectType = objectType.toPixelfed()
    )
}

enum class ReportObjectType {
    POST, USER
}

fun ReportObjectType.toPixelfed(): PixelfedReportObjectType = when (this) {
    ReportObjectType.POST -> PixelfedReportObjectType.POST
    ReportObjectType.USER -> PixelfedReportObjectType.USER
}