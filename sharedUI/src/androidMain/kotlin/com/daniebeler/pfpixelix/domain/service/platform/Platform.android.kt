package com.daniebeler.pfpixelix.domain.service.platform

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.MyApplication
import com.daniebeler.pfpixelix.domain.service.general.BackendType
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
import com.daniebeler.pfpixelix.utils.KmpContext
import com.daniebeler.pfpixelix.utils.KmpUri
import com.daniebeler.pfpixelix.widget.notifications.NotificationWidgetReceiver
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import org.unifiedpush.android.connector.UnifiedPush
import java.io.File

@Inject
actual class Platform actual constructor(
    private val context: KmpContext,
    private val prefs: UserPreferences
) {
    actual fun toSafeUri(platformFile: PlatformFile): KmpUri {
        val file = File(platformFile.path)

        val authority = "${context.packageName}.fileprovider"

        val contentUri = FileProvider.getUriForFile(
            context,
            authority,
            file
        )

        return contentUri
    }

    actual fun prepareAuthBrowser(host: String, backendType: BackendType): Boolean = true

    actual suspend fun consumePreparedAuthData(): PreparedAuthData? = null

    actual fun openUrl(url: String) {
        val activity = MyApplication.currentActivity?.get()
        if (activity != null) {
            if (prefs.useInAppBrowser) {
                val intent = CustomTabsIntent.Builder().build()
                intent.launchUrl(activity, Uri.parse(url))
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                activity.startActivity(intent)
            }
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    actual fun shareText(text: String) {
        val activity = MyApplication.currentActivity?.get()
        if (activity != null) {
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, text)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, null)
            activity.startActivity(shareIntent)
        }
    }

    actual fun dismissBrowser() {}

    actual fun pinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val myProvider = ComponentName(context, NotificationWidgetReceiver::class.java)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(myProvider, null, null)
        }
    }

    actual suspend fun hasPushNotificationPermission(): Boolean {
        val test = NotificationManagerCompat.from(context).areNotificationsEnabled()
        Logger.d("notificationSettings") {
            "permission: $test"
        }
        return test
    }

    actual fun openAppSettings() {
        val intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
                .apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

        context.startActivity(intent)
    }

    actual fun clearDeliveredNotifications(accountId: String?) {
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager ?: return
        if (accountId.isNullOrEmpty()) {
            nm.cancelAll()
            return
        }
        val activeNotifications = nm.activeNotifications ?: return
        for (sbn in activeNotifications) {
            val extras = sbn.notification?.extras
            val notifAccountId = extras?.getString("account_id") ?: sbn.tag
            if (notifAccountId == accountId) {
                nm.cancel(sbn.tag, sbn.id)
            }
        }
    }

    actual fun unregisterPushNotifications(accountKey: String, legacyAccountId: String?) {
        UnifiedPush.unregister(context, accountKey)
        if (!legacyAccountId.isNullOrEmpty() && legacyAccountId != accountKey) {
            UnifiedPush.unregister(context, legacyAccountId)
        }
    }
}
