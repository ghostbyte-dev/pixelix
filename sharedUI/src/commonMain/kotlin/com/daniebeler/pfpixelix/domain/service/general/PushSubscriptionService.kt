package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedPushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.VernissagePushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

interface PushSubscriptionService {
    fun subscribe(subscriptionDto: SubscribePushNotificationRequest, token: String? = null): Flow<Resource<Unit>>
}

@Inject
@SingleIn(AppScope::class)
class PushSubscriptionServiceDelegate(
    private val session: Session,
    private val pixelfed: PixelfedPushSubscriptionService,
    private val vernissage: VernissagePushSubscriptionService
) : PushSubscriptionService {

    private val current: PushSubscriptionService
        get() = when (session.backendType.value) {
            BackendType.VERNISSAGE -> vernissage
            else -> pixelfed
        }

    override fun subscribe(subscriptionDto: SubscribePushNotificationRequest, token: String?) =
        current.subscribe(subscriptionDto, token)
}
