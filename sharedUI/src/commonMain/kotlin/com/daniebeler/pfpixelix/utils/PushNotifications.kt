package com.daniebeler.pfpixelix.utils

import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.general.toCapabilities

expect suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    credentials: Credentials,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
)

suspend fun registerPushNotificationsForSessions(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    sessions: Collection<Credentials>,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
    for (sessionCreds in sessions) {
        if (!sessionCreds.backendType.toCapabilities().general.supportsPushNotifications) {
            continue
        }
        registerPushNotifications(
            context = context,
            pushSubscriptionService = pushSubscriptionService,
            credentials = sessionCreds,
            distributorPreference = distributorPreference,
            setDistributorPreference = setDistributorPreference
        )
    }
}
