package com.daniebeler.pfpixelix.ui.events

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesReadTracker
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Inject
@SingleIn(AppScope::class)
class DirectMessagesBadgeRefresher(
    private val session: Session,
    private val dmService: DirectMessagesService,
    private val badgeState: DirectMessagesBadgeState,
    private val readTracker: DirectMessagesReadTracker,
    private val pushNotificationIntentHandler: PushNotificationIntentHandler
) {
    private var started = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        if (started) return
        started = true
        scope.launch {
            session.credentials
                .map { it?.accountId }
                .distinctUntilChanged()
                .collectLatest { accountId ->
                    if (!accountId.isNullOrEmpty()) {
                        coroutineScope {
                            launch { refreshInternal() }
                            launch {
                                readTracker.readConversations.collect {
                                    refreshInternal()
                                }
                            }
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
        val accountId = session.credentials.value?.accountId
        if (accountId.isNullOrEmpty()) return
        scope.launch {
            refreshInternal()
        }
    }

    private suspend fun refreshInternal() {
        dmService.getUnreadCount().collect { resource ->
            if (resource is Resource.Success) badgeState.update(resource.data)
        }
    }
}
