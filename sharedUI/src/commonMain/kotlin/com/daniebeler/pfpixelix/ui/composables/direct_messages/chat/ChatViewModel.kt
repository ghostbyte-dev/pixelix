package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class ChatViewModel(
    private val directMessagesService: DirectMessagesService
) : ViewModel() {

    var chatState by mutableStateOf(ChatState())
    var newMessage by mutableStateOf("")
    var newMessageState by mutableStateOf(NewMessageState())

    fun markAsRead(conversationId: String, messageId: String? = null) {
        directMessagesService.markConversationAsRead(conversationId, messageId).onEach { _ ->
        }.launchIn(viewModelScope)
    }

    fun getConversation(conversationId: String) {
        directMessagesService.getConversation(conversationId).onEach { result ->
            if (result is Resource.Success) {
                val conversation = result.data
                val otherAccount = conversation.accounts.firstOrNull()
                val currentChat = chatState.chat
                val name = otherAccount?.displayname?.takeIf { it.isNotBlank() }
                    ?: otherAccount?.username
                    ?: otherAccount?.acct
                    ?: ""
                val avatar = otherAccount?.avatar.orEmpty()
                val username = otherAccount?.username.orEmpty()
                val url = otherAccount?.url.orEmpty()

                val updatedChat = currentChat?.copy(
                    name = name.ifEmpty { currentChat.name },
                    username = username.ifEmpty { currentChat.username },
                    avatar = avatar.ifEmpty { currentChat.avatar },
                    url = url.ifEmpty { currentChat.url },
                    muted = conversation.isMuted
                ) ?: Chat(
                    avatar = avatar,
                    id = conversation.id,
                    isLocal = true,
                    messages = emptyList(),
                    muted = conversation.isMuted,
                    name = name,
                    timeAgo = "",
                    url = url,
                    username = username
                )
                chatState = chatState.copy(
                    chat = updatedChat,
                    participantAccountId = otherAccount?.id
                )
            }
        }.launchIn(viewModelScope)
    }

    fun getChatMessages(accountId: String, refreshing: Boolean = false) {
        directMessagesService.getChatMessages(accountId).onEach { result ->
            chatState = when (result) {
                is Resource.Success -> {
                    val currentChat = chatState.chat
                    val chat = if (currentChat != null) {
                        currentChat.copy(
                            messages = result.data.messages,
                            name = currentChat.name.ifEmpty { result.data.name },
                            username = currentChat.username.ifEmpty { result.data.username },
                            avatar = currentChat.avatar.ifEmpty { result.data.avatar },
                            url = currentChat.url.ifEmpty { result.data.url }
                        )
                    } else {
                        result.data
                    }
                    ChatState(
                        chat = chat,
                    )
                }

                is Resource.Error -> {
                    ChatState(error = result.message ?: "An unexpected error occurred", chat = chatState.chat)
                }

                is Resource.Loading -> {
                    ChatState(
                        isLoading = true, chat = chatState.chat, isRefreshing = refreshing
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getChatMessagesPaginated(accountId: String) {
        if (chatState.chat != null && !chatState.isLoading && !chatState.endReached) {
            if (chatState.chat!!.messages.isNotEmpty()) {
                directMessagesService.getChatMessages(accountId, chatState.chat!!.messages.last().id)
                    .onEach { result ->
                        chatState = when (result) {
                            is Resource.Success -> {

                                val existingMessageIds =
                                    chatState.chat?.messages?.map { it.id }?.toSet() ?: emptySet()
                                val newMessages =
                                    result.data.messages.filter { it.id !in existingMessageIds }
                                val endReached = newMessages.isEmpty()

                                val messages =
                                    (chatState.chat?.messages ?: emptyList()) + newMessages

                                val chat = chatState.chat?.copy()
                                if (chat != null) {
                                    chat.messages = messages
                                    ChatState(
                                        chat = chat,
                                        endReached = endReached
                                    )
                                } else {
                                    ChatState(
                                        chat = result.data
                                    )
                                }
                            }

                            is Resource.Error -> {
                                ChatState(error = result.message ?: "An unexpected error occurred")
                            }

                            is Resource.Loading -> {
                                ChatState(
                                    isLoading = true, chat = chatState.chat
                                )
                            }
                        }
                    }.launchIn(viewModelScope)
            }
        }
    }

    fun sendMessage(accountId: String) {
        if (newMessage.length > 500) return
        val newMsg = NewMessage(
            toId = accountId, message = newMessage, type = "text"
        )
        newMessage = ""
        directMessagesService.sendMessage(newMsg).onEach { result ->
            newMessageState = when (result) {
                is Resource.Success -> {
                    val currentMessages = chatState.chat?.messages ?: emptyList()
                    val messages = listOf(result.data) + currentMessages
                    val chat = chatState.chat?.copy(messages = messages) ?: Chat(
                        avatar = "",
                        id = accountId,
                        isLocal = true,
                        messages = messages,
                        muted = false,
                        name = "",
                        timeAgo = "",
                        url = "",
                        username = ""
                    )
                    chatState = chatState.copy(chat = chat)
                    NewMessageState(message = result.data)
                }

                is Resource.Error -> {
                    NewMessageState(error = result.message ?: "An unexpected error occurred")
                }

                is Resource.Loading -> {
                    NewMessageState(
                        isLoading = true
                    )
                }
            }
        }.launchIn(viewModelScope)

    }

    fun deleteMessage(id: String) {
        directMessagesService.deleteMessage(id).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    val messages = chatState.chat!!.messages.filter { it.reportId != id }
                    val chat = chatState.chat?.copy()
                    if (chat != null) {
                        chat.messages = messages
                        chatState = ChatState(chat = chat)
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
}