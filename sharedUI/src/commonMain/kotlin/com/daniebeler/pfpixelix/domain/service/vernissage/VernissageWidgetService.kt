package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.WidgetService
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.utils.loadVernissagePaginatedListResources
import dev.zacsweers.metro.Inject

@Inject
class VernissageWidgetService(
    private val api: VernissageApi
) : WidgetService {
    override fun getNotifications(maxNotificationId: String?) = loadVernissagePaginatedListResources {
        api.getNotifications(maxNotificationId)
    }

    override fun getLatestImage() = loadResource {
        api.getHomeTimeline(limit = 5).data.first().toDomain()
    }
}