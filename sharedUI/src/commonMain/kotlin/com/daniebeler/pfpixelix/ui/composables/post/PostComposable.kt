package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Size
import com.daniebeler.pfpixelix.domain.model.MediaAttachment
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.ui.composables.hashtagMentionText.HashtagsMentionsTextView
import com.daniebeler.pfpixelix.ui.composables.post.reply.OwnReplyState
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposableDialog
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.PlatformIcon
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.formatLocalized
import com.daniebeler.pfpixelix.utils.rememberBlurHashBitmap
import com.daniebeler.pfpixelix.utils.timeAgo
import com.daniebeler.pfpixelix.utils.zoomable.rememberZoomState
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.engawapg.lib.zoomable.snapBackZoomable
import net.engawapg.lib.zoomable.zoomable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.and
import pixelix.app.generated.resources.bookmark
import pixelix.app.generated.resources.bookmark_filled
import pixelix.app.generated.resources.browser
import pixelix.app.generated.resources.camera
import pixelix.app.generated.resources.cancel
import pixelix.app.generated.resources.chatbubble
import pixelix.app.generated.resources.chemistry
import pixelix.app.generated.resources.close
import pixelix.app.generated.resources.datetime
import pixelix.app.generated.resources.default_avatar
import pixelix.app.generated.resources.delete
import pixelix.app.generated.resources.delete_post
import pixelix.app.generated.resources.document_text
import pixelix.app.generated.resources.exposure
import pixelix.app.generated.resources.film
import pixelix.app.generated.resources.flash
import pixelix.app.generated.resources.heart
import pixelix.app.generated.resources.heart_filled
import pixelix.app.generated.resources.lens
import pixelix.app.generated.resources.license
import pixelix.app.generated.resources.liked_by
import pixelix.app.generated.resources.location
import pixelix.app.generated.resources.media_description
import pixelix.app.generated.resources.menu_two
import pixelix.app.generated.resources.ok
import pixelix.app.generated.resources.others
import pixelix.app.generated.resources.pin
import pixelix.app.generated.resources.reblogged_by
import pixelix.app.generated.resources.repost
import pixelix.app.generated.resources.repost_strong
import pixelix.app.generated.resources.scan
import pixelix.app.generated.resources.software
import pixelix.app.generated.resources.tag
import pixelix.app.generated.resources.this_action_cannot_be_undone
import pixelix.app.generated.resources.trash

internal val HeartRedColor = Color(0xFFDD2E44)

private enum class BottomSheetType { None, Comments, Menu, Likes }

