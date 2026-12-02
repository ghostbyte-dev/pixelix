package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Message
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

    fun getChatMessages(accountId: String, refreshing: Boolean = false) {
        directMessagesService.getChatMessages(accountId).onEach { result ->
            chatState = when (result) {
                is Resource.Success -> {
                    ChatState(
                        chat = result.data,
                    )
                }

                is Resource.Error -> {
                    ChatState(error = result.message ?: "An unexpected error occurred")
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
                    val messages = emptyList<Message>() + result.data + chatState.chat!!.messages
                    val chat = chatState.chat?.copy()
                    if (chat != null) {
                        chat.messages = messages
                        chatState = ChatState(chat = chat)
                    }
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