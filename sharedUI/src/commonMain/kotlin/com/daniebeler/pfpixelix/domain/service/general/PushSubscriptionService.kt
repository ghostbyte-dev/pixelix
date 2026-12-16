package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedPushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.VernissagePushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

interface PushSubscriptionService {
    fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ): Flow<Resource<Unit>>

    suspend fun unsubscribe(credentials: Credentials)
}

@Inject
@SingleIn(AppScope::class)
class PushSubscriptionServiceDelegate(
    private val pixelfed: PixelfedPushSubscriptionService,
    private val vernissage: VernissagePushSubscriptionService
) : PushSubscriptionService {

    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = when (credentials.backendType) {
        BackendType.VERNISSAGE -> vernissage.subscribe(subscriptionDto, credentials)
        BackendType.PIXELFED -> pixelfed.subscribe(subscriptionDto, credentials)
    }

    override suspend fun unsubscribe(credentials: Credentials) = when (credentials.backendType) {
        BackendType.VERNISSAGE -> vernissage.unsubscribe(credentials)
        BackendType.PIXELFED -> pixelfed.unsubscribe(credentials)
    }
}
