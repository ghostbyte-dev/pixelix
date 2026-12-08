package com.daniebeler.pfpixelix.utils

import android.content.Context
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import org.unifiedpush.android.connector.UnifiedPush
import org.unifiedpush.android.connector.keys.DefaultKeyManager

actual suspend fun registerPushNotifications(
    context: Any?,
    pushSubscriptionService: PushSubscriptionService,
    credentials: Credentials,
    distributorPreference: String,
    setDistributorPreference: (distributor: String) -> Unit
) {
    val ctx = context as Context
    val keyManager = DefaultKeyManager(ctx)
    val accountKey = credentials.key()

    val distributors = UnifiedPush.getDistributors(ctx)
    val hasPreferenceDistributor = distributors.firstOrNull { it == distributorPreference }
    Logger.d("pushNotification") {
        "user: $accountKey"
    }
    Logger.d("pushNotification") {
        "distributors found: ${distributors.size} ($distributors)"
    }
    if (hasPreferenceDistributor != null) {
        Logger.d("pushNotification") {
            "using preference distributor: $distributorPreference"
        }
        UnifiedPush.saveDistributor(ctx, distributorPreference)
    } else {
        Logger.d("pushNotification") {
            "not using preference distributor: $distributorPreference"
        }
        if (distributors.isEmpty()) {
            return
        }
        val selected = distributors.firstOrNull { it != ctx.packageName } ?: distributors.first()
        UnifiedPush.saveDistributor(ctx, selected)
        setDistributorPreference(selected)
    }

    UnifiedPush.register(ctx, accountKey, keyManager = keyManager)
}
