package com.daniebeler.pfpixelix.domain.service.pixelfed

import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.file.FileService
import com.daniebeler.pfpixelix.domain.service.file.PlatformFile
import com.daniebeler.pfpixelix.domain.service.general.ConversationFilter
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.PixelfedReadConversationRequest
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.PixelfedSendMessageRequestDto
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.PixelfedStartConversationRequestDto
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.utils.KmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

@Inject
class PixelfedDirectMessagesService(
    private val api: PixelfedApi,
    private val json: Json,
    private val fileService: FileService
): DirectMessagesService {

    private val nextCursors = mutableMapOf<ConversationFilter, String?>()

    override fun getConversations(
        page: Int,
        size: Int,
        filter: ConversationFilter
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = flow {
        emit(Resource.Loading())
        try {
            if (page == 1) {
                nextCursors[filter] = null
            } else if (nextCursors[filter] == null) {
                emit(
                    Resource.Success(
                        PagePaginatedResponse(
                            data = emptyList(),
                            currentPage = page,
                            size = size,
                            total = 0
                        )
                    )
                )
                return@flow
            }

            val response = api.getConversations(
                filter = filter.apiValue,
                limit = size,
                cursor = nextCursors[filter]
            )
            nextCursors[filter] = response.meta?.nextCursor

            val conversations = response.data.map { it.toDomain() }
            val hasMore = !nextCursors[filter].isNullOrEmpty()
            val total = if (hasMore) (page * size) + 1 else (page - 1) * size + conversations.size

            emit(
                Resource.Success(
                    PagePaginatedResponse(
                        data = conversations,
                        currentPage = page,
                        size = size,
                        total = total
                    )
                )
            )
        } catch (e: Throwable) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }

    override fun getUnreadCount(): Flow<Resource<Int>> = loadResource {
        val dto = api.getUnreadCount()
        dto.primary + dto.requests
    }

    override fun getConversation(conversationId: String) = loadResource {
        api.getConversation(conversationId).toDomain()
    }

    override fun startConversation(recipientIds: List<String>) = loadResource {
        api.startConversation(PixelfedStartConversationRequestDto(recipientIds)).toDomain()
    }

    override fun getChatMessages(conversationId: String, maxId: String?, page: Int) = loadResource {
        val response = try {
            api.getChatMessages(conversationId = conversationId, maxId = maxId)
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.NotFound) throw e
            api.getChatMessagesLegacy(conversationId = conversationId, maxId = maxId)
        }
        response.toDomain(conversationId)
    }

    override fun setMessageLiked(conversationId: String, messageId: String, liked: Boolean) = loadResource<Unit> {
        if (liked) {
            api.likeMessage(conversationId = conversationId, messageId = messageId)
        } else {
            api.unlikeMessage(conversationId = conversationId, messageId = messageId)
        }
    }

    override fun getLikedBy(message: Message) = loadResource<List<Account>> {
        coroutineScope {
            message.likedByIds.map { accountId ->
                async {
                    try {
                        api.getAccount(accountId).toDomain()
                    } catch (_: ClientRequestException) {
                        // The account may be deleted or suspended, still show the others
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    override fun uploadImage(uri: KmpUri) = loadResource {
        val file = PlatformFile(uri)
        if (!fileService.exists(file)) error("File doesn't exist")
        val bytes = file.readBytes()
        val mimeType = fileService.getMimeType(file)
        val data = MultiPartFormDataContent(
            parts = formData {
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=${file.nameWithoutExtension}")
                })
            })
        api.uploadMedia(data).toDomain()
    }

    override fun sendMessage(newMessage: NewMessage) = loadResource {
        val request = PixelfedSendMessageRequestDto(
            message = newMessage.message,
            mediaIds = newMessage.mediaIds,
            inReplyToId = newMessage.inReplyToId,
            sensitive = newMessage.sensitive,
            type = newMessage.type
        )
        api.sendMessage(
            conversationId = newMessage.conversationId,
            request = request
        ).toDomain()
    }

    override fun deleteMessage(conversationId: String, messageId: String) = loadResource {
        api.deleteMessage(conversationId = conversationId, messageId = messageId).deleted
    }

    override fun markConversationAsRead(conversationId: String, messageId: String?) = loadResource {
        api.markConversationAsRead(
            conversationId = conversationId,
            request = if (messageId != null) PixelfedReadConversationRequest(messageId) else null
        )
        Unit
    }

    override fun acceptConversationRequest(conversationId: String) = loadResource {
        api.acceptConversationRequest(conversationId)
        Unit
    }

    override fun hideConversation(conversationId: String) = loadResource {
        api.hideConversation(conversationId)
        Unit
    }

    override fun unhideConversation(conversationId: String) = loadResource {
        api.unhideConversation(conversationId)
        Unit
    }

    override fun muteConversation(conversationId: String) = loadResource {
        api.muteConversation(conversationId)
        Unit
    }

    override fun unmuteConversation(conversationId: String) = loadResource {
        api.unmuteConversation(conversationId)
        Unit
    }
}