package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedDirectMessagesService
import com.daniebeler.pfpixelix.domain.service.vernissage.VernissageDirectMessagesService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface DirectMessagesService {
    fun getConversations(page: Int = 1, size: Int = 20): Flow<Resource<PagePaginatedResponse<Conversation>>>

    fun getConversation(conversationId: String): Flow<Resource<Conversation>>

    fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>>

    fun getUnreadCount(): Flow<Resource<Int>>

    fun getChatMessages(conversationId: String, maxId: String? = null, page: Int = 1): Flow<Resource<Chat>>

    fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>>

    fun deleteMessage(conversationId: String, messageId: String): Flow<Resource<Boolean>>

    fun markConversationAsRead(conversationId: String, messageId: String? = null): Flow<Resource<Unit>>
}

@Inject
@SingleIn(AppScope::class)
class DirectMessagesServiceDelegate(
    private val session: Session,
    private val pixelfed: PixelfedDirectMessagesService,
    private val vernissage: VernissageDirectMessagesService,
    private val readTracker: DirectMessagesReadTracker
) : DirectMessagesService {

    private val current: DirectMessagesService
        get() = when (session.backendType.value) {
            BackendType.VERNISSAGE -> vernissage
            else -> pixelfed
        }

    override fun getConversations(
        page: Int,
        size: Int
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = current.getConversations(page, size)

    override fun getConversation(conversationId: String): Flow<Resource<Conversation>> = current.getConversation(conversationId)

    override fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>> =
        current.startConversation(recipientIds)

    override fun getUnreadCount(): Flow<Resource<Int>> = current.getUnreadCount()

    override fun getChatMessages(
        conversationId: String,
        maxId: String?,
        page: Int
    ): Flow<Resource<Chat>> = current.getChatMessages(conversationId, maxId, page)

    override fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>> = current.sendMessage(newMessage)

    override fun deleteMessage(conversationId: String, messageId: String): Flow<Resource<Boolean>> =
        current.deleteMessage(conversationId, messageId)

    override fun markConversationAsRead(
        conversationId: String,
        messageId: String?
    ): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        var success = false
        current.markConversationAsRead(conversationId, messageId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markRead(conversationId)
        }
    }
}
