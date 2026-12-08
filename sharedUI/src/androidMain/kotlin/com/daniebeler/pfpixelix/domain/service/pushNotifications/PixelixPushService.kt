package com.daniebeler.pfpixelix.domain.service.pushNotifications

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.MyApplication.Companion.appComponent
import com.daniebeler.pfpixelix.domain.model.PushNotification
import com.daniebeler.pfpixelix.domain.service.general.BackendType
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.VernissagePushPayloadDto
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import com.daniebeler.pfpixelix.utils.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import org.unifiedpush.android.connector.keys.DefaultKeyManager


class PixelixPushService : PushService() {
    private val context = this

    private val pushSubscriptionRepository: PushSubscriptionService
        get() = appComponent.pushSubscriptionService

    override fun onNewEndpoint(endpoint: PushEndpoint, instance: String) {
        Logger.d(tag="PixelixPush") { "new endpoint" + endpoint.url }
        val keyManager = DefaultKeyManager(context)
        val publicKeySet = keyManager.getPublicKeySet(instance) ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                Logger.d(tag = "PixelixPush") { "About to subscribe for $instance" }
                val availableSessions = appComponent.authService.getAvailableSessions()
                val targetCreds = availableSessions.sessions.values.firstOrNull {
                    it.key() == instance || it.accountId == instance
                }
                if (targetCreds == null || targetCreds.backendType != BackendType.VERNISSAGE) {
                    Logger.d(tag = "PixelixPush") { "Skipping subscribe: no Vernissage session for $instance" }
                    return@launch
                }

                pushSubscriptionRepository.subscribe(
                    SubscribePushNotificationRequest(
                        endpoint = endpoint.url,
                        userAgentPublicKey = publicKeySet.pubKey,
                        auth = publicKeySet.auth
                    ),
                    credentials = targetCreds
                ).collect { resource ->
                    when (resource) {
                        is Resource.Loading -> Logger.d(tag = "PixelixPush") { "Subscribe: loading" }
                        is Resource.Success -> Logger.d(tag = "PixelixPush") { "Subscribe: success" }
                        is Resource.Error -> Logger.e(tag = "PixelixPush") { "Subscribe: error - ${resource.message}" }
                    }
                }
            } catch (e: Exception) {
                Logger.e(tag = "PixelixPush", throwable = e) { "Subscribe threw" }
            }
        }
    }

    override fun onMessage(message: PushMessage, instance: String) {
        if (!message.decrypted) {
            Logger.w(tag = "PixelixPush") { "Received undecrypted push message for $instance" }
            return
        }
        val payloadText = message.content.toString(Charsets.UTF_8)
        Logger.d(tag = "PixelixPush") { "message" }
        Logger.d(tag = "PixelixPush") { payloadText }
        appComponent.pushNotificationIntentHandler.onPushActivity()
        val notification = decodeMessage(payloadText)
        if (notification != null) {
            Notifier(context).showNotification(notification, accountId = instance)
        }
    }

    override fun onRegistrationFailed(
        reason: FailedReason,
        instance: String
    ) {
        Logger.d(tag="PixelixPush") {
            "registration failed: " + reason.name
        }
    }

    override fun onUnregistered(instance: String) {
    }

    private fun decodeMessage(message: String): PushNotification? {
        val payload = try {
            Json.decodeFromString<VernissagePushPayloadDto>(message)
        } catch (e: Exception) {
            Logger.e(tag = "PixelixPush", throwable = e) { "Failed to parse push payload" }
            return null
        }
        return payload.toDomain()
    }
}