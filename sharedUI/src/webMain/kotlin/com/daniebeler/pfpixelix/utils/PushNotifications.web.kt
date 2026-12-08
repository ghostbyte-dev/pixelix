package com.daniebeler.pfpixelix.utils

import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService

actual suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    activeUser: String,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit,
    token: String?
) {
}
