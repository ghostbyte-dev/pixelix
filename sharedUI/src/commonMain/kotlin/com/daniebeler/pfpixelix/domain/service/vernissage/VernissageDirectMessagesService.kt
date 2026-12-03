package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Account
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
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.VernissageSendMessageRequestDto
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

    private val conversationParticipants = mutableMapOf<String, List<String>>()
    private val recipientAccounts = mutableMapOf<String, Account>()
    private val realConversationIdMap = mutableMapOf<String, String>()
    private val existingConversationIds = mutableSetOf<String>()

    private suspend fun getRecipientIds(conversationId: String): List<String> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId
        conversationParticipants[targetConversationId]?.let { if (it.isNotEmpty()) return it }
        conversationParticipants[conversationId]?.let { if (it.isNotEmpty()) return it }

        // 1. Try fetching chat messages page 1
        try {
            val response = api.getChat(conversationId = targetConversationId, page = 1, size = 1)
            val currentAccountId = session.credentials.value?.accountId
            val allParticipants = response.data.flatMap { listOf(it.author) + it.recipients }
            val recipientIds = allParticipants
                .map { it.id }
                .distinct()
                .filter { it != currentAccountId }
            if (recipientIds.isNotEmpty()) {
                conversationParticipants[targetConversationId] = recipientIds
                conversationParticipants[conversationId] = recipientIds
                return recipientIds
            }
        } catch (_: Throwable) {}

        // 2. Try fetching conversations
        try {
            val response = api.getConversations(page = 1, size = 20)
            val currentAccountId = session.credentials.value?.accountId
            response.data.forEach { conv ->
                val recipientIds = conv.participants
                    .map { it.id }
                    .distinct()
                    .filter { it != currentAccountId }
                if (recipientIds.isNotEmpty()) {
                    conversationParticipants[conv.id] = recipientIds
                }
            }
            conversationParticipants[targetConversationId]?.let { if (it.isNotEmpty()) return it }
            conversationParticipants[conversationId]?.let { if (it.isNotEmpty()) return it }
        } catch (_: Throwable) {}

        // 3. Fallback: treat conversationId as the recipient ID itself
        return listOf(conversationId)
    }

    override fun getConversations(
        page: Int,
        size: Int
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = loadPagePaginatedListResources {
        val response = api.getConversations(page, size)
        val currentAccountId = session.credentials.value?.accountId
        response.data.forEach { conv ->
            existingConversationIds.add(conv.id)
            val recipientIds = conv.participants
                .map { it.id }
                .distinct()
                .filter { it != currentAccountId }
            if (recipientIds.isNotEmpty()) {
                conversationParticipants[conv.id] = recipientIds
            }
        }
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
        val recipientId = recipientIds.firstOrNull() ?: throw IllegalArgumentException("No recipient ID provided")
        conversationParticipants[recipientId] = recipientIds

        val account = try {
            api.getUser(recipientId).toDomain()
        } catch (_: Throwable) {
            Account(
                id = recipientId,
                username = recipientId,
                acct = recipientId
            )
        }

        recipientAccounts[recipientId] = account

        Conversation(
            id = recipientId,
            unread = false,
            unreadCount = 0,
            accounts = listOf(account),
            lastMessageText = null,
            lastActivityAt = null,
            isMuted = false,
            lastPost = null
        )
    }

    override fun getChatMessages(conversationId: String, maxId: String?, page: Int) = loadResource {
        val currentAccountId = session.credentials.value?.accountId
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId

        val response = try {
            val res = api.getChat(conversationId = targetConversationId, page = page, size = 40)
            existingConversationIds.add(targetConversationId)
            existingConversationIds.add(conversationId)
            res
        } catch (e: Throwable) {
            if (page == 1) {
                val account = recipientAccounts[conversationId]
                    ?: recipientAccounts[targetConversationId]
                    ?: try { api.getUser(conversationId).toDomain() } catch (_: Throwable) { null }
                return@loadResource Chat(
                    avatar = account?.avatar.orEmpty(),
                    id = conversationId,
                    isLocal = true,
                    messages = emptyList(),
                    muted = false,
                    name = account?.displayname?.takeIf { it.isNotBlank() }
                        ?: account?.username
                        ?: account?.acct
                        ?: "",
                    timeAgo = "",
                    url = account?.url.orEmpty(),
                    username = account?.username.orEmpty(),
                    hasMore = false,
                    participantId = account?.id ?: conversationId,
                    accounts = if (account != null) listOf(account) else emptyList()
                )
            } else {
                throw e
            }
        }

        val allParticipants = response.data.flatMap { listOf(it.author) + it.recipients }
        val participantAccounts = allParticipants.map { it.toDomain() }.distinctBy { it.id }
        val recipientIds = allParticipants
            .map { it.id }
            .distinct()
            .filter { it != currentAccountId }
        if (recipientIds.isNotEmpty()) {
            conversationParticipants[conversationId] = recipientIds
            conversationParticipants[targetConversationId] = recipientIds
        }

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
            participantId = otherAccount?.id,
            accounts = participantAccounts
        )
    }

    override fun sendMessage(newMessage: NewMessage) = loadResource<Message> {
        val targetConversationId = realConversationIdMap[newMessage.conversationId] ?: newMessage.conversationId
        val recipientIds = getRecipientIds(targetConversationId)
        val request = VernissageSendMessageRequestDto(
            recipientIds = recipientIds,
            note = newMessage.message.orEmpty(),
            attachmentIds = newMessage.mediaIds ?: emptyList(),
            replyToStatusId = newMessage.inReplyToId,
            sensitive = newMessage.sensitive ?: false
        )

        val isExisting = existingConversationIds.contains(targetConversationId) ||
                existingConversationIds.contains(newMessage.conversationId) ||
                realConversationIdMap.containsKey(newMessage.conversationId)

        val responseDto = if (isExisting) {
            api.sendMessage(conversationId = targetConversationId, body = request)
        } else {
            api.startDirectMessage(body = request)
        }

        if (responseDto.conversationId.isNotBlank()) {
            realConversationIdMap[newMessage.conversationId] = responseDto.conversationId
            existingConversationIds.add(responseDto.conversationId)
            existingConversationIds.add(newMessage.conversationId)
            conversationParticipants[responseDto.conversationId] = recipientIds
            conversationParticipants[newMessage.conversationId] = recipientIds
        }

        val currentAccountId = session.credentials.value?.accountId
        val timestamp = responseDto.publishedAt ?: responseDto.status?.createdAt.orEmpty()
        responseDto.toDomain(
            currentAccountId = currentAccountId,
            formattedTime = timeAgo(timestamp).ifEmpty { timestamp }
        )
    }

    override fun deleteMessage(conversationId: String, messageId: String) = loadResource<Boolean> {
        throw NotImplementedError("Delete message not supported on Vernissage API yet")
    }

    override fun markConversationAsRead(conversationId: String, messageId: String?) = loadResource<Unit> {
        // Not supported on Vernissage yet
    }
}
