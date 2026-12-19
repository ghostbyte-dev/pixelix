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
import com.daniebeler.pfpixelix.domain.service.general.ConversationFilter
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesReadTracker
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.ExploreService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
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
    private val pushNotificationIntentHandler: PushNotificationIntentHandler,
    private val prefs: UserPreferences,
    session: Session
) : ViewModel() {

    val capabilities = session.capabilities

    val currentAccountId: String
        get() = authService.getCurrentSession()?.accountId.orEmpty()

    var conversationsState by mutableStateOf(ConversationsState())
    var requestsState by mutableStateOf(ConversationsState())
    var hiddenState by mutableStateOf(ConversationsState())
    var acceptingRequestIds by mutableStateOf<Set<String>>(emptySet())
    var acceptRequestError by mutableStateOf("")
    var newConversationUsername by mutableStateOf(TextFieldValue())
    var newConversationState by mutableStateOf(NewConversationState())
    var newConversationSelectedAccount by mutableStateOf<Account?>(null)

    var showEncryptionWarning by mutableStateOf(prefs.showDirectMessagesWarning)
        private set

    init {
        prefs.showDirectMessagesWarningFlow.onEach { showEncryptionWarning = it }
            .launchIn(viewModelScope)
        getConversations(refreshing = false)
        if (capabilities.value.general.supportsDMRequests) {
            getRequests(refreshing = false)
            getHidden(refreshing = false)
        }
        observeReadConversations()
        observeAcceptedConversations()
        observeHiddenConversations()
        observeMutedConversations()
        observePushRefreshSignals()
    }

    fun discardEncryptionWarning() {
        showEncryptionWarning = false
        prefs.showDirectMessagesWarning = false
    }

    private fun observePushRefreshSignals() {
        pushNotificationIntentHandler.pushRefreshSignals.onEach {
            getConversations(refreshing = false)
            if (capabilities.value.general.supportsDMRequests) {
                getRequests(refreshing = false)
                getHidden(refreshing = false)
            }
        }.launchIn(viewModelScope)
    }

    private fun observeReadConversations() {
        readTracker.readConversations.onEach { conversationId ->
            conversationsState = conversationsState.copy(
                conversations = conversationsState.conversations.map {
                    if (it.id == conversationId) it.copy(unread = false, unreadCount = 0) else it
                }
            )
            requestsState = requestsState.copy(
                conversations = requestsState.conversations.map {
                    if (it.id == conversationId) it.copy(unread = false, unreadCount = 0) else it
                }
            )
            hiddenState = hiddenState.copy(
                conversations = hiddenState.conversations.map {
                    if (it.id == conversationId) it.copy(unread = false, unreadCount = 0) else it
                }
            )
        }.launchIn(viewModelScope)
    }

    private fun observeAcceptedConversations() {
        readTracker.acceptedConversations.onEach { conversationId ->
            moveRequestToPrimary(conversationId)
        }.launchIn(viewModelScope)
    }

    private fun observeHiddenConversations() {
        readTracker.hiddenConversations.onEach { conversationId ->
            val conversationToHide = conversationsState.conversations.firstOrNull { it.id == conversationId }
                ?: requestsState.conversations.firstOrNull { it.id == conversationId }

            conversationsState = conversationsState.copy(
                conversations = conversationsState.conversations.filterNot { it.id == conversationId }
            )
            requestsState = requestsState.copy(
                conversations = requestsState.conversations.filterNot { it.id == conversationId }
            )

            val hiddenConversation = conversationToHide?.copy(isHidden = true)
                ?: hiddenState.conversations.firstOrNull { it.id == conversationId }?.copy(isHidden = true)

            if (hiddenConversation != null) {
                val updatedHidden = (listOf(hiddenConversation) + hiddenState.conversations.filterNot { it.id == conversationId })
                    .sortedByDescending { it.lastActivityAt.orEmpty() }
                hiddenState = hiddenState.copy(conversations = updatedHidden)
            }
        }.launchIn(viewModelScope)

        readTracker.unhiddenConversations.onEach { conversationId ->
            val unhiddenConversation = hiddenState.conversations.firstOrNull { it.id == conversationId }

            hiddenState = hiddenState.copy(
                conversations = hiddenState.conversations.filterNot { it.id == conversationId }
            )

            val restoredConversation = unhiddenConversation?.copy(isHidden = false)
                ?: conversationsState.conversations.firstOrNull { it.id == conversationId }?.copy(isHidden = false)
                ?: requestsState.conversations.firstOrNull { it.id == conversationId }?.copy(isHidden = false)

            if (restoredConversation != null) {
                if (restoredConversation.isRequest) {
                    val updatedRequests = (listOf(restoredConversation) + requestsState.conversations.filterNot { it.id == conversationId })
                        .sortedByDescending { it.lastActivityAt.orEmpty() }
                    requestsState = requestsState.copy(conversations = updatedRequests)
                } else {
                    val updatedPrimary = (listOf(restoredConversation) + conversationsState.conversations.filterNot { it.id == conversationId })
                        .sortedByDescending { it.lastActivityAt.orEmpty() }
                    conversationsState = conversationsState.copy(conversations = updatedPrimary)
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun observeMutedConversations() {
        readTracker.mutedConversations.onEach { [conversationId, isMuted] ->
            conversationsState = conversationsState.copy(
                conversations = conversationsState.conversations.map {
                    if (it.id == conversationId) it.copy(isMuted = isMuted) else it
                }
            )
            requestsState = requestsState.copy(
                conversations = requestsState.conversations.map {
                    if (it.id == conversationId) it.copy(isMuted = isMuted) else it
                }
            )
            hiddenState = hiddenState.copy(
                conversations = hiddenState.conversations.map {
                    if (it.id == conversationId) it.copy(isMuted = isMuted) else it
                }
            )
        }.launchIn(viewModelScope)
    }

    private fun moveRequestToPrimary(conversationId: String) {
        val acceptedConversation = requestsState.conversations.firstOrNull { it.id == conversationId }
            ?: return
        requestsState = requestsState.copy(
            conversations = requestsState.conversations.filterNot { it.id == conversationId }
        )
        val movedConversation = acceptedConversation.copy(isRequest = false)
        val updatedPrimary = (listOf(movedConversation) + conversationsState.conversations.filterNot { it.id == conversationId })
            .sortedByDescending { it.lastActivityAt.orEmpty() }
        conversationsState = conversationsState.copy(conversations = updatedPrimary)
    }

    fun getConversations(refreshing: Boolean = false) {
        val page = 1
        dmService.getConversations(page = page, filter = ConversationFilter.PRIMARY).onEach { result ->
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
        dmService.getConversations(page = nextPage, filter = ConversationFilter.PRIMARY).onEach { result ->
            conversationsState = when (result) {
                is Resource.Success -> {
                    val newConversations = result.data.data
                    val updatedConversations = (conversationsState.conversations + newConversations)
                        .distinctBy { it.id }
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

    fun getRequests(refreshing: Boolean = false) {
        val page = 1
        dmService.getConversations(page = page, filter = ConversationFilter.REQUESTS).onEach { result ->
            requestsState = when (result) {
                is Resource.Success -> {
                    val newRequests = result.data.data
                    val endReached = result.data.isEndReached
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        page = page,
                        conversations = newRequests,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.message,
                        conversations = requestsState.conversations
                    )
                }

                is Resource.Loading -> {
                    requestsState.copy(
                        isLoading = true,
                        isRefreshing = refreshing
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getRequestsPaginated() {
        if (requestsState.isLoading || requestsState.endReached || requestsState.conversations.isEmpty()) return
        val nextPage = requestsState.page + 1
        dmService.getConversations(page = nextPage, filter = ConversationFilter.REQUESTS).onEach { result ->
            requestsState = when (result) {
                is Resource.Success -> {
                    val newRequests = result.data.data
                    val updatedRequests = (requestsState.conversations + newRequests)
                        .distinctBy { it.id }
                    val endReached = result.data.isEndReached
                    requestsState.copy(
                        isLoading = false,
                        page = nextPage,
                        conversations = updatedRequests,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    requestsState.copy(
                        isLoading = false,
                        error = result.message
                    )
                }

                is Resource.Loading -> {
                    requestsState.copy(
                        isLoading = true
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getHidden(refreshing: Boolean = false) {
        val page = 1
        dmService.getConversations(page = page, filter = ConversationFilter.HIDDEN).onEach { result ->
            hiddenState = when (result) {
                is Resource.Success -> {
                    val newHidden = result.data.data
                    val endReached = result.data.isEndReached
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        page = page,
                        conversations = newHidden,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    ConversationsState(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.message,
                        conversations = hiddenState.conversations
                    )
                }

                is Resource.Loading -> {
                    hiddenState.copy(
                        isLoading = true,
                        isRefreshing = refreshing
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getHiddenPaginated() {
        if (hiddenState.isLoading || hiddenState.endReached || hiddenState.conversations.isEmpty()) return
        val nextPage = hiddenState.page + 1
        dmService.getConversations(page = nextPage, filter = ConversationFilter.HIDDEN).onEach { result ->
            hiddenState = when (result) {
                is Resource.Success -> {
                    val newHidden = result.data.data
                    val updatedHidden = (hiddenState.conversations + newHidden)
                        .distinctBy { it.id }
                    val endReached = result.data.isEndReached
                    hiddenState.copy(
                        isLoading = false,
                        page = nextPage,
                        conversations = updatedHidden,
                        endReached = endReached
                    )
                }

                is Resource.Error -> {
                    hiddenState.copy(
                        isLoading = false,
                        error = result.message
                    )
                }

                is Resource.Loading -> {
                    hiddenState.copy(
                        isLoading = true
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun acceptRequest(conversationId: String) {
        if (conversationId in acceptingRequestIds) return
        dmService.acceptConversationRequest(conversationId).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    acceptingRequestIds += conversationId
                    acceptRequestError = ""
                }

                is Resource.Success -> {
                    acceptingRequestIds -= conversationId
                    moveRequestToPrimary(conversationId)
                }

                is Resource.Error -> {
                    acceptingRequestIds -= conversationId
                    acceptRequestError = result.message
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
        if (capabilities.value.general.supportsDMRequests) {
            getRequests(refreshing = false)
            getHidden(refreshing = false)
        }
    }

    fun refreshRequests() {
        getRequests(refreshing = true)
        getConversations(refreshing = false)
        if (capabilities.value.general.supportsDMRequests) {
            getHidden(refreshing = false)
        }
    }

    fun refreshHidden() {
        getHidden(refreshing = true)
        getConversations(refreshing = false)
        if (capabilities.value.general.supportsDMRequests) {
            getRequests(refreshing = false)
        }
    }
}
