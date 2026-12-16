package com.daniebeler.pfpixelix.domain.service.pixelfed

import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject

@Inject
class PixelfedPushSubscriptionService : PushSubscriptionService {
    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = loadResource {
    }

    override suspend fun unsubscribe(credentials: Credentials) {
    }
}