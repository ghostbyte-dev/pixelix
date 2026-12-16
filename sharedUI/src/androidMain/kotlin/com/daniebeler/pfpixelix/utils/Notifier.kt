package com.daniebeler.pfpixelix.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.daniebeler.pfpixelix.AppActivity
import com.daniebeler.pfpixelix.R
import com.daniebeler.pfpixelix.domain.model.PushNotification
import java.util.concurrent.ThreadLocalRandom

class Notifier(var context: Context) {
    private val channelId = context.packageName
    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    fun showNotification(
        notification: PushNotification,
        accountId: String? = null
    ) {

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return
        }

        val deepLinkIntent = Intent(
            context,
            AppActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigation_destination", "push_notification")
            if (accountId != null) {
                putExtra("account_id", accountId)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            ThreadLocalRandom.current().nextInt(),
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extras = android.os.Bundle().apply {
            if (accountId != null) {
                putString("account_id", accountId)
            }
        }

        val notificationBuilder =
            Notification.Builder(context, channelId)

        val builtNotification =
            notificationBuilder
                .setExtras(extras)
                .setTicker(notification.body)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setContentTitle(notification.title)
                .setContentText(notification.body)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_SOCIAL)
                .setOnlyAlertOnce(true)
                .setStyle(Notification.BigTextStyle().bigText(notification.body))
                .build()

        val notificationId =
            ThreadLocalRandom.current().nextInt()
        nm.notify(accountId, notificationId, builtNotification)
    }

    private fun createNotificationChannel() {
        val name = context.getString(R.string.notifications)
        val descriptionText = context.getString(R.string.notification_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel =
            NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
        nm.createNotificationChannel(channel)
    }
}
