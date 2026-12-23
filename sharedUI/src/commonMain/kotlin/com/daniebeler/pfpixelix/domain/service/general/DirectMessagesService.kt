package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.MediaAttachment
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedDirectMessagesService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.vernissage.VernissageDirectMessagesService
import com.daniebeler.pfpixelix.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class ConversationFilter(val apiValue: String) {
    PRIMARY("primary"),
    REQUESTS("requests"),
    HIDDEN("hidden")
}

interface DirectMessagesService {
    fun getConversations(
        page: Int = 1,
        size: Int = 20,
        filter: ConversationFilter = ConversationFilter.PRIMARY
    ): Flow<Resource<PagePaginatedResponse<Conversation>>>

    fun getConversation(conversationId: String): Flow<Resource<Conversation>>

    fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>>

    fun getUnreadCount(): Flow<Resource<Int>>

    fun getChatMessages(conversationId: String, maxId: String? = null, page: Int = 1): Flow<Resource<Chat>>

    /** Uploads an image, whose id can then be sent in [NewMessage.mediaIds]. */
    fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>>

    fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>>

    fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean): Flow<Resource<Unit>>

    fun getLikedBy(message: Message): Flow<Resource<List<Account>>>

    fun deleteMessage(conversationId: String, messageId: String): Flow<Resource<Boolean>>

    fun markConversationAsRead(conversationId: String, messageId: String? = null): Flow<Resource<Unit>>

    fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>>

    fun hideConversation(conversationId: String): Flow<Resource<Unit>>

    fun unhideConversation(conversationId: String): Flow<Resource<Unit>>

    fun muteConversation(conversationId: String): Flow<Resource<Unit>>

    fun unmuteConversation(conversationId: String): Flow<Resource<Unit>>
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
        size: Int,
        filter: ConversationFilter
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = current.getConversations(page, size, filter)

    override fun getConversation(conversationId: String): Flow<Resource<Conversation>> = current.getConversation(conversationId)

    override fun startConversation(recipientIds: List<String>): Flow<Resource<Conversation>> =
        current.startConversation(recipientIds)

    override fun getUnreadCount(): Flow<Resource<Int>> = current.getUnreadCount()

    override fun getChatMessages(
        conversationId: String,
        maxId: String?,
        page: Int
    ): Flow<Resource<Chat>> = current.getChatMessages(conversationId, maxId, page)

    override fun uploadImage(uri: KmpUri): Flow<Resource<MediaAttachment>> = current.uploadImage(uri)

    override fun sendMessage(newMessage: NewMessage): Flow<Resource<Message>> = flow {
        var success = false
        current.sendMessage(newMessage).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markAccepted(newMessage.conversationId)
        }
    }

    override fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean): Flow<Resource<Unit>> =
        current.setMessageLiked(conversationId, messageId, liked)

    override fun getLikedBy(message: Message): Flow<Resource<List<Account>>> = current.getLikedBy(message)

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

    override fun acceptConversationRequest(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.acceptConversationRequest(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markAccepted(conversationId)
        }
    }

    override fun hideConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.hideConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markHidden(conversationId)
        }
    }

    override fun unhideConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.unhideConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markUnhidden(conversationId)
        }
    }

    override fun muteConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.muteConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markMuted(conversationId, isMuted = true)
        }
    }

    override fun unmuteConversation(conversationId: String): Flow<Resource<Unit>> = flow {
        var success = false
        current.unmuteConversation(conversationId).collect { res ->
            if (res is Resource.Success) {
                success = true
            }
            emit(res)
        }
        if (success) {
            readTracker.markMuted(conversationId, isMuted = false)
        }
    }
}