@Composable
fun PostComposable(
    post: Post,
    navController: AppNavigator,
    postGetsDeleted: (postId: String) -> Unit,
    setZindex: (zIndex: Float) -> Unit,
    openReplies: Boolean = false,
    modifier: Modifier = Modifier,
    updatePost: (post: Post) -> Unit = {},
    fullQuality: Boolean,
    viewModel: PostViewModel = metroViewModel(key = "post" + post.id)
) {
    var postId by remember { mutableStateOf(post.id) }
    var activeSheet by remember {
        mutableStateOf(if (openReplies) BottomSheetType.Comments else BottomSheetType.None)
    }

    val timeAgoText = produceState(initialValue = "") {
        value = timeAgo(post.createdAt)
    }

    LaunchedEffect(Unit) {
        if (post.reblogId != null) postId = post.reblogId
        if (viewModel.post == null) viewModel.updatePost(post)
    }

    LaunchedEffect(viewModel.deleteEvents) {
        viewModel.deleteEvents.collect { event ->
            when (event) {
                is DeleteEvent.Success -> {
                    postGetsDeleted(post.id)
                }
            }
        }
    }

    LaunchedEffect(post) {
        if (viewModel.post == null || viewModel.post!!.copy() != post.copy()) {
            viewModel.updatePost(post)
        }
    }

    LaunchedEffect(openReplies) {
        if (openReplies) viewModel.loadRepliesInit(postId)
    }

    val pagerState = rememberPagerState(pageCount = { post.mediaAttachments.count() })

    var animateBoost by remember { mutableStateOf(false) }
    val boostRotation by animateFloatAsState(
        label = "BoostRotation",
        targetValue = if (animateBoost) 720f else 0f,
        animationSpec = tween(durationMillis = 800, easing = EaseInOut),
    )

    var animateHeart by remember { mutableStateOf(false) }
    val heartScale by animateFloatAsState(
        targetValue = if (animateHeart) 1.3f else 1f,
        animationSpec = tween(durationMillis = 200, easing = LinearEasing),
        finishedListener = { animateHeart = false })

    // Render the supplied post immediately; waiting for LaunchedEffect would collapse the item.
    val currentPost = viewModel.post ?: post

    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)
    ) {
        PostHeader(
            post = currentPost,
            timeAgoText = timeAgoText.value,
            navController = navController,
            onMenuClick = { activeSheet = BottomSheetType.Menu })

        PostMediaSection(
            post = currentPost,
            viewModel = viewModel,
            pagerState = pagerState,
            postId = postId,
            setZindex = setZindex,
            isMasonry = false,
            roundedCornerShape = RoundedCornerShape(0.dp),
            onLikeAnimation = { animateHeart = true },
            updatePost = updatePost,
            fullQuality = fullQuality,
            navController = navController
        )

        PostActionBar(
            post = currentPost,
            viewModel = viewModel,
            postId = postId,
            heartScale = heartScale,
            boostRotation = boostRotation,
            pagerState = pagerState,
            animateHeart = { animateHeart = true },
            animateBoost = { animateBoost = !animateBoost },
            onCommentsClick = {
                viewModel.loadRepliesInit(postId)
                viewModel.getInstance()
                activeSheet = BottomSheetType.Comments
            },
            onLikesClick = {
                viewModel.loadLikedBy(postId)
                activeSheet = BottomSheetType.Likes
            },
            navController = navController,
            updatePost = updatePost,
            hideMetadataPref = viewModel.hideMetadataPref
        )
    }

    PostBottomSheet(
        activeSheet = activeSheet,
        post = currentPost,
        viewModel = viewModel,
        pagerState = pagerState,
        navController = navController,
        onDismiss = { activeSheet = BottomSheetType.None },
        updatePost = updatePost
    )

    PostDeleteDialog(viewModel = viewModel)

    LoadingComposable(isLoading = viewModel.deleteState.isLoading)
    ErrorComposableDialog(viewModel.deleteState.error, {
        viewModel.deleteState = DeleteState()
    })
    ErrorComposableDialog(viewModel.ownReplyState.error, {
        viewModel.ownReplyState = OwnReplyState()
    })
    ErrorComposableDialog(viewModel.replyAttachmentError, { viewModel.replyAttachmentError = "" })
    ErrorComposableDialog(viewModel.repliesState.error, {
        viewModel.repliesState = viewModel.repliesState.copy(error = "")
    })
}


@Composable
fun MasonryPost(
    post: Post,
    navController: AppNavigator,
    roundedCornerShape: RoundedCornerShape,
    viewModel: PostViewModel = metroViewModel(key = "post" + post.id)
) {
    var postId by remember { mutableStateOf(post.id) }

    LaunchedEffect(Unit) {
        if (post.reblogId != null) postId = post.reblogId
        if (viewModel.post == null) viewModel.updatePost(post)
    }

    LaunchedEffect(post) {
        if (viewModel.post == null || viewModel.post!!.copy() != post.copy()) {
            viewModel.updatePost(post)
        }
    }
    val pagerState = rememberPagerState(pageCount = { post.mediaAttachments.count() })

    PostMediaSection(
        post = post,
        viewModel = viewModel,
        pagerState = pagerState,
        postId = postId,
        isMasonry = true,
        roundedCornerShape = roundedCornerShape,
        onLikeAnimation = {},
        navController = navController,
        setZindex = {},
        updatePost = {},
        fullQuality = false
    )
}

@Composable
private fun PostHeader(
    post: Post, timeAgoText: String, navController: AppNavigator, onMenuClick: () -> Unit
) {
    post.rebloggedBy?.let { reblogAccount ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().clickable {
                navController.navigate(
                    Destination.Profile(
                        reblogAccount.id, reblogAccount.username
                    )
                )
            }.padding(start = 16.dp, end = 12.dp, bottom = 4.dp)
        ) {
            Icon(
                vectorResource(Res.drawable.repost),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                stringResource(
                    Res.string.reblogged_by, reblogAccount.displayname ?: reblogAccount.username
                ), style = MaterialTheme.typography.labelMedium
            )
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable {
            navController.navigate(Destination.Profile(post.account.id, post.account.acct))
        }.padding(start = 16.dp, end = 6.dp, bottom = 8.dp)
    ) {
        AsyncImage(
            model = post.account.avatar,
            error = painterResource(Res.drawable.default_avatar),
            contentDescription = null,
            modifier = Modifier.height(36.dp).width(36.dp).clip(CircleShape)
        )
        Column(modifier = Modifier.padding(start = 8.dp).weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = post.account.displayname.orEmpty().ifBlank { post.account.username },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 0.57.em,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                PlatformIcon(post.account)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = timeAgoText,
                style = MaterialTheme.typography.labelMedium,
                lineHeight = 0.67.em,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }


        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = vectorResource(Res.drawable.menu_two), contentDescription = null
            )
        }
    }
}

