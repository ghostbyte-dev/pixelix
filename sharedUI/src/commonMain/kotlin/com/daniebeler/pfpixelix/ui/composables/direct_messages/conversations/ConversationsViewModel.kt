package com.daniebeler.pfpixelix.ui.composables.direct_messages.conversations

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesReadTracker
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.ExploreService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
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
class ConversationsViewModel(
    private val dmService: DirectMessagesService,
    private val exploreService: ExploreService,
    private val authService: AuthService,
    private val readTracker: DirectMessagesReadTracker,
    private val pushNotificationIntentHandler: PushNotificationIntentHandler
) : ViewModel() {

    val currentAccountId: String
        get() = authService.getCurrentSession()?.accountId.orEmpty()

    var conversationsState by mutableStateOf(ConversationsState())
    var newConversationUsername by mutableStateOf(TextFieldValue())
    var newConversationState by mutableStateOf(NewConversationState())
    var newConversationSelectedAccount by mutableStateOf<Account?>(null)

    init {
        getConversations(refreshing = false)
        observeReadConversations()
        observePushRefreshSignals()
    }

    private fun observePushRefreshSignals() {
        pushNotificationIntentHandler.pushRefreshSignals.onEach {
            getConversations(refreshing = false)
        }.launchIn(viewModelScope)
    }

    private fun observeReadConversations() {
        readTracker.readConversations.onEach { conversationId ->
            val updated = conversationsState.conversations.map {
                if (it.id == conversationId) {
                    it.copy(unread = false, unreadCount = 0)
                } else {
                    it
                }
            }
            conversationsState = conversationsState.copy(conversations = updated)
        }.launchIn(viewModelScope)
    }

    fun getConversations(refreshing: Boolean = false) {
        val page = 1
        dmService.getConversations(page = page).onEach { result ->
            conversationsState = when (result) {
                is Resource.Success -> {
                    val newConversations = result.data.data
                    val endReached = result.data.isEndReached
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        page = page,
                        conversations = newConversations,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.message,
                        conversations = conversationsState.conversations
                    )
                }

                is Resource.Loading -> {
                    conversationsState.copy(
                        isLoading = true,
                        isRefreshing = refreshing
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getConversationsPaginated() {
        if (conversationsState.isLoading || conversationsState.endReached || conversationsState.conversations.isEmpty()) return
        val nextPage = conversationsState.page + 1
        dmService.getConversations(page = nextPage).onEach { result ->
            conversationsState = when (result) {
                is Resource.Success -> {
                    val newConversations = result.data.data
                    val updatedConversations = conversationsState.conversations + newConversations
                    val endReached = result.data.isEndReached
                    conversationsState.copy(
                        isLoading = false,
                        page = nextPage,
                        conversations = updatedConversations,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    conversationsState.copy(
                        isLoading = false,
                        error = result.message
                    )
                }

                is Resource.Loading -> {
                    conversationsState.copy(
                        isLoading = true
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun changeNewConversationUsername(newUsername: TextFieldValue) {
        newConversationSelectedAccount = null
        newConversationUsername = newUsername
        exploreService.search(newUsername.text, "accounts", includePosts = false).onEach { result ->
            newConversationState = when (result) {
                is Resource.Success -> {
                    NewConversationState(suggestions = result.data.accounts)
                }

                is Resource.Error -> {
                    NewConversationState(error = result.message)
                }

                is Resource.Loading -> {
                    NewConversationState(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun refresh() {
        getConversations(refreshing = true)
    }
}
