package com.daniebeler.pfpixelix.ui.composables.notifications

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Notification
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.NotificationService
import com.daniebeler.pfpixelix.domain.service.platform.Platform
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.ui.events.NotificationBadgeState
import com.daniebeler.pfpixelix.ui.events.PushNotificationIntentHandler
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class NotificationsViewModel(
    private val notificationService: NotificationService,
    private val platform: Platform,
    private val badgeState: NotificationBadgeState,
    private val authService: AuthService,
    pushNotificationIntentHandler: PushNotificationIntentHandler
) : ViewModel() {

    var notificationsState by mutableStateOf(NotificationsState())
    var filter by mutableStateOf(NotificationsFilterEnum.All)
    private var isVisiting = false

    init {
        getNotificationsFirstLoad(false)
        pushNotificationIntentHandler.pushRefreshSignals.onEach {
            getNotificationsFirstLoad(false)
        }.launchIn(viewModelScope)
    }

    private fun getNotificationsFirstLoad(refreshing: Boolean) {
        notificationService.getNotifications().onEach { result ->
            notificationsState = when (result) {
                is Resource.Success -> {
                    val endReached = (result.data.data.size ?: 0) == 0
                    if (isVisiting) {
                        onNotificationsLoaded(result.data.data)
                    }
                    NotificationsState(notifications = result.data.data, endReached = endReached, nextId = result.data.next)
                }

                is Resource.Error -> {
                    NotificationsState(error = result.message)
                }

                is Resource.Loading -> {
                    notificationsState.copy(isLoading = true, isRefreshing = refreshing)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun onNotificationsVisited() {
        isVisiting = true
        val activeAccountId = authService.getCurrentSession()?.accountId
        platform.clearDeliveredNotifications(activeAccountId)
        badgeState.clear()
        markNotificationsAsRead(notificationsState.notifications)
        if (badgeState.count.value > 0 && !notificationsState.isLoading) {
            getNotificationsFirstLoad(false)
        }
    }

    fun onNotificationsLeft() {
        isVisiting = false
    }

    fun onNotificationsLoaded(notifications: List<Notification>) {
        val activeAccountId = authService.getCurrentSession()?.accountId
        platform.clearDeliveredNotifications(activeAccountId)
        markNotificationsAsRead(notifications)
    }

    private fun markNotificationsAsRead(notifications: List<Notification>) {
        val newest = notifications.firstOrNull() ?: return

        notificationService.markNotifications(newest.id)
            .onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        badgeState.clear()
                    }
                    is Resource.Error -> {}
                    is Resource.Loading -> {
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun getNotificationsPaginated() {
        if (notificationsState.notifications.isNotEmpty() && !notificationsState.isLoading && !notificationsState.endReached && notificationsState.nextId != null) {
            notificationService.getNotifications(notificationsState.nextId).onEach { result ->
                notificationsState = when (result) {
                    is Resource.Success -> {
                        val endReached = result.data.data.isEmpty() || result.data.next == null
                        NotificationsState(
                            notifications = notificationsState.notifications + (result.data.data),
                            endReached = endReached,
                            nextId = result.data.next
                        )
                    }

                    is Resource.Error -> {
                        NotificationsState(error = result.message)
                    }

                    is Resource.Loading -> {
                        notificationsState.copy(isLoading = true, isRefreshing = false)

                    }
                }
            }.launchIn(viewModelScope)
        }

    }

    fun removeNotification(notification: Notification) {
        notificationsState = notificationsState.copy(
            notifications = notificationsState.notifications.filter { it.id != notification.id }
        )
    }

    fun changeFilter(selectedFilter: NotificationsFilterEnum) {
        filter = selectedFilter
    }

    fun refresh() {
        getNotificationsFirstLoad(true)
    }

    fun pinWidget() {
        platform.pinWidget()
    }
}