package com.daniebeler.pfpixelix.domain.service.platform

import com.daniebeler.pfpixelix.domain.service.general.BackendType
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
import com.daniebeler.pfpixelix.utils.KmpContext
import com.daniebeler.pfpixelix.utils.KmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile

@Inject
expect class Platform(
    context: KmpContext,
    prefs: UserPreferences
) {
    fun toSafeUri(platformFile: PlatformFile): KmpUri

    /** Starts browser-side OAuth during the user gesture. Non-web platforms do nothing. */
    fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean

    /** Returns data prepared by the web launcher, or null when OAuth must start in the app. */
    suspend fun consumePreparedAuthData(): PreparedAuthData?
    fun openUrl(url: String)
    fun dismissBrowser()
    fun shareText(text: String)
    fun pinWidget()
    suspend fun hasPushNotificationPermission(): Boolean
    fun openAppSettings()
    fun clearDeliveredNotifications(accountId: String? = null)
    fun unregisterPushNotifications(accountKey: String, legacyAccountId: String? = null)
}

data class PreparedAuthData(
    val clientId: String,
    val clientSecret: String?
)

internal expect val Platform.redirectUrl: String
