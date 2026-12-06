package com.daniebeler.pfpixelix.utils

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.UIKit.UIApplication
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.milliseconds

actual fun initializePushNotifications(
    context: Any?,
    activeUser: String,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
    UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
        val status = settings?.authorizationStatus
        if (status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional) {
            dispatch_async(dispatch_get_main_queue()) {
                UIApplication.sharedApplication.registerForRemoteNotifications()
            }
        }
    }
}

object ApnsTokenHolder {
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token

    fun onToken(hex: String) {
        _token.value = hex
        PushSubscriptionSync.onTokenUpdated(hex)
    }
}

object PushNotificationHandlerHolder {
    private var pendingTap = false
    private var pendingReceive = false

    var onNotificationTapped: (() -> Unit)? = null
        set(value) {
            field = value
            if (value != null && pendingTap) {
                pendingTap = false
                value.invoke()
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

    fun notifyTapped() {
        val handler = onNotificationTapped
        if (handler != null) {
            handler.invoke()
        } else {
            pendingTap = true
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

private object PushSubscriptionSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingService: PushSubscriptionService? = null
    private var pendingUser: String? = null
    private var lastSubscribedPair: Pair<String, String>? = null

    fun setPending(service: PushSubscriptionService, activeUser: String) {
        pendingService = service
        pendingUser = activeUser
    }

    fun markSubscribed(activeUser: String, apnsToken: String) {
        lastSubscribedPair = activeUser to apnsToken
    }

    fun onTokenUpdated(apnsToken: String) {
        if (apnsToken.isBlank()) return
        val service = pendingService ?: return
        val activeUser = pendingUser ?: return
        if (lastSubscribedPair == (activeUser to apnsToken)) return
        val keys = WebPushKeyProviderHolder.provider.loadOrCreate(activeUser) ?: return

        scope.launch {
            subscribeEndpoint(
                pushSubscriptionService = service,
                activeUser = activeUser,
                apnsToken = apnsToken,
                keys = keys
            )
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
    activeUser: String,
    apnsToken: String,
    keys: WebPushKeyPair
) {
    val endpoint = "https://vernissage-relay.fly.dev/push/${keys.environment}/$apnsToken/${keys.subscriptionId}"
    Logger.d(tag = "PixelixPush") { "Subscribing push endpoint: $endpoint" }

    pushSubscriptionService.subscribe(
        SubscribePushNotificationRequest(
            endpoint = endpoint,
            userAgentPublicKey = keys.publicKey,
            auth = keys.auth
        )
    ).collect { resource ->
        when (resource) {
            is Resource.Loading -> Logger.d(tag = "PixelixPush") { "Subscribe: loading" }
            is Resource.Success -> {
                PushSubscriptionSync.markSubscribed(activeUser, apnsToken)
                Logger.d(tag = "PixelixPush") { "Subscribe: success" }
            }
            is Resource.Error -> Logger.e(tag = "PixelixPush") { "Subscribe: error - ${resource.message}" }
        }
    }
}

actual suspend fun registerPushAfterLogin(
    pushSubscriptionService: PushSubscriptionService,
    activeUser: String
) {
    val keys = WebPushKeyProviderHolder.provider.loadOrCreate(activeUser)
    if (keys == null) {
        Logger.d("pushNotifications") { "push notifications key generation failed" }
        return
    }

    PushSubscriptionSync.setPending(pushSubscriptionService, activeUser)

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
        activeUser = activeUser,
        apnsToken = apnsToken,
        keys = keys
    )
}