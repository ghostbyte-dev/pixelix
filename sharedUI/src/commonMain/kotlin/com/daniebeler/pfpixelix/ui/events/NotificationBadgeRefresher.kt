package com.daniebeler.pfpixelix.ui.events

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.service.general.NotificationService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Inject
@SingleIn(AppScope::class)
class NotificationBadgeRefresher(
    private val session: Session,
    private val notificationService: NotificationService,
    private val badgeState: NotificationBadgeState,
    private val pushNotificationIntentHandler: PushNotificationIntentHandler
) {
    private var started = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        if (started) return
        started = true
        scope.launch {
            combine(session.credentials, session.backendType) { creds, _ -> creds != null }
                .distinctUntilChanged()
                .collectLatest { loggedIn ->
                    if (loggedIn) {
                        coroutineScope {
                            launch { refreshInternal() }
                            launch {
                                pushNotificationIntentHandler.pushRefreshSignals.collect {
                                    refreshInternal()
                                }
                            }
                        }
                    } else {
                        badgeState.clear()
                    }
                }
        }
    }

    fun refresh() {
        if (session.credentials.value == null) return
        scope.launch {
            refreshInternal()
        }
    }

    private suspend fun refreshInternal() {
        notificationService.getUnreadCount().collect { resource ->
            if (resource is Resource.Success) badgeState.update(resource.data)
        }
    }
}