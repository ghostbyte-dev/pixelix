package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.LocalSnackbarPresenter
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.domain.service.platform.PlatformFeatures
import com.daniebeler.pfpixelix.ui.composables.MaxWidthTopBar
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposable
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposableDialog
import com.daniebeler.pfpixelix.ui.composables.post.LikesBottomSheet
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.CustomPullToRefreshBox
import com.daniebeler.pfpixelix.ui.composables.widgets.InfiniteListHandler
import com.daniebeler.pfpixelix.ui.composables.widgets.SuggestionsBar
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.formatLocalizedOnlyDate
import com.daniebeler.pfpixelix.utils.receiveImages
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.arrow_left
import pixelix.app.generated.resources.beginning_of_chat_note
import pixelix.app.generated.resources.character_count
import pixelix.app.generated.resources.conversation_hidden
import pixelix.app.generated.resources.conversation_muted
import pixelix.app.generated.resources.conversation_unhidden
import pixelix.app.generated.resources.conversation_unmuted
import pixelix.app.generated.resources.default_avatar
import pixelix.app.generated.resources.group_details
import pixelix.app.generated.resources.hide_conversation
import pixelix.app.generated.resources.members
import pixelix.app.generated.resources.menu_two
import pixelix.app.generated.resources.message
import pixelix.app.generated.resources.mute_conversation
import pixelix.app.generated.resources.photo
import pixelix.app.generated.resources.select_from_gallery
import pixelix.app.generated.resources.send
import pixelix.app.generated.resources.unhide_conversation
import pixelix.app.generated.resources.unmute_conversation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatComposable(
    navController: AppNavigator,
    conversationId: String? = null,
    accountId: String? = null,
    viewModel: ChatViewModel = metroViewModel(key = "chat-${conversationId.orEmpty()}-${accountId.orEmpty()}")
) {
    val suggestionsState by viewModel.hashtagMentionsSuggestionsManager.suggestionsState.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsState()
    val groupBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val likesBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var showGroupDetailsBottomSheet by remember { mutableStateOf(false) }
    val snackbarPresenter = LocalSnackbarPresenter.current
    val conversationHiddenMessage = stringResource(Res.string.conversation_hidden)
    val conversationUnhiddenMessage = stringResource(Res.string.conversation_unhidden)
    val conversationMutedMessage = stringResource(Res.string.conversation_muted)
    val conversationUnmutedMessage = stringResource(Res.string.conversation_unmuted)
    val lazyListState = rememberLazyListState()
    LaunchedEffect(conversationId, accountId) {
        viewModel.initializeChat(conversationId = conversationId, accountId = accountId)
    }

    val imagePicker = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Single,
        onError = { error ->
            viewModel.newMessageState = NewMessageState(error = error.message.orEmpty())
        },
        onResult = { image -> image?.let { viewModel.selectImage(it) } }
    )

    LaunchedEffect(viewModel.newMessageState) {
        if (viewModel.newMessageState.message != null) {
            lazyListState.animateScrollToItem(0)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navigationBarPadding =
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Box(
            modifier = Modifier.padding(top = TopAppBarDefaults.TopAppBarExpandedHeight + statusBarPadding - 24.dp)
                .fillMaxSize()
        ) {
            CustomPullToRefreshBox(
                isRefreshing = viewModel.chatState.isRefreshing,
                onRefresh = { viewModel.refresh(conversationId = conversationId, accountId = accountId) },
                enabled = PlatformFeatures.supportsPullToRefresh,
                modifier = Modifier.imePadding()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .padding(bottom = navigationBarPadding)
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            reverseLayout = true,
                            verticalArrangement = Arrangement.Top,
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 24.dp),
                            content = {
                                if (viewModel.chatState.hasLoadedMessages && viewModel.chatState.chat != null) {
                                    val chat = viewModel.chatState.chat!!
                                    val messages = chat.messages
                                    val otherAccounts = chat.accounts
                                        .filter { it.id != viewModel.currentAccountId }
                                        .ifEmpty { chat.accounts }
                                    val isGroupChat = otherAccounts.size > 1

                                    if (messages.isNotEmpty()) {
                                        itemsIndexed(messages, key = { _, it ->
                                            it.id
                                        }) { index, message ->
                                            val senderId = message.senderId ?: ""
                                            val prevMessage = messages.getOrNull(index + 1)
                                            val nextMessage = messages.getOrNull(index - 1)

                                            val showDateHeader = prevMessage == null ||
                                                !isSameDay(message.timestamp, prevMessage.timestamp)
                                            val nextShowDateHeader = nextMessage != null &&
                                                nextMessage.timestamp.isNotEmpty() &&
                                                !isSameDay(nextMessage.timestamp, message.timestamp)

                                            val hasPrevSameSender = prevMessage != null &&
                                                !showDateHeader &&
                                                isSameSender(message, prevMessage)
                                            val hasNextSameSender = nextMessage != null &&
                                                !nextShowDateHeader &&
                                                isSameSender(message, nextMessage)

                                            val senderAccount = chat.accounts.firstOrNull { it.id == senderId }
                                            val senderName = message.senderName?.takeIf { it.isNotBlank() }
                                                ?: senderAccount?.displayname?.takeIf { it.isNotBlank() }
                                                ?: senderAccount?.username
                                                ?: senderAccount?.acct
                                                ?: ""
                                            val senderAvatar = message.senderAvatar?.takeIf { it.isNotBlank() }
                                                ?: senderAccount?.avatar
                                                ?: ""

                                            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                                                if (showDateHeader && message.timestamp.isNotEmpty()) {
                                                    val dateHeader = getChatDateHeader(message.timestamp)
                                                    if (dateHeader.isNotEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(vertical = 12.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                                            ) {
                                                                Text(
                                                                    text = dateHeader,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                ChatElementComposable(
                                                    message = message,
                                                    isGroupChat = isGroupChat,
                                                    showSenderInfo = isGroupChat && !message.isAuthor && !hasPrevSameSender,
                                                    hasPrevSameSender = hasPrevSameSender,
                                                    hasNextSameSender = hasNextSameSender,
                                                    senderName = senderName,
                                                    senderAvatar = senderAvatar,
                                                    deleteMessage = { viewModel.deleteMessage(message.id) },
                                                    onToggleLike = {
                                                        viewModel.toggleLike(message, onError = { snackbarPresenter(it) })
                                                    },
                                                    openUrl = { url -> viewModel.openUrl(url) },
                                                    onLikesClick = { viewModel.showLikedBy(message) },
                                                    navController = navController
                                                )
                                            }
                                        }

                                        if (viewModel.chatState.isLoadingMore) {
                                            item {
                                                LoadingComposable()
                                            }
                                        }
                                    } else if (viewModel.chatState.error.isEmpty()) {
                                        item {
                                            Spacer(modifier = Modifier.height(56.dp))
                                            Box(
                                                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                                                    .clip(
                                                        RoundedCornerShape(8.dp)
                                                    ).background(MaterialTheme.colorScheme.primaryContainer)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.beginning_of_chat_note),
                                                    textAlign = TextAlign.Center,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            })

                        if (viewModel.chatState.isLoading && !viewModel.chatState.hasLoadedMessages && !viewModel.chatState.isRefreshing) {
                            LoadingComposable(modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .padding(bottom = if (viewModel.hashtagMentionsSuggestionsManager.suggestionsOpen && suggestionsState.suggestions.isNotEmpty()) 30.dp else 0.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        viewModel.selectedImage?.let { image ->
                            Box(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                                SelectedImagePreview(
                                    image = image,
                                    onRemove = { viewModel.removeSelectedImage() },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            OutlinedTextField(
                                state = viewModel.newMessage,
                                placeholder = { Text(stringResource(Res.string.message)) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { imagePicker.launch() },
                                        enabled = !viewModel.newMessageState.isLoading
                                    ) {
                                        Icon(
                                            imageVector = vectorResource(Res.drawable.photo),
                                            contentDescription = stringResource(Res.string.select_from_gallery)
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).heightIn(max = 200.dp).receiveImages(
                                    onImage = { viewModel.selectImage(it) },
                                    onError = { viewModel.attachmentError = it.message.orEmpty() }
                                ),
                                shape = CircleShape,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Default
                                ),
                            )

                            Spacer(Modifier.width(12.dp))
                            if (viewModel.newMessageState.isLoading) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.height(56.dp).width(56.dp)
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
                                        viewModel.sendMessage()
                                    },
                                    enabled = viewModel.canSendMessage,
                                    modifier = Modifier.height(56.dp).width(56.dp),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.send),
                                        contentDescription = "send",
                                        Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        if (viewModel.newMessage.text.length > 470) {
                            Text(
                                text = stringResource(
                                    Res.string.character_count, viewModel.newMessage.text.length, 500
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (viewModel.newMessage.text.length > 500) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    top = 4.dp, start = 4.dp, bottom = 4.dp
                                )
                            )
                        }
                    }
                    ErrorComposable(message = viewModel.chatState.error)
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
                                viewModel.selectSuggestion(selected)
                            })
                    }
                }
            }
        }
        ErrorComposableDialog(viewModel.newMessageState.error, {
            viewModel.newMessageState = NewMessageState()
        })
        ErrorComposableDialog(viewModel.attachmentError, { viewModel.attachmentError = "" })

        MaxWidthTopBar {
            TopAppBar(
                modifier = Modifier.clip(
                    RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                ), title = {
                    if (viewModel.chatState.chat != null) {
                        val chat = viewModel.chatState.chat!!
                        val otherAccounts = chat.accounts
                            .filter { it.id != viewModel.currentAccountId }
                            .ifEmpty { chat.accounts }

                        val namesText = if (otherAccounts.isNotEmpty()) {
                            otherAccounts.joinToString(", ") { account ->
                                account.displayname?.takeIf { it.isNotBlank() }
                                    ?: account.username.takeIf { it.isNotBlank() }
                                    ?: account.acct
                            }
                        } else {
                            chat.name
                        }

                        Row(
                            modifier = Modifier.clickable {
                                if (otherAccounts.size > 1) {
                                    showGroupDetailsBottomSheet = true
                                } else if (otherAccounts.size == 1) {
                                    val targetUser = otherAccounts.first()
                                    navController.navigate(
                                        Destination.Profile(
                                            targetUser.id,
                                            targetUser.username.ifEmpty { null }
                                        )
                                    )
                                } else if (otherAccounts.isEmpty()) {
                                    val targetUserId = viewModel.chatState.participantAccountId ?: accountId
                                    val targetUsername = chat.username.ifEmpty { null }
                                    if (targetUserId != null || targetUsername != null) {
                                        navController.navigate(
                                            Destination.Profile(
                                                targetUserId,
                                                targetUsername
                                            )
                                        )
                                    }
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (otherAccounts.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .height(46.dp)
                                        .width(46.dp)
                                ) {
                                    AsyncImage(
                                        model = otherAccounts[0].avatar,
                                        error = painterResource(Res.drawable.default_avatar),
                                        contentDescription = "",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .align(Alignment.TopStart)
                                            .clip(CircleShape)
                                    )
                                    AsyncImage(
                                        model = otherAccounts[1].avatar,
                                        error = painterResource(Res.drawable.default_avatar),
                                        contentDescription = "",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .align(Alignment.BottomEnd)
                                            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                                            .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                                            .clip(CircleShape)
                                    )
                                }
                            } else {
                                val singleAvatar = otherAccounts.firstOrNull()?.avatar ?: chat.avatar
                                AsyncImage(
                                    model = singleAvatar,
                                    error = painterResource(Res.drawable.default_avatar),
                                    contentDescription = "",
                                    modifier = Modifier.height(46.dp).width(46.dp).clip(CircleShape)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = namesText.ifEmpty { chat.name },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (otherAccounts.size > 1) {
                                    Text(
                                        text = "${otherAccounts.size} participants",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 1.17.em,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (chat.url.isNotEmpty()) {
                                    Text(
                                        text = chat.url.substringAfter("https://").substringBefore("/"),
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 1.17.em,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (chat.username.isNotEmpty()) {
                                    Text(
                                        text = "@${chat.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 1.17.em,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                }, navigationIcon = {
                    IconButton(onClick = {
                        navController.popBackStack()
                    }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.arrow_left),
                            contentDescription = ""
                        )
                    }
                }, actions = {
                    if (viewModel.chatState.conversationId != null) {
                        var showMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.menu_two),
                                    contentDescription = null
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                if (viewModel.chatState.isMuted || viewModel.chatState.chat?.muted == true) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.unmute_conversation)) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.unmuteConversation {
                                                snackbarPresenter(conversationUnmutedMessage)
                                            }
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.mute_conversation)) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.muteConversation {
                                                snackbarPresenter(conversationMutedMessage)
                                            }
                                        }
                                    )
                                }

                                if (capabilities.general.supportsDMRequests) {
                                    if (viewModel.chatState.isHidden) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(Res.string.unhide_conversation)) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.unhideConversation {
                                                    snackbarPresenter(conversationUnhiddenMessage)
                                                }
                                            }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(Res.string.hide_conversation)) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.hideConversation {
                                                    snackbarPresenter(conversationHiddenMessage)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }, colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }

        if (showGroupDetailsBottomSheet && viewModel.chatState.chat != null) {
            val chat = viewModel.chatState.chat!!
            val groupAccounts = chat.accounts

            ModalBottomSheet(
                onDismissRequest = {
                    showGroupDetailsBottomSheet = false
                },
                sheetState = groupBottomSheetState
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.group_details),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "${groupAccounts.size} ${stringResource(Res.string.members)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(groupAccounts, key = { _, account -> account.id }) { _, account ->
                            val isCurrentUser = account.id == viewModel.currentAccountId
                            val displayName = account.displayname?.takeIf { it.isNotBlank() }
                                ?: account.username.takeIf { it.isNotBlank() }
                                ?: account.acct

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showGroupDetailsBottomSheet = false
                                        navController.navigate(
                                            Destination.Profile(
                                                account.id,
                                                account.username.ifEmpty { null }
                                            )
                                        )
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = account.avatar,
                                    error = painterResource(Res.drawable.default_avatar),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCurrentUser) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "(You)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (account.username.isNotEmpty() || account.acct.isNotEmpty()) {
                                        Text(
                                            text = "@${account.acct.ifEmpty { account.username }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        viewModel.likedByState?.let { likedByState ->
            ModalBottomSheet(
                onDismissRequest = { viewModel.hideLikedBy() },
                sheetState = likesBottomSheetState
            ) {
                LikesBottomSheet(
                    likedByState = likedByState,
                    onAccountClick = { account ->
                        viewModel.hideLikedBy()
                        navController.navigate(Destination.Profile(account.id, account.acct))
                    }
                )
            }
        }

        InfiniteListHandler(lazyListState = lazyListState) {
            viewModel.getChatMessagesPaginated()
        }
    }
}

private fun getChatDateHeader(timestamp: String): String {
    if (timestamp.isEmpty()) return ""
    return try {
        val instant = kotlin.time.Instant.parse(timestamp)
        val timeZone = TimeZone.currentSystemDefault()
        val messageDate = instant.toLocalDateTime(timeZone).date
        val nowDate = kotlin.time.Clock.System.now().toLocalDateTime(timeZone).date
        val yesterdayDate = kotlinx.datetime.LocalDate.fromEpochDays(nowDate.toEpochDays() - 1)

        when (messageDate) {
            nowDate -> "Today"
            yesterdayDate -> "Yesterday"
            else -> formatLocalizedOnlyDate(timestamp)
        }
    } catch (_: Throwable) {
        formatLocalizedOnlyDate(timestamp).ifEmpty { timestamp.substringBefore("T") }
    }
}

private fun isSameDay(timestamp1: String, timestamp2: String): Boolean {
    if (timestamp1.isEmpty() || timestamp2.isEmpty()) return false
    return try {
        val date1 = kotlin.time.Instant.parse(timestamp1).toLocalDateTime(TimeZone.currentSystemDefault()).date
        val date2 = kotlin.time.Instant.parse(timestamp2).toLocalDateTime(TimeZone.currentSystemDefault()).date
        date1 == date2
    } catch (_: Throwable) {
        false
    }
}

private fun isSameSender(first: Message, second: Message): Boolean {
    if (first.isAuthor != second.isAuthor) return false
    val firstId = first.senderId.orEmpty()
    val secondId = second.senderId.orEmpty()
    return if (firstId.isNotEmpty() && secondId.isNotEmpty()) {
        firstId == secondId
    } else {
        true
    }
}
