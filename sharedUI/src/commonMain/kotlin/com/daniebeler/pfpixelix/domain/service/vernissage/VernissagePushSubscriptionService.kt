package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject

@Inject
class VernissagePushSubscriptionService(
    private val api: VernissageApi
) : PushSubscriptionService {
    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        token: String?
    ) = loadResource {
        val authHeader = token?.let { "Bearer $it" }
        api.subscribePushNotifications(authorization = authHeader, subscribeDto = subscriptionDto)
    }
}