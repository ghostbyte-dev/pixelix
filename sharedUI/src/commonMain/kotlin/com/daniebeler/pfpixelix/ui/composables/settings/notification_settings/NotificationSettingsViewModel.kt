package com.daniebeler.pfpixelix.ui.composables.settings.notification_settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.service.platform.Platform
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
class NotificationSettingsViewModel(
    private val platform: Platform
): ViewModel() {
    var hasPushNotificationPermission by mutableStateOf(platform.hasPushNotificationPermission())

    fun refreshPermissionState() {
        hasPushNotificationPermission = platform.hasPushNotificationPermission()
    }

    fun openAppSettings() {
        platform.openAppSettings()
    }

    fun goToUnifiedPushWebsite() {
        platform.openUrl("https://unifiedpush.org")
    }
}