@Composable
private fun PostMediaSection(
    post: Post,
    viewModel: PostViewModel,
    pagerState: PagerState,
    postId: String,
    isMasonry: Boolean,
    roundedCornerShape: RoundedCornerShape,
    setZindex: (zIndex: Float) -> Unit,
    onLikeAnimation: () -> Unit,
    updatePost: (post: Post) -> Unit,
    fullQuality: Boolean,
    navController: AppNavigator
) {
    if (post.mediaAttachments.isNotEmpty()) {
        Column {
            // The frame owns measurement for every state, including hidden sensitive media.
            Box(
                Modifier.fillMaxWidth().aspectRatio(post.mediaAttachments.postMediaAspectRatio())
            ) {
                if (post.sensitive && !viewModel.showPost && viewModel.blurSensitiveContent) {
                    PostSensitiveOverlay(
                        post = post,
                        viewModel = viewModel,
                        isMasonry = isMasonry,
                        roundedCornerShape = roundedCornerShape
                    )
                } else {
                    PostMediaContent(
                        post = post,
                        viewModel = viewModel,
                        pagerState = pagerState,
                        postId = postId,
                        isMasonry = isMasonry,
                        roundedCornerShape = roundedCornerShape,
                        setZindex = setZindex,
                        onLikeAnimation = onLikeAnimation,
                        updatePost = updatePost,
                        fullQuality = fullQuality,
                        navController = navController
                    )
                }
            }

            // Keep the indicator's space even while sensitive media is hidden.
            if (post.mediaAttachments.size > 1 && !isMasonry) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    Modifier.wrapContentHeight().fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pagerState.pageCount) { iteration ->
                        val color = if (pagerState.currentPage == iteration) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                        Box(
                            Modifier.padding(2.dp).clip(CircleShape).background(color).size(8.dp)
                        )
                    }
                }
            }
        }
    } else if (post.content.isNotBlank()) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)) {
            if (!isMasonry) {
                HorizontalDivider()
            }

            val textSize = if (isMasonry) {
                MaterialTheme.typography.bodyMedium.fontSize
            } else {
                MaterialTheme.typography.bodyLarge.fontSize
            }

            HashtagsMentionsTextView(
                text = post.content,
                mentions = post.mentions,
                navController = navController,
                textSize = textSize,
                openUrl = { url -> viewModel.openUrl(url) },
                modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
                emojis = post.emojis
            )

            if (!isMasonry) {
                HorizontalDivider()
            }
        }
    }
}

private fun List<MediaAttachment>.postMediaAspectRatio(): Float = minOfOrNull { attachment ->
    attachment.aspectRatio?.toFloat()?.takeIf { it.isFinite() && it > 0f }
        ?: if (attachment.type == "video") 16f / 9f else 1f
} ?: 1f

