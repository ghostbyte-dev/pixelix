package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.vernissage.model.toDomain
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadPagePaginatedListResources
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.VernissagePagePaginatedResponse
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Inject
class VernissageDirectMessagesService(
    private val api: VernissageApi,
    private val json: Json
): DirectMessagesService {
    override fun getConversations(
        page: Int,
        size: Int
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = loadPagePaginatedListResources {
        val response = api.getConversations(page, size)
        VernissagePagePaginatedResponse(
            data = response.data.map { it.toDomain() },
            page = response.page,
            size = response.size,
            total = response.total
        )
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = loadResource {
        0
    }

    override fun getConversation(conversationId: String) = loadResource<Conversation> {
        throw NotImplementedError("Conversation not supported on Vernissage API yet")
    }

    override fun startConversation(recipientIds: List<String>) = loadResource<Conversation> {
        throw NotImplementedError("Start conversation not supported on Vernissage API yet")
    }

    override fun getChatMessages(conversationId: String, maxId: String?) = loadResource<Chat> {
        throw NotImplementedError("Chat not supported on Vernissage API yet")
    }

    override fun sendMessage(newMessage: NewMessage) = loadResource<Message> {
        throw NotImplementedError("Send message not supported on Vernissage API yet")
    }

    override fun deleteMessage(conversationId: String, messageId: String) = loadResource<Boolean> {
        throw NotImplementedError("Delete message not supported on Vernissage API yet")
    }

    override fun markConversationAsRead(conversationId: String, messageId: String?) = loadResource<Unit> {
        // Not supported on Vernissage yet
    }
}