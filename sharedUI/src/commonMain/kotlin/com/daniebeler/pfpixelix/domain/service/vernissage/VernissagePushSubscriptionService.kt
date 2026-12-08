package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode

@Inject
class VernissagePushSubscriptionService(
    private val api: VernissageApi,
    private val authService: VernissageAuthService
) : PushSubscriptionService {
    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = loadResource {
        val baseUrl = credentials.serverUrl.trimEnd('/')
        val url = "$baseUrl/api/v1/push-subscriptions"
        try {
            api.subscribePushNotifications(
                url = url,
                authorization = "Bearer ${credentials.token}",
                subscribeDto = subscriptionDto
            )
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.Unauthorized) {
                val refreshed = authService.refreshSessionToken(credentials)
                api.subscribePushNotifications(
                    url = url,
                    authorization = "Bearer ${refreshed.token}",
                    subscribeDto = subscriptionDto
                )
            } else {
                throw e
            }
        }
    }
}