package com.daniebeler.pfpixelix.domain.service.pixelfed

import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.general.CollectionService
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.request.PixelfedCreateCollectionRequest
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import com.daniebeler.pfpixelix.domain.service.utils.loadListResources
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableSharedFlow

@Inject
class PixelfedCollectionService(
    private val api: PixelfedApi
): CollectionService {

    override val collectionRefreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun getCollections(userId: String, page: Int) = loadListResources {
        api.getCollectionsByUserId(userId, page).map { it.toDomain() }
    }

    override fun getCollection(collectionId: String) = loadResource {
        api.getCollection(collectionId).toDomain()
    }

    override fun getPostsOfCollection(collectionId: String, page: Int) = loadListResources {
        api.getPostsOfCollection(collectionId, page).map { it.toDomain() }
    }

    override fun removePostOfCollection(collectionId: String, postId: String) = loadResource {
        api.removePostOfCollection(collectionId, postId)
    }

    override fun addPostOfCollection(collectionId: String, postId: String) = loadResource {
        api.addPostOfCollection(collectionId, postId)
    }

    override fun updateCollection(
        collectionId: String,
        title: String,
        description: String,
        visibility: String
    ) = loadResource {
        api.updateCollection(collectionId, title, description, visibility).toDomain()
    }

    override fun createCollection(
        title: String,
        description: String?,
        visibility: String?,
        sort: String?,
        sensitive: Boolean?,
        statusIds: List<String>?
    ) = loadResource {
        try {
            val res = api.createCollection(
                PixelfedCreateCollectionRequest(
                    title = title,
                    description = description,
                    visibility = visibility,
                    sort = sort,
                    sensitive = sensitive,
                    statusIds = statusIds
                )
            ).toDomain()
            collectionRefreshSignal.tryEmit(Unit)
            res
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) {
                throw Exception("Creating collections is not supported on this server")
            } else {
                throw e
            }
        }
    }

    override fun deleteCollection(collectionId: String) = loadResource {
        try {
            val response = api.deleteCollection(collectionId)
            collectionRefreshSignal.tryEmit(Unit)
            response.deleted
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) {
                throw Exception("Deleting collections is not supported on this server.")
            } else {
                throw e
            }
        }
    }
}