@Composable
private fun PostSensitiveOverlay(
    post: Post, viewModel: PostViewModel, isMasonry: Boolean, roundedCornerShape: RoundedCornerShape
) {
    Box(
        modifier = Modifier.fillMaxSize().zIndex(80f).clip(roundedCornerShape)
    ) {
        val blurHashBitmap = rememberBlurHashBitmap(post.mediaAttachments[0].blurHash)
        if (blurHashBitmap != null) {
            Image(
                blurHashBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }

        Column(
            Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val textStyle = if (isMasonry) {
                MaterialTheme.typography.bodySmall
            } else {
                MaterialTheme.typography.bodyMedium
            }
            Text(
                text = post.spoilerText.ifEmpty { "This post may contain sensitive content." },
                style = textStyle,
                textAlign = TextAlign.Center
            )
            Button(onClick = { viewModel.toggleShowPost() }) {
                Text(text = "Show post", style = textStyle)
            }
        }
    }
}

@Composable
private fun PostMediaContent(
    post: Post,
    viewModel: PostViewModel,
    pagerState: PagerState,
    postId: String,
    isMasonry: Boolean,
    roundedCornerShape: RoundedCornerShape,
    setZindex: (zIndex: Float) -> Unit,
    onLikeAnimation: () -> Unit,
    updatePost: (post: Post) -> Unit,
    fullQuality: Boolean,
    navController: AppNavigator
) {
    if (post.mediaAttachments.count() > 1) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState, pageSpacing = if (isMasonry) {
                    4.dp
                } else {
                    16.dp
                }, modifier = Modifier.fillMaxSize().zIndex(50f)
            ) { page ->
                Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
                    PostImage(
                        originalAttachment = post.mediaAttachments[page],
                        postId = postId,
                        setZindex = setZindex,
                        viewModel = viewModel,
                        like = onLikeAnimation,
                        updatePost = updatePost,
                        isMasonry = isMasonry,
                        roundedCornerShape = roundedCornerShape,
                        fullQuality = fullQuality,
                        navController = navController,
                        pinned = post.pinned
                    )
                }
            }

            Box(
                modifier = Modifier.align(Alignment.TopEnd).zIndex(51f)
                    .padding(top = 20.dp, end = 20.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                    .padding(vertical = 2.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1}/${post.mediaAttachments.count()}",
                    style = MaterialTheme.typography.labelMedium
                )
            }

        }

    } else if (post.mediaAttachments.isNotEmpty()) {
        Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
            PostImage(
                originalAttachment = post.mediaAttachments[0],
                postId = postId,
                setZindex = setZindex,
                viewModel = viewModel,
                like = onLikeAnimation,
                updatePost = updatePost,
                isMasonry = isMasonry,
                roundedCornerShape = roundedCornerShape,
                fullQuality = fullQuality,
                navController = navController,
                pinned = post.pinned
            )
        }
    }
}

