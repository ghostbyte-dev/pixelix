package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.Instance
import com.daniebeler.pfpixelix.domain.model.Post
import com.daniebeler.pfpixelix.domain.service.general.ReplyChildrenState
import com.daniebeler.pfpixelix.domain.service.general.ReplyNode
import com.daniebeler.pfpixelix.ui.composables.hashtagMentionText.HashtagsMentionsTextView
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposable
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.MaxLengthTextField
import com.daniebeler.pfpixelix.ui.composables.widgets.SuggestionsBar
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.timeAgo
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.cancel
import pixelix.app.generated.resources.character_count
import pixelix.app.generated.resources.delete
import pixelix.app.generated.resources.delete_reply
import pixelix.app.generated.resources.edit
import pixelix.app.generated.resources.heart
import pixelix.app.generated.resources.heart_filled
import pixelix.app.generated.resources.no_comments_yet
import pixelix.app.generated.resources.reply
import pixelix.app.generated.resources.send
import pixelix.app.generated.resources.this_action_cannot_be_undone
import pixelix.app.generated.resources.trash
import pixelix.app.generated.resources.view_more_replies
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    navController: AppNavigator,
    viewModel: PostViewModel,
    sheetState: SheetState? = null
) {
    val suggestionsState by viewModel.hashtagMentionsSuggestionsManager.suggestionsState.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val density = LocalDensity.current
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var footerHeightPx by remember { mutableIntStateOf(0) }

    val sheetOffsetPx by remember(sheetState) {
        derivedStateOf {
            if (sheetState != null) {
                runCatching { sheetState.requireOffset() }.getOrDefault(0f)
            } else {
                0f
            }
        }
    }

    val clampedOffsetPx: () -> Int = {
        val maxOffset = (containerHeightPx - footerHeightPx).coerceAtLeast(0)
        sheetOffsetPx.roundToInt().coerceIn(0, maxOffset)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .onSizeChanged { containerHeightPx = it.height }
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            items(viewModel.repliesState.replies, key = {
                it.post.id
            }) { node ->
                ReplyElement(
                    reply = node,
                    navController = navController,
                    deleteReply = { viewModel.deleteReply(node.post.id) },
                    myAccountId = viewModel.myAccountId,
                    openUrl = { url -> viewModel.openUrl(url) },
                    instance = viewModel.instance,
                    viewModel = viewModel
                )
            }

            if (viewModel.repliesState.isLoading) {
                item {
                    LoadingComposable()
                }
            }

            if (!viewModel.repliesState.isLoading && viewModel.repliesState.error.isBlank() && viewModel.repliesState.replies.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 32.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(text = stringResource(Res.string.no_comments_yet))
                    }
                }
            }

            if (!viewModel.repliesState.isLoading && viewModel.repliesState.error.isNotBlank() && viewModel.repliesState.replies.isEmpty()) {
                item {
                    ErrorComposable(viewModel.repliesState.error)
                }
            }

            item {
                val sheetOffsetDp = with(density) { clampedOffsetPx().toDp() }
                Spacer(modifier = Modifier.height(12.dp + sheetOffsetDp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { footerHeightPx = it.height }
                .offset { IntOffset(0, -clampedOffsetPx()) }
        ) {

            Surface(
                color = BottomSheetDefaults.ContainerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        OutlinedTextField(
                            value = viewModel.replyText,
                            onValueChange = { viewModel.updateReplyText(it) },
                            placeholder = { Text(stringResource(Res.string.reply)) },
                            singleLine = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 200.dp)
                                .onFocusChanged { focusState ->
                                    viewModel.hashtagMentionsSuggestionsManager.onFocusChanged(
                                        focusState.isFocused
                                    )
                                },
                            shape = CircleShape,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Default
                            ),
                        )

                        Spacer(Modifier.width(12.dp))

                        val maxCharacters = viewModel.instance?.configuration?.statusConfig?.maxCharacters ?: Int.MAX_VALUE

                        if (viewModel.ownReplyState.isLoading) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                LoadingComposable(
                                    size = 48.dp, color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (!viewModel.ownReplyState.isLoading) {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()

                                        viewModel.createReply(post.id, viewModel.replyText.text)
                                        viewModel.replyText = TextFieldValue()
                                    }
                                },
                                enabled = viewModel.replyText.text.isNotBlank() && viewModel.replyText.text.length <= maxCharacters,
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(56.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.send),
                                    contentDescription = "submit",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    val maxCharacters = viewModel.instance?.configuration?.statusConfig?.maxCharacters
                    val maxCharsLimit = maxCharacters ?: 500
                    val threshold = if (maxCharacters != null) maxCharacters - 30 else 470
                    if (viewModel.replyText.text.length > threshold) {
                        Text(
                            text = stringResource(
                                Res.string.character_count, viewModel.replyText.text.length, maxCharsLimit
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (viewModel.replyText.text.length > maxCharsLimit) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                top = 4.dp, start = 4.dp, bottom = 4.dp
                            )
                        )
                    }

                    Spacer(
                        Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
                    )
                }
            }
            if (viewModel.hashtagMentionsSuggestionsManager.suggestionsOpen) {
                SuggestionsBar(
                    state = suggestionsState,
                    bottomBarPadding = false,
                    onSelected = { selected ->
                        viewModel.replyText =
                            viewModel.hashtagMentionsSuggestionsManager.selectSuggestion(
                                selected, viewModel.replyText
                            )
                    }
                )
            }

        }
    }
}


