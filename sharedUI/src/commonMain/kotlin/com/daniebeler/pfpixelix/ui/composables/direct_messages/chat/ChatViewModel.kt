package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.service.file.FileService
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.InstanceService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.platform.Platform
import com.daniebeler.pfpixelix.domain.service.suggestions.HashtagMentionsSuggestionsManager
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.ui.composables.post.LikedByState
import com.daniebeler.pfpixelix.ui.events.PushNotificationIntentHandler
import com.daniebeler.pfpixelix.utils.toKmpUri
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.media_type_not_supported_server

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class ChatViewModel(
    private val directMessagesService: DirectMessagesService,
    private val authService: AuthService,
    private val platform: Platform,
    private val fileService: FileService,
    instanceService: InstanceService,
    val hashtagMentionsSuggestionsManager: HashtagMentionsSuggestionsManager,
    pushNotificationIntentHandler: PushNotificationIntentHandler,
    session: Session
) : ViewModel() {

    val capabilities = session.capabilities

    val currentAccountId: String
        get() = authService.getCurrentSession()?.accountId.orEmpty()

    var chatState by mutableStateOf(ChatState())
    val newMessage = TextFieldState()

    /** The last text set by the app instead of the user, for which no suggestions are shown. */
    private var programmaticText: TextFieldValue? = null
    var newMessageState by mutableStateOf(NewMessageState())
    var selectedImage by mutableStateOf<PlatformFile?>(null)
        private set

    /** Why an image could not be attached. Separate from [newMessageState], which may be sending. */
    var attachmentError by mutableStateOf("")

    /** The media types the server accepts, or null if they could not be loaded. */
    private val supportedMimeTypes = viewModelScope.async {
        val instance = instanceService.getInstance().last()
        (instance as? Resource.Success)?.data?.configuration?.mediaAttachmentConfig?.supportedMimeTypes
    }

    /** Who liked the message whose likes sheet is open, or null while the sheet is closed. */
    var likedByState by mutableStateOf<LikedByState?>(null)
        private set
    private var likedByJob: Job? = null
    private val pendingLikes = mutableSetOf<String>()

    val canSendMessage: Boolean
        get() = chatState.conversationId != null && newMessage.text.length <= 500 &&
                (newMessage.text.isNotBlank() || selectedImage != null)

    init {
        pushNotificationIntentHandler.pushRefreshSignals.onEach {
            val resolvedConversationId = chatState.conversationId
            if (resolvedConversationId != null) {
                getChatMessages(resolvedConversationId, refreshing = false)
            }
        }.launchIn(viewModelScope)

        snapshotFlow { newMessage.toTextFieldValue() }.onEach { value ->
            if (value != programmaticText) {
                programmaticText = null
                hashtagMentionsSuggestionsManager.changeText(value, viewModelScope)
            }
        }.launchIn(viewModelScope)
    }

    fun selectSuggestion(suggestion: String) {
        setNewMessage(
            hashtagMentionsSuggestionsManager.selectSuggestion(suggestion, newMessage.toTextFieldValue())
        )
    }

    private fun setNewMessage(value: TextFieldValue) {
        programmaticText = value
        newMessage.edit {
            replace(0, length, value.text)
            selection = value.selection
        }
    }

    private fun TextFieldState.toTextFieldValue() = TextFieldValue(text.toString(), selection)

    /** Attaches the [image], and takes it back if it turns out that the server doesn't accept it. */
    fun selectImage(image: PlatformFile) {
        val previousImage = selectedImage
        selectedImage = image
        viewModelScope.launch {
            val mimeType = fileService.getMimeType(image)
            if (isUnsupportedMediaType(mimeType, supportedMimeTypes.await()) && selectedImage === image) {
                selectedImage = previousImage
                attachmentError = getString(
                    Res.string.media_type_not_supported_server,
                    mimeType.substringAfter('/').uppercase()
                )
            }
        }
    }

    fun removeSelectedImage() {
        selectedImage = null
    }

    fun initializeChat(conversationId: String?, accountId: String?) {
        val resolvedConversationId = chatState.conversationId ?: conversationId
        if (resolvedConversationId != null) {
            chatState = chatState.copy(conversationId = resolvedConversationId)
            getConversation(resolvedConversationId)
            getChatMessages(resolvedConversationId)
            markAsRead(resolvedConversationId)
        } else if (accountId != null) {
            startConversation(accountId)
        } else {
            chatState = chatState.copy(error = "Missing conversation or account ID")
        }
    }

    fun refresh(conversationId: String?, accountId: String?) {
        val resolvedConversationId = chatState.conversationId ?: conversationId
        if (resolvedConversationId != null) {
            getChatMessages(resolvedConversationId, refreshing = true)
        } else {
            initializeChat(conversationId = null, accountId = accountId)
        }
    }

    private fun startConversation(accountId: String) {
        directMessagesService.startConversation(listOf(accountId)).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    chatState = chatState.copy(
                        isLoading = true,
                        error = ""
                    )
                }

                is Resource.Success -> {
                    val conversation = result.data
                    applyConversation(conversation)
                    getChatMessages(conversation.id)
                    markAsRead(conversation.id)
                }

                is Resource.Error -> {
                    chatState = chatState.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.message
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun markAsRead(conversationId: String, messageId: String? = null) {
        directMessagesService.markConversationAsRead(conversationId, messageId).onEach { _ ->
        }.launchIn(viewModelScope)
    }

    fun getConversation(conversationId: String) {
        directMessagesService.getConversation(conversationId).onEach { result ->
            if (result is Resource.Success) {
                applyConversation(result.data)
            }
        }.launchIn(viewModelScope)
    }

    private fun applyConversation(conversation: Conversation) {
        val otherAccount = conversation.accounts.firstOrNull { it.id != currentAccountId }
            ?: conversation.accounts.firstOrNull()
        val currentChat = chatState.chat
        val name = otherAccount?.displayname?.takeIf { it.isNotBlank() }
            ?: otherAccount?.username
            ?: otherAccount?.acct
            ?: ""
        val avatar = otherAccount?.avatar.orEmpty()
        val username = otherAccount?.acct?.ifEmpty { otherAccount.username } ?: otherAccount?.username.orEmpty()
        val url = otherAccount?.url.orEmpty()

        val updatedChat = currentChat?.copy(
            id = conversation.id,
            name = name.ifEmpty { currentChat.name },
            username = username.ifEmpty { currentChat.username },
            avatar = avatar.ifEmpty { currentChat.avatar },
            url = url.ifEmpty { currentChat.url },
            muted = conversation.isMuted,
            accounts = if (conversation.accounts.isNotEmpty()) conversation.accounts else currentChat.accounts
        ) ?: Chat(
            avatar = avatar,
            id = conversation.id,
            isLocal = true,
            messages = emptyList(),
            muted = conversation.isMuted,
            name = name,
            timeAgo = "",
            url = url,
            username = username,
            accounts = conversation.accounts
        )
        chatState = chatState.copy(
            conversationId = conversation.id,
            chat = updatedChat,
            participantAccountId = otherAccount?.id,
            isHidden = conversation.isHidden,
            isMuted = conversation.isMuted
        )
    }

    fun getChatMessages(conversationId: String, refreshing: Boolean = false) {
        directMessagesService.getChatMessages(conversationId, page = 1).onEach { result ->
            chatState = when (result) {
                is Resource.Success -> {
                    val currentChat = chatState.chat
                    val chat = if (currentChat != null) {
                        currentChat.copy(
                            messages = result.data.messages,
                            name = currentChat.name.ifEmpty { result.data.name },
                            username = currentChat.username.ifEmpty { result.data.username },
                            avatar = currentChat.avatar.ifEmpty { result.data.avatar },
                            url = currentChat.url.ifEmpty { result.data.url },
                            hasMore = result.data.hasMore,
                            accounts = if (result.data.accounts.isNotEmpty()) result.data.accounts else currentChat.accounts
                        )
                    } else {
                        result.data
                    }
                    chatState.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadedMessages = true,
                        conversationId = conversationId,
                        chat = chat,
                        participantAccountId = chatState.participantAccountId ?: result.data.participantId,
                        page = 1,
                        endReached = !result.data.hasMore,
                        error = ""
                    )
                }

                is Resource.Error -> {
                    chatState.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadedMessages = true,
                        error = result.message
                    )
                }

                is Resource.Loading -> {
                    chatState.copy(
                        isLoading = true,
                        isRefreshing = refreshing,
                        error = ""
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getChatMessagesPaginated() {
        val conversationId = chatState.conversationId ?: return
        val currentChat = chatState.chat ?: return
        if (chatState.isLoading || chatState.isLoadingMore || chatState.endReached || currentChat.messages.isEmpty()) return

        val nextPage = chatState.page + 1
        directMessagesService.getChatMessages(
            conversationId = conversationId,
            maxId = currentChat.messages.last().id,
            page = nextPage
        )
            .onEach { result ->
                chatState = when (result) {
                    is Resource.Success -> {
                        val existingMessageIds = currentChat.messages.map { it.id }.toSet()
                        val newMessages = result.data.messages.filter { it.id !in existingMessageIds }
                        val endReached = !result.data.hasMore || newMessages.isEmpty()
                        val messages = currentChat.messages + newMessages
                        chatState.copy(
                            isLoadingMore = false,
                            chat = currentChat.copy(messages = messages, hasMore = result.data.hasMore),
                            page = nextPage,
                            endReached = endReached,
                            error = ""
                        )
                    }

                    is Resource.Error -> {
                        chatState.copy(
                            isLoadingMore = false,
                            error = result.message
                        )
                    }

                    is Resource.Loading -> {
                        chatState.copy(
                            isLoadingMore = true
                        )
                    }
                }
            }.launchIn(viewModelScope)
    }

    fun sendMessage() {
        val conversationId = chatState.conversationId ?: return
        if (!canSendMessage || newMessageState.isLoading) return
        val text = newMessage.toTextFieldValue()
        val image = selectedImage
        newMessage.clearText()
        selectedImage = null
        newMessageState = NewMessageState(isLoading = true)

        viewModelScope.launch {
            val mediaIds = image?.let {
                when (val upload = directMessagesService.uploadImage(it.toKmpUri()).last()) {
                    is Resource.Success -> listOf(upload.data.id)
                    else -> {
                        onSendFailed(upload.message.orEmpty(), text, image)
                        return@launch
                    }
                }
            }
            val message = NewMessage(
                conversationId = conversationId,
                message = text.text.takeIf { it.isNotBlank() },
                type = "text",
                mediaIds = mediaIds
            )
            when (val result = directMessagesService.sendMessage(message).last()) {
                is Resource.Success -> onMessageSent(conversationId, result.data)
                else -> onSendFailed(result.message.orEmpty(), text, image)
            }
        }
    }

    private fun onMessageSent(conversationId: String, message: Message) {
        val messages = listOf(message) + chatState.chat?.messages.orEmpty()
        val chat = chatState.chat?.copy(messages = messages) ?: Chat(
            avatar = "",
            id = conversationId,
            isLocal = true,
            messages = messages,
            muted = false,
            name = "",
            timeAgo = "",
            url = "",
            username = ""
        )
        chatState = chatState.copy(chat = chat)
        newMessageState = NewMessageState(message = message)
    }

    /** Puts the unsent message back into the input, unless a new one was started meanwhile. */
    private fun onSendFailed(error: String, text: TextFieldValue, image: PlatformFile?) {
        if (newMessage.text.isEmpty()) setNewMessage(text)
        if (selectedImage == null) selectedImage = image
        newMessageState = NewMessageState(error = error.ifBlank { "Unknown Error" })
    }

    fun deleteMessage(messageId: String) {
        val conversationId = chatState.conversationId ?: return
        directMessagesService.deleteMessage(conversationId, messageId).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    if (result.data) {
                        val currentChat = chatState.chat ?: return@onEach
                        val messages = currentChat.messages.filter { it.id != messageId }
                        chatState = chatState.copy(chat = currentChat.copy(messages = messages))
                    }
                }

                is Resource.Error -> {
                    Logger.e(result.message)
                }

                is Resource.Loading -> {
                    Logger.v("is loading")
                }
            }
        }.launchIn(viewModelScope)
    }

    fun openUrl(url: String) {
        platform.openUrl(url)
    }

    fun toggleLike(message: Message, onError: (String) -> Unit) {
        val conversationId = chatState.conversationId ?: return
        if (!pendingLikes.add(message.id)) return
        val liked = !message.liked
        val accountId = currentAccountId

        updateMessage(message.id) {
            it.copy(
                liked = liked,
                likesCount = (it.likesCount + if (liked) 1 else -1).coerceAtLeast(0),
                likedByIds = if (liked) it.likedByIds + accountId else it.likedByIds - accountId
            )
        }
        viewModelScope.launch {
            val result = directMessagesService.setMessageLiked(conversationId, message.id, liked).last()
            if (result is Resource.Error) {
                updateMessage(message.id) {
                    it.copy(
                        liked = message.liked,
                        likesCount = message.likesCount,
                        likedByIds = message.likedByIds
                    )
                }
                onError(result.message)
            }
            pendingLikes.remove(message.id)
        }
    }

    private fun updateMessage(messageId: String, update: (Message) -> Message) {
        val chat = chatState.chat ?: return
        chatState = chatState.copy(
            chat = chat.copy(messages = chat.messages.map { if (it.id == messageId) update(it) else it })
        )
    }

    fun showLikedBy(message: Message) {
        likedByJob?.cancel()
        likedByState = LikedByState(isLoading = true)
        likedByJob = directMessagesService.getLikedBy(message).onEach { result ->
            likedByState = when (result) {
                is Resource.Success -> LikedByState(likedBy = result.data)
                is Resource.Error -> LikedByState(error = result.message)
                is Resource.Loading -> LikedByState(isLoading = true)
            }
        }.launchIn(viewModelScope)
    }

    fun hideLikedBy() {
        likedByJob?.cancel()
        likedByState = null
    }

    fun hideConversation(onSuccess: (() -> Unit)? = null) {
        val conversationId = chatState.conversationId ?: return
        directMessagesService.hideConversation(conversationId).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    chatState = chatState.copy(isHidingOrUnhiding = true)
                }
                is Resource.Success -> {
                    chatState = chatState.copy(isHidingOrUnhiding = false, isHidden = true)
                    onSuccess?.invoke()
                }
                is Resource.Error -> {
                    chatState = chatState.copy(isHidingOrUnhiding = false, error = result.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun unhideConversation(onSuccess: (() -> Unit)? = null) {
        val conversationId = chatState.conversationId ?: return
        directMessagesService.unhideConversation(conversationId).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    chatState = chatState.copy(isHidingOrUnhiding = true)
                }
                is Resource.Success -> {
                    chatState = chatState.copy(isHidingOrUnhiding = false, isHidden = false)
                    onSuccess?.invoke()
                }
                is Resource.Error -> {
                    chatState = chatState.copy(isHidingOrUnhiding = false, error = result.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun muteConversation(onSuccess: (() -> Unit)? = null) {
        val conversationId = chatState.conversationId ?: return
        directMessagesService.muteConversation(conversationId).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    chatState = chatState.copy(isMutingOrUnmuting = true)
                }
                is Resource.Success -> {
                    val updatedChat = chatState.chat?.copy(muted = true)
                    chatState = chatState.copy(isMutingOrUnmuting = false, isMuted = true, chat = updatedChat)
                    onSuccess?.invoke()
                }
                is Resource.Error -> {
                    chatState = chatState.copy(isMutingOrUnmuting = false, error = result.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun unmuteConversation(onSuccess: (() -> Unit)? = null) {
        val conversationId = chatState.conversationId ?: return
        directMessagesService.unmuteConversation(conversationId).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    chatState = chatState.copy(isMutingOrUnmuting = true)
                }
                is Resource.Success -> {
                    val updatedChat = chatState.chat?.copy(muted = false)
                    chatState = chatState.copy(isMutingOrUnmuting = false, isMuted = false, chat = updatedChat)
                    onSuccess?.invoke()
                }
                is Resource.Error -> {
                    chatState = chatState.copy(isMutingOrUnmuting = false, error = result.message)
                }
            }
        }.launchIn(viewModelScope)
    }
}
