package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Collection
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedCollectionService
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow


interface CollectionService {

    val collectionRefreshSignal: MutableSharedFlow<Unit>

    fun getCollections(userId: String, page: Int): Flow<Resource<List<Collection>>>

    fun getCollection(collectionId: String): Flow<Resource<Collection>>

    fun getPostsOfCollection(collectionId: String, page: Int = 1): Flow<Resource<List<Post>>>

    fun removePostOfCollection(collectionId: String, postId: String): Flow<Resource<String>>

    fun addPostOfCollection(collectionId: String, postId: String): Flow<Resource<String>>

    fun updateCollection(
        collectionId: String,
        title: String,
        description: String,
        visibility: String
    ): Flow<Resource<Collection>>

    fun createCollection(
        title: String,
        description: String? = null,
        visibility: String? = null,
        sort: String? = null,
        sensitive: Boolean? = null,
        statusIds: List<String>? = null
    ): Flow<Resource<Collection>>

    fun deleteCollection(collectionId: String): Flow<Resource<Boolean>>
}

@Inject
@SingleIn(AppScope::class)
class CollectionServiceDelegate(
    private val session: Session,
    private val pixelfed: PixelfedCollectionService,
    //private val vernissage: VernissageTimelineService
) : CollectionService {

    private val current: CollectionService
        get() = when (session.backendType) {
            // BackendType.VERNISSAGE -> vernissage
            else -> pixelfed
        }

    override val collectionRefreshSignal: MutableSharedFlow<Unit>
        get() = current.collectionRefreshSignal

    override fun getCollections(
        userId: String,
        page: Int
    ): Flow<Resource<List<Collection>>> = current.getCollections(userId, page)

    override fun getCollection(collectionId: String): Flow<Resource<Collection>> = current.getCollection(collectionId)

    override fun getPostsOfCollection(
        collectionId: String,
        page: Int
    ): Flow<Resource<List<Post>>> = current.getPostsOfCollection(collectionId, page)

    override fun removePostOfCollection(
        collectionId: String,
        postId: String
    ): Flow<Resource<String>> = current.removePostOfCollection(collectionId,postId)

    override fun addPostOfCollection(
        collectionId: String,
        postId: String
    ): Flow<Resource<String>> = current.addPostOfCollection(collectionId, postId)

    override fun updateCollection(
        collectionId: String,
        title: String,
        description: String,
        visibility: String
    ): Flow<Resource<Collection>> = current.updateCollection(collectionId, title, description, visibility)

    override fun createCollection(
        title: String,
        description: String?,
        visibility: String?,
        sort: String?,
        sensitive: Boolean?,
        statusIds: List<String>?
    ): Flow<Resource<Collection>> = current.createCollection(
        title, description, visibility, sort, sensitive, statusIds
    )

    override fun deleteCollection(collectionId: String): Flow<Resource<Boolean>> = current.deleteCollection(collectionId)
}