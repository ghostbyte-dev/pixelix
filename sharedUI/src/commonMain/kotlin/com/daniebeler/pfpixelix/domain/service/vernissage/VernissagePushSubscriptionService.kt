package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import dev.zacsweers.metro.Inject
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode

@Inject
class VernissagePushSubscriptionService(
    private val api: VernissageApi,
    private val tokenRefresher: VernissageTokenRefresher,
    private val preferences: UserPreferences
) : PushSubscriptionService {

    override fun subscribe(
        subscriptionDto: SubscribePushNotificationRequest,
        credentials: Credentials
    ) = loadResource {
        val baseUrl = credentials.serverUrl.trimEnd('/')
        val url = "$baseUrl/api/v1/push-subscriptions"
        val created = withAuthRetry(credentials) { token ->
            api.subscribePushNotifications(
                url = url,
                authorization = "Bearer $token",
                subscribeDto = subscriptionDto
            )
        }
        val subscriptionId = created.id
        if (!subscriptionId.isNullOrBlank()) {
            preferences.setPushSubscriptionId(credentials.key(), subscriptionId)
        }
    }

    override suspend fun unsubscribe(credentials: Credentials) {
        val accountKey = credentials.key()
        val subscriptionId = preferences.getPushSubscriptionId(accountKey)
        if (subscriptionId.isNullOrBlank()) return

        val url = "${credentials.serverUrl.trimEnd('/')}/api/v1/push-subscriptions/$subscriptionId"
        try {
            withAuthRetry(credentials) { token ->
                api.deletePushSubscription(
                    url = url,
                    authorization = "Bearer $token"
                )
            }
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.NotFound) throw e
        } finally {
            preferences.setPushSubscriptionId(accountKey, null)
        }
    }

    private suspend inline fun <T> withAuthRetry(
        credentials: Credentials,
        block: (token: String) -> T
    ): T {
        return try {
            block(credentials.token)
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.Unauthorized) {
                val refreshed = tokenRefresher.refreshSessionToken(credentials)
                block(refreshed.token)
            } else {
                throw e
            }
        }
    }
}
