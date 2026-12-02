package com.daniebeler.pfpixelix.domain.service.pixelfed

import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

@Inject
class PixelfedDirectMessagesService(
    private val api: PixelfedApi,
    private val json: Json
): DirectMessagesService {
    override fun getConversations(
        page: Int,
        size: Int
    ): Flow<Resource<PagePaginatedResponse<Conversation>>> = flow {
        emit(Resource.Loading())
        try {
            if (page > 1) {
                emit(Resource.Success(PagePaginatedResponse(data = emptyList(), currentPage = page, size = size, total = 0)))
            } else {
                val dtos = api.getConversations()
                val conversations = dtos.map { it.toDomain() }
                emit(Resource.Success(
                    PagePaginatedResponse(
                        data = conversations,
                        currentPage = 1,
                        size = conversations.size,
                        total = conversations.size
                    )
                ))
            }
        } catch (e: Throwable) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }

    override fun getChat(accountId: String, maxId: String?) = loadResource {
        api.getChat(accountId, maxId).toDomain()
    }

    override fun sendMessage(createMessageDto: NewMessage) = loadResource {
        api.sendMessage(createMessageDto).toDomain()
    }

    override fun deleteMessage(id: String) = loadResource {
        api.deleteMessage(id)
    }
}