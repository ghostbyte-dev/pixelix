package com.daniebeler.pfpixelix.domain.service.pixelfed

import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.NewReply
import com.daniebeler.pfpixelix.domain.model.NewReport
import com.daniebeler.pfpixelix.domain.model.PaginatedResponse
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.domain.model.PostContext
import com.daniebeler.pfpixelix.domain.model.toPixelfed
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.PostService
import com.daniebeler.pfpixelix.domain.service.general.ReplyChildrenState
import com.daniebeler.pfpixelix.domain.service.general.ReplyNode
import com.daniebeler.pfpixelix.domain.service.pixelfed.model.toDomain
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadPaginatedListResources
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import com.daniebeler.pfpixelix.utils.executeAndParsePagination
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json

@Inject
class PixelfedPostService(
    private val api: PixelfedApi,
    private val prefs: UserPreferences,
    private val authService: AuthService,
    private val json: Json
) : PostService {
    override fun getPostById(postId: String) = loadResource {
        api.getPostById(postId).toDomain()
    }

    override fun getOwnPosts(
        maxPostId: String?, limit: Int
    ): Flow<Resource<PaginatedResponse<Post>>> {
        val current = authService.getCurrentSession()
        return if (current == null) {
            flowOf(Resource.Error("No account found"))
        } else {
            getPostsByAccountId(current.accountId, maxPostId, limit)
        }
    }

    override fun getPostsOfAccount(
        accountId: String, username: String, maxPostId: String?, limit: Int
    ) = getPostsByAccountId(accountId, maxPostId, limit).filterSensitive(prefs.hideSensitiveContent)

    //    private fun getPostsByAccountId(
//        accountId: String, maxPostId: String?, limit: Int
//    ) = loadPaginatedListResources<Post> {
//        api.getPostsByAccountId(accountId, maxPostId, limit, maxPostId == null).map { it.toDomain() }
//    }
    private fun getPostsByAccountId(
        identifier: String, maxPostId: String?, limit: Int
    ) = loadPaginatedListResources<Post> {
        if (maxPostId.isNullOrBlank()) {
            coroutineScope {
                val onlyPinnedDeferred =
                    async { api.getPostsByAccountId(identifier, null, limit, true) }
                val notPinnedDeferred =
                    async { api.getPostsByAccountId(identifier, null, limit, false) }

                val onlyPinned = onlyPinnedDeferred.await()
                val notPinned = notPinnedDeferred.await()

                val allPosts = onlyPinned.map { it.toDomain() } + notPinned.map { it.toDomain() }
                allPosts
            }
        } else {
            api.getPostsByAccountId(identifier, maxPostId, limit).map { it.toDomain() }
        }
    }

    override fun getLikedPosts(maxId: String?) = flow {
        emit(Resource.Loading())

        try {
            val response: PaginatedResponse<Post> =
                api.getLikedPosts(maxId).executeAndParsePagination(
                    true,
                    "max_id",
                    transform = { dtoList -> dtoList.map { it.toDomain() } }
                )
            val filteredPosts = response.data.filter { it.mediaAttachments.isNotEmpty() }
            val filteredResponse = response.copy(data = filteredPosts)
            emit(Resource.Success(filteredResponse))
        } catch (e: Throwable) {
            emit(Resource.Error(e.message ?: "Unknown error"))
        }

    }

    override fun createReply(postId: String, content: String, mediaIds: List<String>) = loadResource {
        val dto = NewReply(
            status = content,
            toId = postId,
            mediaIds = mediaIds.takeIf { it.isNotEmpty() }
        )
        api.createReply(dto).toDomain()
    }

    override fun getReplies(postId: String) = loadResource {
        api.getReplies(postId).toDomain().descendants.map { post ->
            ReplyNode(
                post = post,
                knownReplyCount = post.replyCount,
                childrenState = ReplyChildrenState.NotLoaded
            )
        }
    }

    override fun postContext(postId: String): Flow<Resource<PostContext>> = loadResource {
        api.getReplies(postId).toDomain()
    }

    override fun likePost(postId: String) = loadResource {
        api.likePost(postId).toDomain()
    }

    override fun unlikePost(postId: String) = loadResource {
        api.unlikePost(postId).toDomain()
    }

    override fun reblogPost(postId: String) = loadResource {
        api.reblogPost(postId).toDomain()
    }

    override fun unreblogPost(postId: String) = loadResource {
        api.unreblogPost(postId).toDomain()
    }

    override fun bookmarkPost(postId: String) = loadResource {
        api.bookmarkPost(postId).toDomain()
    }

    override fun unBookmarkPost(postId: String) = loadResource {
        api.unbookmarkPost(postId).toDomain()
    }

    override fun getBookmarkedPosts(cursor: String?) = flow {
        emit(Resource.Loading())

        try {
            val response: PaginatedResponse<Post> =
                api.getBookmarkedPosts(cursor = cursor).executeAndParsePagination(
                    true,
                    "max_id",
                    transform = { dtoList -> dtoList.map { it.toDomain() } }
                )
            val filteredPosts = response.data.filter { it.mediaAttachments.isNotEmpty() }
            val filteredResponse = response.copy(data = filteredPosts)
            emit(Resource.Success(filteredResponse))
        } catch (e: Throwable) {
            emit(Resource.Error(e.message ?: "Unknown error"))
        }
    }

    override fun reportPost(reportBody: NewReport) = loadResource {
        api.reportPost(reportBody.toPixelfed()).toDomain()
    }

    override fun pinPost(postId: String): Flow<Resource<Post>> = loadResource {
        api.pinPost(postId).toDomain()
    }

    override fun unpinPost(postId: String): Flow<Resource<Post>> = loadResource {
        api.unpinPost(postId).toDomain()
    }

    override fun getLikedBy(postId: String) =
        loadPaginatedListResources<Account> {
            api.getAccountsWhoLikedPost(postId).map { it.toDomain() }
        }
}