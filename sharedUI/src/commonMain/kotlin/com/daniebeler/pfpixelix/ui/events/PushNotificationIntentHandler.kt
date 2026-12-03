package com.daniebeler.pfpixelix.ui.events

import com.daniebeler.pfpixelix.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@Inject
@SingleIn(AppScope::class)
class PushNotificationIntentHandler {
    private val _pendingNotifications = Channel<Unit>(Channel.CONFLATED)
    val pendingNotifications = _pendingNotifications.receiveAsFlow()

    fun onNotificationsOpen() {
        _pendingNotifications.trySend(Unit)
    }
}