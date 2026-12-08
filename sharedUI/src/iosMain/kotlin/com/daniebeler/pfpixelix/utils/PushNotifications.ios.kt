package com.daniebeler.pfpixelix.utils

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.UIKit.UIApplication
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.milliseconds

object ApnsTokenHolder {
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token

    fun onToken(hex: String) {
        _token.value = hex
    }
}

object PushNotificationHandlerHolder {
    private var pendingTap = false
    private var pendingReceive = false
    private var pendingTapAccount: String? = null

    var onNotificationTapped: ((String?) -> Unit)? = null
        set(value) {
            field = value
            if (value != null && pendingTap) {
                pendingTap = false
                val acc = pendingTapAccount
                pendingTapAccount = null
                value.invoke(acc)
            }
        }

    var onNotificationReceived: (() -> Unit)? = null
        set(value) {
            field = value
            if (value != null && pendingReceive) {
                pendingReceive = false
                value.invoke()
            }
        }

    fun notifyTapped(accountId: String? = null) {
        val handler = onNotificationTapped
        if (handler != null) {
            handler.invoke(accountId)
        } else {
            pendingTap = true
            pendingTapAccount = accountId
        }
    }

    fun notifyReceived() {
        val handler = onNotificationReceived
        if (handler != null) {
            handler.invoke()
        } else {
            pendingReceive = true
        }
    }
}

private suspend fun requestPushPermission(): Boolean = suspendCoroutine { cont ->
    UNUserNotificationCenter.currentNotificationCenter()
        .requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { granted, _ -> cont.resume(granted) }
}

private suspend fun subscribeEndpoint(
    pushSubscriptionService: PushSubscriptionService,
    apnsToken: String,
    keys: WebPushKeyPair,
    token: String? = null
) {
    val endpoint = "https://vernissage-relay.fly.dev/push/${keys.environment}/$apnsToken/${keys.subscriptionId}"
    Logger.d(tag = "PixelixPush") { "Subscribing push endpoint: $endpoint" }

    pushSubscriptionService.subscribe(
        SubscribePushNotificationRequest(
            endpoint = endpoint,
            userAgentPublicKey = keys.publicKey,
            auth = keys.auth
        ),
        token = token
    ).collect { resource ->
        when (resource) {
            is Resource.Loading -> Logger.d(tag = "PixelixPush") { "Subscribe: loading" }
            is Resource.Success -> Logger.d(tag = "PixelixPush") { "Subscribe: success" }
            is Resource.Error -> Logger.e(tag = "PixelixPush") { "Subscribe: error - ${resource.message}" }
        }
    }
}

actual suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    activeUser: String,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit,
    token: String?
) {
    val keys = WebPushKeyProviderHolder.provider.loadOrCreate(activeUser)
    if (keys == null) {
        Logger.d("pushNotifications") { "push notifications key generation failed" }
        return
    }

    if (!requestPushPermission()) {
        Logger.d("pushNotifications") { "push permission denied" }
        return
    }

    withContext(Dispatchers.Main) {
        UIApplication.sharedApplication.registerForRemoteNotifications()
    }

    val apnsToken = withTimeoutOrNull(15_000.milliseconds) {
        ApnsTokenHolder.token.first { !it.isNullOrBlank() }
    }

    if (apnsToken.isNullOrBlank()) {
        Logger.w(tag = "PixelixPush") { "APNs token not yet available; skipping immediate subscribe" }
        return
    }

    subscribeEndpoint(
        pushSubscriptionService = pushSubscriptionService,
        apnsToken = apnsToken,
        keys = keys,
        token = token
    )
}