/** Vertical line in the start indentation, spanning all nested replies of a reply. */
private fun Modifier.threadLine(color: Color): Modifier = drawBehind {
    val offset = 8.dp.toPx()
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - offset else offset
    val strokeWidth = 1.dp.toPx()
    drawLine(
        color = color,
        start = Offset(x, strokeWidth / 2),
        end = Offset(x, size.height - strokeWidth / 2),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

@Composable
private fun ReplyElement(
    reply: ReplyNode,
    navController: AppNavigator,
    deleteReply: () -> Unit,
    myAccountId: String?,
    openUrl: (url: String) -> Unit,
    viewModel: PostViewModel,
    instance: Instance?,
    isNested: Boolean = false
) {
    val avatarSize = if (isNested) 28.dp else 36.dp
    // Aligns everything below the header with the reply text
    val contentIndent = avatarSize + 12.dp

    var timeAgo: String by remember { mutableStateOf("") }
    var replyCount: Int by remember { mutableIntStateOf(reply.post.replyCount) }
    val openAddReplyDialog = remember { mutableStateOf(false) }
    val showDeleteReplyDialog = remember {
        mutableStateOf(false)
    }

    LaunchedEffect(reply.post.createdAt) {
        timeAgo = timeAgo(reply.post.createdAt)
    }
    // Deleting is only offered for own replies.
    val onLongClick: (() -> Unit)? = if (reply.post.account.id == myAccountId) {
        { showDeleteReplyDialog.value = true }
    } else null

    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        // Centers the heart on this reply only, excluding its nested replies.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().then(
                        if (onLongClick != null) {
                            Modifier.combinedClickable(
                                interactionSource = null,
                                indication = null,
                                onLongClickLabel = stringResource(Res.string.delete_reply),
                                onLongClick = onLongClick,
                                onClick = {}
                            )
                        } else Modifier
                    )
                ) {
                    AsyncImage(
                        model = reply.post.account.avatar,
                        contentDescription = "",
                        modifier = Modifier.height(avatarSize).width(avatarSize).clip(CircleShape).clickable {
                            navController.navigate(
                                Destination.Profile(
                                    reply.post.account.id,
                                    reply.post.account.username
                                )
                            )
                        })

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row {
                            Text(
                                text = reply.post.account.acct,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false).clickable {
                                    navController.navigate(
                                        Destination.Profile(
                                            reply.post.account.id,
                                            reply.post.account.username
                                        )
                                    )
                                })

                            Text(
                                text = " • $timeAgo",
                                style = MaterialTheme.typography.bodySmall,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1
                            )
                        }

                        if (reply.post.content.isNotBlank()) {
                            HashtagsMentionsTextView(
                                text = reply.post.content,
                                mentions = reply.post.mentions,
                                emojis = reply.post.emojis,
                                navController = navController,
                                openUrl = { url -> openUrl(url) },
                                // Text selection would swallow the long press
                                selectable = onLongClick == null
                            )
                        }

                        ReplyMedia(
                            reply = reply.post,
                            viewModel = viewModel,
                            modifier = Modifier.padding(top = 8.dp),
                            onLongClick = onLongClick
                        )
                    }
                }

                Row(Modifier.padding(start = contentIndent)) {
                    TextButton(onClick = { openAddReplyDialog.value = true }) {
                        Text(
                            text = stringResource(Res.string.reply),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            IconButton(onClick = {
                if (reply.post.favourited) {
                    viewModel.unlikeReply(reply.post.id)
                } else {
                    viewModel.likeReply(reply.post.id)
                }
            }) {
                if (reply.post.favourited) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.heart_filled),
                        contentDescription = "unlike reply",
                        tint = HeartRedColor
                    )
                } else {
                    Icon(
                        imageVector = vectorResource(Res.drawable.heart),
                        contentDescription = "like reply"
                    )
                }
            }
        }

        if (reply.childrenState is ReplyChildrenState.NotLoaded && replyCount > 0) {
            Box(modifier = Modifier.padding(start = contentIndent)) {
                // Shorter than the default button to sit closer to the reply button above
                TextButton(
                    onClick = { viewModel.loadReplies(reply.post.id) },
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(
                        text = pluralStringResource(
                            Res.plurals.view_more_replies, replyCount, replyCount
                        ), style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        if (reply.childrenState is ReplyChildrenState.Loading) {
            Box(modifier = Modifier.padding(start = contentIndent)) {
                LoadingComposable(Modifier.fillMaxWidth().padding(vertical = 50.dp))
            }
        } else if (reply.childrenState is ReplyChildrenState.Error) {
            Box(modifier = Modifier.padding(start = contentIndent)) {
                ErrorComposable(
                    reply.childrenState.message,
                    Modifier.fillMaxWidth().padding(vertical = 50.dp)
                )
            }
        } else if (reply.childrenState is ReplyChildrenState.Loaded && reply.childrenState.nodes.isNotEmpty()) {
            Box(
                Modifier
                    .threadLine(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    .padding(20.dp, 0.dp, 0.dp, 0.dp)
            ) {
                val childrenState = reply.childrenState
                Column {
                    childrenState.nodes.forEach {
                        ReplyElement(
                            reply = it, navController = navController, deleteReply = {
                                viewModel.deleteReply(it.post.id)
                                replyCount--
                            }, myAccountId = myAccountId, openUrl = openUrl, instance = viewModel.instance,
                            viewModel = viewModel,
                            isNested = true
                        )
                    }
                }
            }
        }
    }

    if (openAddReplyDialog.value) {
        AddReplyDialog(onDismissRequest = { openAddReplyDialog.value = false }, onConfirmation = {
            openAddReplyDialog.value = false
            replyCount++
            viewModel.createReply(reply.post.id, it)
        }, instance = instance, viewModel = viewModel)
    }

    if (showDeleteReplyDialog.value) {
        AlertDialog(icon = {
            Icon(
                imageVector = vectorResource(Res.drawable.trash),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        }, title = {
            Text(text = stringResource(Res.string.delete_reply))
        }, text = {
            Text(text = stringResource(Res.string.this_action_cannot_be_undone))
        }, onDismissRequest = {
            showDeleteReplyDialog.value = false
        }, confirmButton = {
            TextButton(onClick = {
                deleteReply()
                showDeleteReplyDialog.value = false
            }) {
                Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
            }
        }, dismissButton = {
            TextButton(onClick = {
                showDeleteReplyDialog.value = false
            }) {
                Text(stringResource(Res.string.cancel))
            }
        })
    }
}

@Composable
fun AddReplyDialog(
    onDismissRequest: () -> Unit,
    onConfirmation: (replyText: String) -> Unit,
    instance: Instance?,
    viewModel: PostViewModel
) {
    val suggestionsState by viewModel.hashtagMentionsSuggestionsManager.suggestionsState.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onDismissRequest, properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .imePadding()
        ) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    .widthIn(max = 400.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(vectorResource(Res.drawable.edit), contentDescription = null)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.reply),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    MaxLengthTextField(
                        value = viewModel.replyText,
                        onValueChange = { viewModel.updateReplyText(it) },
                        textFieldModifier = Modifier.fillMaxWidth().onFocusChanged { focusState ->
                            viewModel.hashtagMentionsSuggestionsManager.onFocusChanged(focusState.isFocused)
                        },
                        label = Res.string.reply,
                        maxLength = instance?.configuration?.statusConfig?.maxCharacters,
                        submit = { text ->
                            onConfirmation(
                                text
                            )
                            viewModel.replyText = TextFieldValue()
                        },
                        colors = TextFieldDefaults.colors(
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer

                        ),
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
                        TextButton(
                            onClick = {
                                onConfirmation(viewModel.replyText.text)
                                viewModel.replyText = TextFieldValue()
                            },
                            enabled = (instance?.configuration?.statusConfig?.maxCharacters
                                ?: Int.MAX_VALUE) > viewModel.replyText.text.length
                        ) { Text(stringResource(Res.string.send)) }
                    }
                }
            }

            if (viewModel.hashtagMentionsSuggestionsManager.suggestionsOpen) {
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    SuggestionsBar(
                        state = suggestionsState,
                        bottomBarPadding = false,
                        onSelected = { selected ->
                            viewModel.replyText =
                                viewModel.hashtagMentionsSuggestionsManager.selectSuggestion(
                                    selected, viewModel.replyText
                                )
                        })
                }
            }
        }
    }
}