package com.daniebeler.pfpixelix.utils

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.SubscribePushNotificationRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.UIKit.UIApplication
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

private const val PUSH_RELAY_BASE_URL = "https://push.pixelix.social"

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

private data class RegisteredPushSession(
    val service: PushSubscriptionService,
    val credentials: Credentials,
    val keys: WebPushKeyPair
)

private val registeredSessions = mutableMapOf<String, RegisteredPushSession>()
private val subscribedTokensByAccount = mutableMapOf<String, String>()
private val stateMutex = Mutex()
private val subscribeMutex = Mutex()
private val pushScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
private var apnsObserverJob: Job? = null

private suspend fun requestPushPermission(): Boolean = suspendCancellableCoroutine { cont ->
    UNUserNotificationCenter.currentNotificationCenter()
        .requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { granted, _ ->
            if (cont.isActive) cont.resume(granted)
        }
}

private suspend fun subscribeEndpoint(
    pushSubscriptionService: PushSubscriptionService,
    apnsToken: String,
    keys: WebPushKeyPair,
    credentials: Credentials
): Boolean {
    val endpoint = "$PUSH_RELAY_BASE_URL/push/${keys.environment}/$apnsToken/${keys.subscriptionId}"
    Logger.d(tag = "PixelixPush") { "Subscribing push endpoint for ${credentials.key()}: $endpoint" }

    var succeeded = false
    pushSubscriptionService.subscribe(
        SubscribePushNotificationRequest(
            endpoint = endpoint,
            userAgentPublicKey = keys.publicKey,
            auth = keys.auth
        ),
        credentials = credentials
    ).collect { resource ->
        when (resource) {
            is Resource.Loading -> Logger.d(tag = "PixelixPush") { "Subscribe (${credentials.key()}): loading" }
            is Resource.Success -> {
                Logger.d(tag = "PixelixPush") { "Subscribe (${credentials.key()}): success" }
                succeeded = true
            }
            is Resource.Error -> Logger.e(tag = "PixelixPush") { "Subscribe (${credentials.key()}): error - ${resource.message}" }
        }
    }
    return succeeded
}

private suspend fun syncSubscriptions(apnsToken: String) {
    subscribeMutex.withLock {
        val pending = stateMutex.withLock {
            registeredSessions.entries
                .filter { (accountKey, _) -> subscribedTokensByAccount[accountKey] != apnsToken }
                .map { it.key to it.value }
        }
        for ((accountKey, session) in pending) {
            val stillRegistered = stateMutex.withLock {
                registeredSessions[accountKey] == session
            }
            if (!stillRegistered) continue

            val succeeded = subscribeEndpoint(
                pushSubscriptionService = session.service,
                apnsToken = apnsToken,
                keys = session.keys,
                credentials = session.credentials
            )
            if (succeeded) {
                stateMutex.withLock {
                    if (registeredSessions[accountKey] == session) {
                        subscribedTokensByAccount[accountKey] = apnsToken
                    }
                }
            }
        }
    }
}

private fun ensureApnsObserverStarted() {
    if (apnsObserverJob?.isActive == true) return
    apnsObserverJob = pushScope.launch {
        ApnsTokenHolder.token
            .filter { !it.isNullOrBlank() }
            .collect { apnsToken ->
                val token = apnsToken ?: return@collect
                syncSubscriptions(token)
            }
    }
}

fun unregisterPushSession(accountKey: String) {
    pushScope.launch {
        stateMutex.withLock {
            registeredSessions.remove(accountKey)
            subscribedTokensByAccount.remove(accountKey)
        }
    }
}

actual suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    credentials: Credentials,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
    val accountKey = credentials.key()
    val keys = WebPushKeyProviderHolder.provider.loadOrCreate(accountKey)
    if (keys == null) {
        Logger.d(tag = "pushNotifications") { "push notifications key generation failed for $accountKey" }
        return
    }

    stateMutex.withLock {
        registeredSessions[accountKey] = RegisteredPushSession(
            service = pushSubscriptionService,
            credentials = credentials,
            keys = keys
        )
        ensureApnsObserverStarted()
    }

    if (!requestPushPermission()) {
        Logger.d(tag = "pushNotifications") { "push permission denied" }
        return
    }

    withContext(Dispatchers.Main) {
        UIApplication.sharedApplication.registerForRemoteNotifications()
    }

    val currentToken = ApnsTokenHolder.token.value
    if (!currentToken.isNullOrBlank()) {
        syncSubscriptions(currentToken)
    }
}
