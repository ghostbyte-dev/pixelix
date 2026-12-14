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

    if (hasPreferenceDistributor != null) {
        UnifiedPush.saveDistributor(ctx, distributorPreference)
    } else {
        if (distributors.isEmpty()) {
            return
        }
        val selected = distributors.firstOrNull { it != ctx.packageName } ?: distributors.first()
        UnifiedPush.saveDistributor(ctx, selected)
        setDistributorPreference(selected)
    }

    UnifiedPush.register(ctx, accountKey, keyManager = keyManager)
}
