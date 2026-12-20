package com.daniebeler.pfpixelix.ui.composables.profile.own_profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.general.AccountService
import com.daniebeler.pfpixelix.domain.service.general.AppIconService
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.BackendType
import com.daniebeler.pfpixelix.domain.service.general.CollectionService
import com.daniebeler.pfpixelix.domain.service.general.PostService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.platform.Platform
import com.daniebeler.pfpixelix.domain.service.preferences.UserPreferences
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.ui.composables.profile.AccountState
import com.daniebeler.pfpixelix.ui.composables.profile.CollectionsState
import com.daniebeler.pfpixelix.ui.composables.profile.PostsState
import com.daniebeler.pfpixelix.ui.composables.profile.ViewEnum
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.follower
import pixelix.app.generated.resources.following
import pixelix.app.generated.resources.posts

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class OwnProfileViewModel(
    private val accountService: AccountService,
    private val postService: PostService,
    private val prefs: UserPreferences,
    private val collectionService: CollectionService,
    private val authService: AuthService,
    private val platform: Platform,
    appIconService: AppIconService,
    session: Session
) : ViewModel() {
    val capabilities = session.capabilities
    val backendType: BackendType = session.backendType.value
    var accountState by mutableStateOf(AccountState())
    var postsState by mutableStateOf(PostsState())
    var ownDomain by mutableStateOf("")
    var view by mutableStateOf(ViewEnum.Grid)
    private var collectionPage by mutableIntStateOf(1)
    val appIcon = appIconService.currentIcon

    var collectionsState by mutableStateOf(CollectionsState())

    var postsLabel by mutableStateOf("")
    var followerLabel by mutableStateOf("")
    var followingLabel by mutableStateOf("")

    init {
        loadData(false)

        viewModelScope.launch {
            prefs.showUserGridTimelineFlow.collect { res ->
                view = ViewEnum.getView(res)
            }
        }

        viewModelScope.launch {
            collectionService.collectionRefreshSignal.collect {
                accountState.account?.let {
                    getCollections(it.id, false)
                }
            }
        }

        ownDomain = authService.getCurrentSession()?.serverUrl.orEmpty()
    }

    private fun resolvePluralLabels(account: Account) {
        viewModelScope.launch {
            postsLabel = getPluralString(Res.plurals.posts, account.postsCount, account.postsCount)
            followerLabel = getPluralString(
                Res.plurals.follower,
                account.followersCount,
                account.followersCount
            )
            followingLabel = getPluralString(
                Res.plurals.following,
                account.followingCount,
                account.followingCount
            )
        }
    }

    fun dismissError() {
        accountState = accountState.copy(error = "")
    }

    fun updateAccountSwitch() {
        loadData(false)
        ownDomain = authService.getCurrentSession()?.serverUrl.orEmpty()
    }

    fun loadData(refreshing: Boolean) {
        getAccount(refreshing)
        getPostsFirstLoad(refreshing)

        if (capabilities.value.profile.showCollectionsOwnProfile) {
            viewModelScope.launch {
                val currentLoginData = authService.getCurrentSession()
                currentLoginData?.let {
                    collectionsState = collectionsState.copy(endReached = false)
                    getCollections(it.accountId, false)
                }
            }
        }
    }

    private fun getAccount(refreshing: Boolean) {
        accountService.getOwnAccount().onEach { result ->
            accountState = when (result) {
                is Resource.Success -> {
                    resolvePluralLabels(result.data)
                    AccountState(account = result.data)
                }

                is Resource.Error -> {
                    AccountState(error = result.message)
                }

                is Resource.Loading -> {
                    accountState.copy(isLoading = true, refreshing = refreshing)
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun getPostsFirstLoad(refreshing: Boolean) {
        if (postsState.posts.isNotEmpty() && !refreshing) {
            return
        }
        postService.getOwnPosts().onEach { result ->
            postsState = when (result) {
                is Resource.Success -> {
                    val newPosts = result.data.data
                    val endReached = (result.data.data.size) < PixelfedApi.PROFILE_POSTS_LIMIT
                    val distinctList = newPosts.distinctBy { it.id }
                    PostsState(
                        posts = distinctList,
                        endReached = endReached,
                        nextId = result.data.next
                    )
                }

                is Resource.Error -> {
                    PostsState(error = result.message)
                }

                is Resource.Loading -> {
                    PostsState(
                        isLoading = true,
                        posts = postsState.posts,
                        refreshing = refreshing,
                        nextId = postsState.nextId
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun getPostsPaginated() {
        if (postsState.posts.isNotEmpty() && !postsState.isLoading && !postsState.endReached) {
            postService.getOwnPosts(postsState.nextId).onEach { result ->
                postsState = when (result) {
                    is Resource.Success -> {
                        val newPosts = result.data.data
                        val endReached = result.data.data.size < PixelfedApi.PROFILE_POSTS_LIMIT
                        val rawList = postsState.posts + newPosts
                        val distinctList = rawList.distinctBy { it.id }
                        PostsState(
                            posts = distinctList,
                            endReached = endReached,
                            nextId = result.data.next
                        )
                    }

                    is Resource.Error -> {
                        PostsState(error = result.message)
                    }

                    is Resource.Loading -> {
                        PostsState(
                            isLoading = true,
                            posts = postsState.posts,
                            nextId = postsState.nextId
                        )
                    }
                }
            }.launchIn(viewModelScope)
        }
    }

    fun getCollections(userId: String, paginated: Boolean) {
        if (paginated && collectionsState.endReached) {
            return
        }
        if (!paginated) {
            collectionPage = 1
        } else {
            collectionPage++
        }
        collectionService.getCollections(userId, collectionPage).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    collectionsState = if (!paginated) {
                        CollectionsState(collections = result.data, endReached = result.data.isEmpty())
                    } else {
                        val endReached = result.data.isEmpty()
                        CollectionsState(
                            collections = collectionsState.collections + result.data,
                            endReached = endReached
                        )
                    }
                }

                is Resource.Error -> {
                    collectionsState =
                        CollectionsState(error = result.message)
                }

                is Resource.Loading -> {
                    collectionsState = CollectionsState(
                        isLoading = true, collections = collectionsState.collections
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun createCollection(
        title: String,
        description: String? = null,
        visibility: String? = null,
        sort: String? = null,
        sensitive: Boolean? = null,
        statusIds: List<String>? = null,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        collectionService.createCollection(title, description, visibility, sort, sensitive, statusIds)
            .onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        accountState.account?.let {
                            getCollections(it.id, false)
                        }
                        onResult?.invoke(true, null)
                    }
                    is Resource.Error -> {
                        onResult?.invoke(false, result.message)
                    }
                    is Resource.Loading -> {}
                }
            }
            .launchIn(viewModelScope)
    }

    fun openUrl(url: String) {
        platform.openUrl(url)
    }

    fun changeView(newView: ViewEnum) {
        view = newView
        prefs.showUserGridTimeline = newView.ordinal
    }

    fun postGetsDeleted(postId: String) {
        postsState = postsState.copy(posts = postsState.posts.filter { post -> post.id != postId })
        accountState = accountState.copy(
            account = accountState.account?.copy(
                postsCount = accountState.account?.postsCount?.minus(
                    1
                )
                    ?: 0
            )
        )
    }

    fun updatePost(post: Post) {
        postsState = postsState.copy(posts = postsState.posts.map {
            if (it.id == post.id) {
                post
            } else {
                it
            }
        })
    }
}