package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.Chat
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.ConversationFilter
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadPagePaginatedListResources
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.domain.service.vernissage.model.VernissagePagePaginatedResponse
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.VernissageMuteDirectMessageRequestDto
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.VernissageReadDirectMessagesRequestDto
import com.daniebeler.pfpixelix.domain.service.vernissage.model.request.VernissageSendMessageRequestDto
import com.daniebeler.pfpixelix.domain.service.vernissage.model.toDomain
import com.daniebeler.pfpixelix.utils.KmpUri
import com.daniebeler.pfpixelix.utils.timeAgo
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Inject
class VernissageDirectMessagesService(
    private val api: VernissageApi,
    private val json: Json,
    private val session: Session,
    private val postEditorService: VernissagePostEditorService
): DirectMessagesService {

    private val conversationParticipants = mutableMapOf<String, List<String>>()
    private val recipientAccounts = mutableMapOf<String, Account>()
    private val realConversationIdMap = mutableMapOf<String, String>()
    private val existingConversationIds = mutableSetOf<String>()
    private val conversationStatusIdsMap = mutableMapOf<String, MutableSet<String>>()

    private suspend fun getRecipientIds(conversationId: String): List<String> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId
        conversationParticipants[targetConversationId]?.let { if (it.isNotEmpty()) return it }
        conversationParticipants[conversationId]?.let { if (it.isNotEmpty()) return it }

        // 1. Try fetching conversation directly
        try {
            val conv = api.getConversation(targetConversationId)
            val currentAccountId = session.credentials.value?.accountId
            val recipientIds = conv.participants
                .map { it.id }
                .distinct()
                .filter { it != currentAccountId }
            if (recipientIds.isNotEmpty()) {
                conversationParticipants[targetConversationId] = recipientIds
                conversationParticipants[conversationId] = recipientIds
                return recipientIds
            }
        } catch (_: Throwable) {}

        // 2. Try fetching chat messages page 1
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

        // 3. Try fetching conversations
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

        // 4. Fallback: treat conversationId as the recipient ID itself
        return listOf(conversationId)
    }

    override fun getConversations(
        page: Int,
        size: Int,
        filter: ConversationFilter
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = loadPagePaginatedListResources {
        if (filter != ConversationFilter.PRIMARY) {
            return@loadPagePaginatedListResources VernissagePagePaginatedResponse(
                data = emptyList(),
                page = page,
                size = size,
                total = 0
            )
        }
        val response = api.getConversations(page, size)
        val currentAccountId = session.credentials.value?.accountId
        response.data.forEach { conv ->
            existingConversationIds.add(conv.id)
            conv.lastStatusId?.let { statusId ->
                if (statusId.isNotBlank()) {
                    conversationStatusIdsMap.getOrPut(conv.id) { mutableSetOf() }.add(statusId)
                }
            }
            val recipientIds = conv.participants
                .map { it.id }
                .distinct()
                .filter { it != currentAccountId }
            if (recipientIds.isNotEmpty()) {
                conversationParticipants[conv.id] = recipientIds
                recipientIds.forEach { recipientId ->
                    realConversationIdMap[recipientId] = conv.id
                    conversationStatusIdsMap[conv.id]?.let { statusIds ->
                        conversationStatusIdsMap.getOrPut(recipientId) { mutableSetOf() }.addAll(statusIds)
                    }
                }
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
        val response = api.getConversations(page = 1, size = 50)
        response.data.count { it.hasUnreadMessages }
    }

    override fun getConversation(conversationId: String) = loadResource<Conversation> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId
        val dto = try {
            api.getConversation(targetConversationId)
        } catch (e: Throwable) {
            if (targetConversationId != conversationId) {
                api.getConversation(conversationId)
            } else {
                throw e
            }
        }

        existingConversationIds.add(dto.id)
        existingConversationIds.add(conversationId)
        realConversationIdMap[conversationId] = dto.id

        dto.lastStatusId?.let { statusId ->
            if (statusId.isNotBlank()) {
                conversationStatusIdsMap.getOrPut(dto.id) { mutableSetOf() }.add(statusId)
                conversationStatusIdsMap.getOrPut(conversationId) { mutableSetOf() }.add(statusId)
            }
        }

        val currentAccountId = session.credentials.value?.accountId
        val recipientIds = dto.participants
            .map { it.id }
            .distinct()
            .filter { it != currentAccountId }
        if (recipientIds.isNotEmpty()) {
            conversationParticipants[dto.id] = recipientIds
            conversationParticipants[conversationId] = recipientIds
            recipientIds.forEach { recipientId ->
                realConversationIdMap[recipientId] = dto.id
            }
        }

        dto.participants.forEach { participantDto ->
            val account = participantDto.toDomain()
            recipientAccounts[account.id] = account
        }

        dto.toDomain()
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

        val fetchedStatusIds = response.data.mapNotNull { dto ->
            dto.status?.id?.takeIf { it.isNotBlank() } ?: dto.id.takeIf { it.isNotBlank() }
        }

        val realConvId = response.data.firstOrNull()?.conversationId?.takeIf { it.isNotBlank() }
        if (realConvId != null) {
            realConversationIdMap[conversationId] = realConvId
            realConversationIdMap[targetConversationId] = realConvId
            existingConversationIds.add(realConvId)
            if (fetchedStatusIds.isNotEmpty()) {
                conversationStatusIdsMap.getOrPut(realConvId) { mutableSetOf() }.addAll(fetchedStatusIds)
            }
        }

        if (fetchedStatusIds.isNotEmpty()) {
            conversationStatusIdsMap.getOrPut(conversationId) { mutableSetOf() }.addAll(fetchedStatusIds)
            conversationStatusIdsMap.getOrPut(targetConversationId) { mutableSetOf() }.addAll(fetchedStatusIds)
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

    override fun uploadImage(uri: KmpUri) = postEditorService.uploadMedia(uri)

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

        val statusId = responseDto.status?.id?.takeIf { it.isNotBlank() } ?: responseDto.id.takeIf { it.isNotBlank() }
        if (statusId != null) {
            conversationStatusIdsMap.getOrPut(newMessage.conversationId) { mutableSetOf() }.add(statusId)
            conversationStatusIdsMap.getOrPut(targetConversationId) { mutableSetOf() }.add(statusId)
            if (responseDto.conversationId.isNotBlank()) {
                conversationStatusIdsMap.getOrPut(responseDto.conversationId) { mutableSetOf() }.add(statusId)
            }
        }

        val currentAccountId = session.credentials.value?.accountId
        val timestamp = responseDto.publishedAt ?: responseDto.status?.createdAt.orEmpty()
        responseDto.toDomain(
            currentAccountId = currentAccountId,
            formattedTime = timeAgo(timestamp).ifEmpty { timestamp }
        )
    }

    override fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean) = loadResource<Unit> {
        if (liked) api.likePost(messageId) else api.unlikePost(messageId)
    }

    override fun getLikedBy(message: Message) = loadResource<List<Account>> {
        api.getFavourited(message.id).data.map { it.toDomain() }
    }

    override fun deleteMessage(conversationId: String, messageId: String) = loadResource<Boolean> {
        api.deletePost(messageId)
        true
    }

    override fun markConversationAsRead(conversationId: String, messageId: String?) = loadResource<Unit> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId

        val statusIdsToMark = if (messageId != null) {
            listOf(messageId)
        } else {
            val cached = conversationStatusIdsMap[targetConversationId]?.toList()
                ?: conversationStatusIdsMap[conversationId]?.toList()
            if (!cached.isNullOrEmpty()) {
                cached
            } else {
                try {
                    val res = api.getChat(conversationId = targetConversationId, page = 1, size = 40)
                    val ids = res.data.mapNotNull { dto ->
                        dto.status?.id?.takeIf { it.isNotBlank() } ?: dto.id.takeIf { it.isNotBlank() }
                    }
                    if (ids.isNotEmpty()) {
                        conversationStatusIdsMap.getOrPut(targetConversationId) { mutableSetOf() }.addAll(ids)
                        conversationStatusIdsMap.getOrPut(conversationId) { mutableSetOf() }.addAll(ids)
                    }
                    ids
                } catch (_: Throwable) {
                    emptyList()
                }
            }
        }

        if (statusIdsToMark.isNotEmpty()) {
            api.markDirectMessagesAsRead(
                conversationId = targetConversationId,
                body = VernissageReadDirectMessagesRequestDto(statusIds = statusIdsToMark)
            )
        }
    }

    override fun acceptConversationRequest(conversationId: String) = loadResource<Unit> {
        throw NotImplementedError("Accepting conversation requests not supported on Vernissage API")
    }

    override fun hideConversation(conversationId: String) = loadResource<Unit> {
        throw NotImplementedError("Hiding conversations not supported on Vernissage API")
    }

    override fun unhideConversation(conversationId: String) = loadResource<Unit> {
        throw NotImplementedError("Unhiding conversations not supported on Vernissage API")
    }

    override fun muteConversation(conversationId: String) = loadResource<Unit> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId
        api.muteDirectMessage(
            conversationId = targetConversationId,
            body = VernissageMuteDirectMessageRequestDto(isMuted = true)
        )
    }

    override fun unmuteConversation(conversationId: String) = loadResource<Unit> {
        val targetConversationId = realConversationIdMap[conversationId] ?: conversationId
        api.muteDirectMessage(
            conversationId = targetConversationId,
            body = VernissageMuteDirectMessageRequestDto(isMuted = false)
        )
    }
}

