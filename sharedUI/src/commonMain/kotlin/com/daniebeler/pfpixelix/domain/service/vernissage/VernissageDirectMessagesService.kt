package com.daniebeler.pfpixelix.domain.service.vernissage

import com.daniebeler.pfpixelix.domain.model.Camera
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.domain.model.NewMessage
import com.daniebeler.pfpixelix.domain.model.PagePaginatedResponse
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageApi
import com.daniebeler.pfpixelix.domain.service.general.DirectMessagesService
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadListResources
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
    override fun getConversations(): Flow<Resource<PagePaginatedResponse<Conversation>>> = loadPagePaginatedListResources {
        val response = api.getConversations()
        VernissagePagePaginatedResponse<Conversation>(
            data = response.data.map { it.toDomain() },
            page = response.page,
            size = response.size,
            total = response.total
        )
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