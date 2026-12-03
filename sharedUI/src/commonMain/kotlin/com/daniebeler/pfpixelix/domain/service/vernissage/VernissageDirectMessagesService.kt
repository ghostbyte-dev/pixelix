package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadPagePaginatedListResources
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.VernissagePagePaginatedResponse
import com.daniebeler.pfpixelix.domain.service.vernissage.model.toDomain
import com.daniebeler.pfpixelix.utils.timeAgo
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Inject
class VernissageDirectMessagesService(
    private val api: VernissageApi,
    private val json: Json,
    private val session: Session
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

    override fun getChatMessages(conversationId: String, maxId: String?, page: Int) = loadResource {
        val response = api.getChat(conversationId = conversationId, page = page, size = 40)
        val currentAccountId = session.credentials.value?.accountId
        val allParticipants = response.data.flatMap { listOf(it.author) + it.recipients }
        val otherAccount = (allParticipants.firstOrNull { it.id != currentAccountId }
            ?: allParticipants.firstOrNull())?.toDomain()

        val messages = response.data.map { dto ->
            val timestamp = dto.publishedAt ?: dto.status?.createdAt.orEmpty()
            dto.toDomain(
                currentAccountId = currentAccountId,
                formattedTime = timeAgo(timestamp).ifEmpty { timestamp }
            )
        }

        val hasMore = response.page * response.size < response.total && response.data.isNotEmpty()

        Chat(
            avatar = otherAccount?.avatar.orEmpty(),
            id = conversationId,
            isLocal = true,
            messages = messages,
            muted = false,
            name = otherAccount?.displayname?.takeIf { it.isNotBlank() }
                ?: otherAccount?.username
                ?: otherAccount?.acct
                ?: "",
            timeAgo = "",
            url = otherAccount?.url.orEmpty(),
            username = otherAccount?.username.orEmpty(),
            hasMore = hasMore,
            participantId = otherAccount?.id
        )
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