@Composable
private fun PostActionBar(
    post: Post,
    viewModel: PostViewModel,
    postId: String,
    heartScale: Float,
    boostRotation: Float,
    pagerState: PagerState,
    animateHeart: () -> Unit,
    animateBoost: () -> Unit,
    onCommentsClick: () -> Unit,
    onLikesClick: () -> Unit,
    navController: AppNavigator,
    updatePost: (post: Post) -> Unit,
    hideMetadataPref: Boolean
) {
    Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Like button with count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(percent = 50)).clickable {
                        if (post.favourited) {
                            viewModel.unlikePost(postId, updatePost)
                        } else {
                            animateHeart()
                            viewModel.likePost(postId, updatePost)
                        }
                    }.padding(horizontal = 6.dp).height(32.dp),
                ) {
                    if (post.favourited) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.heart_filled),
                            modifier = Modifier.size(24.dp).scale(heartScale),
                            contentDescription = "unlike post",
                            tint = HeartRedColor
                        )
                    } else {
                        Icon(
                            imageVector = vectorResource(Res.drawable.heart),
                            modifier = Modifier.size(24.dp),
                            contentDescription = "like post"
                        )
                    }
                    if (post.favouritesCount > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = post.favouritesCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }

                }

                if (!post.commentsDisabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clip(RoundedCornerShape(percent = 50))
                            .clickable(onClick = onCommentsClick).padding(horizontal = 6.dp)
                            .height(32.dp)
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.chatbubble),
                            modifier = Modifier.size(24.dp),
                            contentDescription = "open comments"
                        )
                        if (post.replyCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = post.replyCount.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }

                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(percent = 50)).clickable {
                        animateBoost()
                        if (post.reblogged) {
                            viewModel.unreblogPost(postId, updatePost)
                        } else {
                            viewModel.reblogPost(postId, updatePost)
                        }
                    }.padding(horizontal = 6.dp).height(32.dp)
                ) {
                    Icon(
                        imageVector = if (post.reblogged) {
                            vectorResource(Res.drawable.repost_strong)
                        } else {
                            vectorResource(Res.drawable.repost)
                        }, contentDescription = "reblog", tint = if (post.reblogged) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }, modifier = Modifier.rotate(boostRotation).size(24.dp)
                    )
                    if (post.reblogCount > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = post.reblogCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Bookmark button
                if (post.bookmarked) {
                    IconButton(onClick = { viewModel.unBookmarkPost(postId, updatePost) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.bookmark_filled),
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = "unbookmark post"
                        )
                    }
                } else {
                    IconButton(onClick = { viewModel.bookmarkPost(postId, updatePost) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.bookmark),
                            tint = MaterialTheme.colorScheme.onSurface,
                            contentDescription = "bookmark post"
                        )
                    }
                }
            }
        }

        if (viewModel.capabilities.value.post.showLikedBy) {
            // "Liked by" row
            PostLikedByRow(
                post = post, navController = navController, onLikesClick = onLikesClick
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Post content text (when media is present)
        if (post.mediaAttachments.isNotEmpty() && post.content.isNotBlank()) {
            HashtagsMentionsTextView(
                text = post.content,
                mentions = post.mentions,
                navController = navController,
                openUrl = { url -> viewModel.openUrl(url) },
                maximumLines = 4,
                emojis = post.emojis
            )
        }

        val currentAttachment = post.mediaAttachments.getOrNull(pagerState.currentPage)
        val attachmentLocation = currentAttachment?.place
        val postLocation = post.place
        val displayLocation = attachmentLocation ?: postLocation


        val hasLicense =
            currentAttachment?.license?.let { it.name != null || it.code != null } == true
        val hasMetadata =
            viewModel.capabilities.value.post.showCameraMetadata && currentAttachment?.metadata != null
        val hasLocation = displayLocation?.let {
            !it.name.isNullOrBlank() || !it.country?.name.isNullOrBlank()
        } == true

        if (hasLocation || hasLicense || post.category != null || hasMetadata) {
            Spacer(Modifier.height(12.dp))
        }

        post.category?.let {
            MetadataItem(
                Res.drawable.tag,
                it.name,
                onClick = { navController.navigate(Destination.CategoryTimeline(it.name)) })
        }

        displayLocation?.let { loc ->
            val label = when {
                loc.name.isNullOrBlank() && loc.country?.name.isNullOrBlank() -> null
                loc.name.isNullOrBlank() -> loc.country?.name
                loc.country?.name.isNullOrBlank() -> loc.name
                else -> "${loc.name}, ${loc.country.name}"
            }

            if (label != null) {
                val locationId = loc.id
                val locationSlug = loc.slug

                val attachmentLat = currentAttachment?.metadata?.latitude
                val attachmentLon = currentAttachment?.metadata?.longitude
                val mapUrl = when {
                    attachmentLat != null && attachmentLon != null -> "https://www.openstreetmap.org/?mlat=$attachmentLat&mlon=$attachmentLon"

                    loc.latitude != null && loc.longitude != null -> "https://www.openstreetmap.org/?mlat=${loc.latitude}&mlon=${loc.longitude}"

                    else -> null
                }

                val onClick: (() -> Unit)? = when {
                    !locationSlug.isNullOrBlank() -> ({
                        navController.navigate(
                            Destination.Place(locationId, locationSlug)
                        )
                    })

                    mapUrl != null -> ({ viewModel.openUrl(mapUrl) })

                    else -> null
                }

                MetadataItem(
                    Res.drawable.location, label, onClick = onClick
                )
            }
        }

        if (viewModel.capabilities.value.post.showCameraMetadata && !hideMetadataPref) {
            currentAttachment?.metadata?.let { metadata ->

                listOfNotNull(metadata.make, metadata.model).takeIf { it.isNotEmpty() }
                    ?.joinToString(" ")?.let { cameraName ->
                        MetadataItem(
                            icon = Res.drawable.camera,
                            value = cameraName,
                            onClick = { navController.navigate(Destination.CameraTimeline(cameraName)) })
                    }


                metadata.lens?.let {
                    MetadataItem(
                        icon = Res.drawable.lens, value = it, onClick = {
                            navController.navigate(Destination.LensTimeline(it))
                        })
                }
                listOfNotNull(
                    metadata.focalLength?.let { "${it}mm" },
                    metadata.fNumber,
                    metadata.exposureTime?.let { "${it}s" },
                    metadata.photographicSensitivity?.let { "ISO ${it}" }).takeIf { it.isNotEmpty() }
                    ?.let { MetadataItem(Res.drawable.exposure, it.joinToString("   ")) }
                //metadata.focalLenIn35mmFilm?.let { MetadataItem(Res.drawable.trash, it) }
                metadata.flash?.let { MetadataItem(Res.drawable.flash, it) }
                metadata.software?.let { MetadataItem(Res.drawable.software, it) }

                metadata.film?.let {
                    MetadataItem(
                        icon = Res.drawable.film,
                        value = it,
                        onClick = { navController.navigate(Destination.FilmTimeline(it)) })
                }
                metadata.chemistry?.let { MetadataItem(Res.drawable.chemistry, it) }
                metadata.scanner?.let { MetadataItem(Res.drawable.scan, it) }

                metadata.createDate?.let { date ->
                    formatLocalized(date).takeIf { it.isNotBlank() }?.let { formattedDate ->
                        MetadataItem(Res.drawable.datetime, formattedDate)
                    }
                }
            }
        }

        post.mediaAttachments.getOrNull(pagerState.currentPage)?.license?.let { license ->
            val label = when {
                license.name.isNullOrBlank() && license.code.isNullOrEmpty() -> null
                license.name.isNullOrBlank() -> license.code
                license.code.isNullOrBlank() -> license.name
                else -> "${license.name} (${license.code})"
            }
            if (label != null) {
                MetadataItem(
                    Res.drawable.license,
                    label,
                    onClick = license.url?.let { url -> { viewModel.openUrl(url) } })
            }
        }
        if (!hideMetadataPref) {
            post.application?.let {
                MetadataItem(Res.drawable.browser, "Posted via $it")
            }
        }
    }
}

@Composable
private fun MetadataItem(
    icon: DrawableResource, value: String, onClick: (() -> Unit)? = null
) {
    val isClickable = onClick != null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp).then(
            if (isClickable) {
            Modifier.clickable { onClick() }
        } else Modifier)) {
        Icon(
            imageVector = vectorResource(icon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )

        Spacer(Modifier.width(8.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (isClickable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isClickable) TextDecoration.Underline else TextDecoration.None
        )
    }
}

@Composable
private fun PostLikedByRow(
    post: Post, navController: AppNavigator, onLikesClick: () -> Unit
) {
    if (post.likedBy?.username?.isNotBlank() != true || post.likedBy.id.isNullOrBlank()) return

    Row {
        Text(text = stringResource(Res.string.liked_by) + " ", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = post.likedBy.username,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable {
                navController.navigate(Destination.Profile(post.likedBy.id, post.likedBy.username))
            })
        if (post.favouritesCount > 1) {
            Text(text = " ${stringResource(Res.string.and)} ", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${post.favouritesCount - 1} ${stringResource(Res.string.others)}",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickable(onClick = onLikesClick)
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostBottomSheet(
    activeSheet: BottomSheetType,
    post: Post,
    viewModel: PostViewModel,
    pagerState: PagerState,
    navController: AppNavigator,
    onDismiss: () -> Unit,
    updatePost: (post: Post) -> Unit
) {
    if (activeSheet == BottomSheetType.None) return

    val skipPartiallyExpanded = activeSheet != BottomSheetType.Comments
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = if (skipPartiallyExpanded) {
            setOf(SheetValue.Hidden, SheetValue.Expanded)
        } else {
            setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
        }
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, contentWindowInsets = {
        if (activeSheet == BottomSheetType.Comments) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.navigationBars
        }
    }) {
        when (activeSheet) {
            BottomSheetType.Comments -> CommentsBottomSheet(
                post, navController, viewModel, sheetState
            )

            BottomSheetType.Menu -> {
                val isMyPost =
                    viewModel.myAccountId != null && post.account.id == viewModel.myAccountId
                ShareBottomSheet(
                    post.url,
                    isMyPost,
                    viewModel,
                    post,
                    pagerState.currentPage,
                    navController,
                    onDismiss,
                    updatePost
                )
            }

            BottomSheetType.Likes -> LikesBottomSheet(
                likedByState = viewModel.likedByState,
                onAccountClick = { account ->
                    navController.navigate(Destination.Profile(account.id, account.acct))
                }
            )
            BottomSheetType.None -> {}
        }
    }
}

@Composable
private fun PostDeleteDialog(viewModel: PostViewModel) {
    val postIdToDelete = viewModel.deleteDialog ?: return

    AlertDialog(
        icon = {
        Icon(
            imageVector = vectorResource(Res.drawable.trash), contentDescription = null
        )
    },
        title = { Text(text = stringResource(Res.string.delete_post)) },
        text = { Text(text = stringResource(Res.string.this_action_cannot_be_undone)) },
        onDismissRequest = { viewModel.deleteDialog = null },
        confirmButton = {
            TextButton(onClick = { viewModel.deletePost(postIdToDelete) }) {
                Text(stringResource(Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.deleteDialog = null }) {
                Text(stringResource(Res.string.cancel))
            }
        })
}

// --- Post Image and Media Components ---

@Composable
fun PostImage(
    originalAttachment: MediaAttachment,
    postId: String,
    setZindex: (zIndex: Float) -> Unit,
    viewModel: PostViewModel,
    like: () -> Unit,
    updatePost: (post: Post) -> Unit,
    isMasonry: Boolean,
    roundedCornerShape: RoundedCornerShape,
    fullQuality: Boolean,
    navController: AppNavigator,
    pinned: Boolean
) {
    val likeHearts = remember { LikeHeartsState() }
    var isSilentClip by rememberSaveable(originalAttachment.url) { mutableStateOf(false) }
    val mediaAttachment = originalAttachment.asGifIf(isSilentClip)
    var imageLoaded by remember(mediaAttachment) { mutableStateOf(false) }
    var showMediaDialog by remember { mutableStateOf<MediaAttachment?>(null) }
    var altText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxSize().zIndex(80f).clip(roundedCornerShape)
    ) {
        val blurHashBitmap = rememberBlurHashBitmap(mediaAttachment.blurHash)

        if (!imageLoaded && blurHashBitmap != null) {
            Image(
                blurHashBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }

        val zoomState = rememberZoomState()
        var loadOriginalSize by remember(mediaAttachment) { mutableStateOf(false) }
        if (mediaAttachment.type != "video") {
            LaunchedEffect(mediaAttachment, zoomState) {
                snapshotFlow { zoomState.scale > 1f }.first { it }
                loadOriginalSize = true
            }
        }
        val showAltTextIcon = remember { mutableStateOf(true) }

        if (zoomState.scale != 1f) {
            setZindex(100f)
            showAltTextIcon.value = false
        } else {
            setZindex(1f)
            showAltTextIcon.value = true
        }

        Box(
            modifier = Modifier.fillMaxSize().zIndex(2f).snapBackZoomable(zoomState)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = if (viewModel.isDoubleTapEnabled) {
                        { tapPosition ->
                            likeHearts.add(tapPosition)
                            CoroutineScope(Dispatchers.Default).launch {
                                viewModel.likePost(postId, updatePost)
                                like()
                            }
                        }
                    } else null, onTap = {
                        if (isMasonry) {
                            navController.navigate(Destination.Post(postId))
                        } else {
                            if (mediaAttachment.type != "video") {
                                showMediaDialog = mediaAttachment
                            }
                        }
                    })
                }) {
            if (mediaAttachment.isGif) {
                GifAttachment(
                    mediaAttachment,
                    onSizeKnown = {
                        zoomState.setContentSize(it)
                        imageLoaded = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (mediaAttachment.type != "video") {
                ImageWrapper(
                    mediaAttachment,
                    fullQuality,
                    { zoomState.setContentSize(it.painter.intrinsicSize) },
                    { imageLoaded = true },
                    loadOriginalSize = loadOriginalSize,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VideoAttachment(
                    mediaAttachment,
                    viewModel,
                    { imageLoaded = true },
                    isMasonry,
                    onSilentClipDetected = { isSilentClip = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (mediaAttachment.description?.isNotBlank() == true && showAltTextIcon.value && !viewModel.isAltTextButtonHidden && !isMasonry) {
            Box(
                modifier = Modifier.align(Alignment.BottomStart).zIndex(3f).padding(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                    .clickable { altText = mediaAttachment.description }.padding(10.dp)
            ) {
                Icon(
                    vectorResource(Res.drawable.document_text),
                    contentDescription = null,
                    Modifier.size(22.dp)
                )
            }
        }

        if (pinned) {
            Box(
                modifier = Modifier.padding(8.dp).align(Alignment.TopStart).background(
                    MaterialTheme.colorScheme.surfaceContainer.copy(0.8f), RoundedCornerShape(8.dp)
                ).size(28.dp).zIndex(3f), contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.pin),
                    tint = Color.White,
                    contentDescription = "Pinned post",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LikeHearts(likeHearts, Modifier.matchParentSize().zIndex(100f))

        if (altText.isNotBlank()) {
            AlertDialog(
                title = { Text(text = stringResource(Res.string.media_description)) },
                text = { Text(text = altText) },
                onDismissRequest = { altText = "" },
                confirmButton = {
                    TextButton(onClick = { altText = "" }) {
                        Text(stringResource(Res.string.ok))
                    }
                })
        }
    }

    showMediaDialog?.let {
        MediaDialog(it, closeDialog = { showMediaDialog = null }, postViewModel = viewModel)
    }
}

@Composable
private fun ImageWrapper(
    mediaAttachment: MediaAttachment,
    fullQuality: Boolean,
    setContentSize: (painter: AsyncImagePainter.State.Success) -> Unit,
    onSuccess: () -> Unit,
    fillSizePopup: Boolean = false,
    loadOriginalSize: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val context = LocalPlatformContext.current
    var lastLoadedPainter by remember(mediaAttachment) { mutableStateOf<Painter?>(null) }
    val originalSize = fillSizePopup || loadOriginalSize
    val imageUrl = if (fullQuality || originalSize) {
        mediaAttachment.url
    } else {
        mediaAttachment.previewUrl ?: mediaAttachment.url
    }
    val imageRequest = remember(context, imageUrl, originalSize) {
        ImageRequest.Builder(context).data(imageUrl).apply {
            if (originalSize) {
                size(Size.ORIGINAL)
                precision(Precision.EXACT)
            }
        }.build()
    }

    AsyncImage(
        model = imageRequest,
        placeholder = lastLoadedPainter,
        error = lastLoadedPainter,
        contentDescription = null,
        modifier = if (fillSizePopup) {
            modifier.fillMaxSize()
        } else {
            modifier
        },
        contentScale = if (fillSizePopup) {
            ContentScale.Fit
        } else {
            ContentScale.FillWidth
        },
        onSuccess = { state ->
            lastLoadedPainter = state.painter
            setContentSize(state)
            onSuccess()
        })
}

@Composable
fun MediaDialog(
    originalAttachment: MediaAttachment, closeDialog: () -> Unit, postViewModel: PostViewModel
) {
    val zoomState = rememberZoomState()

    var isSilentClip by rememberSaveable(originalAttachment.url) { mutableStateOf(false) }
    val mediaAttachment = originalAttachment.asGifIf(isSilentClip)
    var isLoading by remember { mutableStateOf(true) }
    Dialog(
        onDismissRequest = closeDialog,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f))
                .clickable { closeDialog() }, contentAlignment = Alignment.Center
        ) {
            LoadingComposable(isLoading)
            Box(modifier = Modifier.zIndex(2f).zoomable(zoomState)) {
                if (mediaAttachment.isGif) {
                    GifAttachment(
                        mediaAttachment,
                        onSizeKnown = {
                            zoomState.setContentSize(it)
                            isLoading = false
                        }
                    )
                } else if (mediaAttachment.type != "video") {
                    ImageWrapper(
                        mediaAttachment,
                        true,
                        { zoomState.setContentSize(it.painter.intrinsicSize) },
                        { isLoading = false },
                        fillSizePopup = true
                    )
                } else {
                    VideoAttachment(
                        mediaAttachment, postViewModel, { isLoading = false }, isMasonry = false,
                        onSilentClipDetected = { isSilentClip = true }
                    )
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(20.dp).zIndex(2f)) {
                IconButton(onClick = closeDialog) {
                    Icon(
                        vectorResource(Res.drawable.close),
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        }
    }
}

/** Servers don't tell each other about converted GIFs, so some are only recognized by their content. */
private fun MediaAttachment.asGifIf(isSilentClip: Boolean) =
    if (isSilentClip) copy(type = MediaAttachment.TYPE_GIFV) else this

@Composable
private fun VideoAttachment(
    attachment: MediaAttachment,
    viewModel: PostViewModel,
    onReady: () -> Unit,
    isMasonry: Boolean,
    onSilentClipDetected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VideoPlayerContent(
        id = attachment.id,
        url = attachment.url,
        aspectRatio = attachment.aspectRatio?.toFloat(),
        volumeOn = viewModel.volume,
        onToggleVolume = { viewModel.toggleVolume(!viewModel.volume) },
        autoplay = viewModel.isAutoplayVideos,
        onReady = onReady,
        allowFullscreenOnClick = !isMasonry,
        // It may be a real video, which must not start by itself if autoplay is turned off
        onSilentClipDetected = onSilentClipDetected.takeIf { viewModel.isAutoplayVideos },
        modifier = modifier,
    )
}