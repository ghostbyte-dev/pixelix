package com.daniebeler.pfpixelix.ui.composables.direct_messages.conversations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daniebeler.pfpixelix.domain.service.platform.PlatformFeatures
import com.daniebeler.pfpixelix.ui.composables.MaxWidthTopBar
import com.daniebeler.pfpixelix.ui.composables.SheetItem
import com.daniebeler.pfpixelix.ui.composables.states.EmptyState
import com.daniebeler.pfpixelix.ui.composables.states.EmptyStateComposable
import com.daniebeler.pfpixelix.ui.composables.states.EndOfListComposable
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposable
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposableDialog
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.CustomPullToRefreshBox
import com.daniebeler.pfpixelix.ui.composables.widgets.InfiniteListHandler
import com.daniebeler.pfpixelix.ui.composables.widgets.ScreenScaffold
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.add
import pixelix.app.generated.resources.arrow_left
import pixelix.app.generated.resources.cancel
import pixelix.app.generated.resources.confirm
import pixelix.app.generated.resources.conversations
import pixelix.app.generated.resources.direct_messages_encryption_description
import pixelix.app.generated.resources.hidden
import pixelix.app.generated.resources.help
import pixelix.app.generated.resources.primary
import pixelix.app.generated.resources.mail
import pixelix.app.generated.resources.new_direct_message
import pixelix.app.generated.resources.no_conversations
import pixelix.app.generated.resources.no_hidden_conversations
import pixelix.app.generated.resources.no_message_requests
import pixelix.app.generated.resources.requests
import pixelix.app.generated.resources.select_recipient
import pixelix.app.generated.resources.warning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsComposable(
    navController: AppNavigator,
    viewModel: ConversationsViewModel = metroViewModel(key = "conversations-viewmodel-key")
) {
    val capabilities by viewModel.capabilities.collectAsState()
    val supportsRequests = capabilities.general.supportsDMRequests

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }
    val showNewChatDialog = remember { mutableStateOf(false) }

    val topBarActions: @Composable () -> Unit = {
        Row {
            IconButton(onClick = { showNewChatDialog.value = true }) {
                Icon(
                    imageVector = vectorResource(Res.drawable.add),
                    contentDescription = null
                )
            }

            IconButton(onClick = { showBottomSheet = true }) {
                Icon(
                    imageVector = vectorResource(Res.drawable.help),
                    tint = MaterialTheme.colorScheme.error,
                    contentDescription = null
                )
            }
        }
    }

    if (supportsRequests) {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
        val scope = rememberCoroutineScope()

        Scaffold(
            contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
            topBar = {
                MaxWidthTopBar {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(Res.string.conversations),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.arrow_left),
                                    contentDescription = ""
                                )
                            }
                        },
                        actions = { topBarActions() },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                MaxWidthTopBar {
                    PrimaryTabRow(
                        selectedTabIndex = pagerState.currentPage,
                        divider = {},
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Tab(
                            text = { Text(stringResource(Res.string.primary)) },
                            selected = pagerState.currentPage == 0,
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onBackground,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(0) }
                            }
                        )

                        Tab(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(stringResource(Res.string.requests))
                                    val requestCount = viewModel.requestsState.conversations.size
                                    if (requestCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(
                                                text = if (!viewModel.requestsState.endReached) {
                                                    "$requestCount+"
                                                } else {
                                                    requestCount.toString()
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            selected = pagerState.currentPage == 1,
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onBackground,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(1) }
                            }
                        )

                        Tab(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(stringResource(Res.string.hidden))
                                    val hiddenCount = viewModel.hiddenState.conversations.size
                                    if (hiddenCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(
                                                text = if (!viewModel.hiddenState.endReached) {
                                                    "$hiddenCount+"
                                                } else {
                                                    hiddenCount.toString()
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            selected = pagerState.currentPage == 2,
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onBackground,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(2) }
                            }
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background)
                ) { tabIndex ->
                    when (tabIndex) {
                        0 -> ConversationsListContent(
                            state = viewModel.conversationsState,
                            currentAccountId = viewModel.currentAccountId,
                            navController = navController,
                            emptyHeading = stringResource(Res.string.no_conversations),
                            topPadding = 4.dp,
                            onRefresh = { viewModel.refresh() },
                            onLoadMore = { viewModel.getConversationsPaginated() }
                        )

                        1 -> ConversationsListContent(
                            state = viewModel.requestsState,
                            currentAccountId = viewModel.currentAccountId,
                            navController = navController,
                            emptyHeading = stringResource(Res.string.no_message_requests),
                            topPadding = 4.dp,
                            isRequestsTab = true,
                            acceptingRequestIds = viewModel.acceptingRequestIds,
                            onAcceptRequest = { viewModel.acceptRequest(it) },
                            onRefresh = { viewModel.refreshRequests() },
                            onLoadMore = { viewModel.getRequestsPaginated() }
                        )

                        2 -> ConversationsListContent(
                            state = viewModel.hiddenState,
                            currentAccountId = viewModel.currentAccountId,
                            navController = navController,
                            emptyHeading = stringResource(Res.string.no_hidden_conversations),
                            topPadding = 4.dp,
                            onRefresh = { viewModel.refreshHidden() },
                            onLoadMore = { viewModel.getHiddenPaginated() }
                        )
                    }
                }
            }
        }
    } else {
        ScreenScaffold(
            title = stringResource(Res.string.conversations),
            navController = navController,
            actions = { topBarActions() }
        ) {
            ConversationsListContent(
                state = viewModel.conversationsState,
                currentAccountId = viewModel.currentAccountId,
                navController = navController,
                emptyHeading = stringResource(Res.string.no_conversations),
                topPadding = 28.dp,
                onRefresh = { viewModel.refresh() },
                onLoadMore = { viewModel.getConversationsPaginated() }
            )
        }
    }

    ErrorComposableDialog(
        errorMessage = viewModel.acceptRequestError,
        onDismiss = { viewModel.acceptRequestError = "" }
    )

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showBottomSheet = false
            }, sheetState = sheetState
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Column {
                    Spacer(modifier = Modifier.height(18.dp))

                    SheetItem(
                        header = stringResource(Res.string.warning),
                        description = stringResource(Res.string.direct_messages_encryption_description)
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }

    if (showNewChatDialog.value) {
        CreateNewConversation(
            close = {
                showNewChatDialog.value = false
                viewModel.newConversationUsername = TextFieldValue()
                viewModel.newConversationSelectedAccount = null
                viewModel.newConversationState = NewConversationState()
            }, viewModel, navController
        )
    }
}

@Composable
private fun ConversationsListContent(
    state: ConversationsState,
    currentAccountId: String,
    navController: AppNavigator,
    emptyHeading: String,
    topPadding: Dp,
    isRequestsTab: Boolean = false,
    acceptingRequestIds: Set<String> = emptySet(),
    onAcceptRequest: ((String) -> Unit)? = null,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()

    CustomPullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        enabled = PlatformFeatures.supportsPullToRefresh,
        modifier = Modifier.fillMaxSize(),
        animatedBox = true
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = topPadding, bottom = 60.dp),
        ) {
            if (state.conversations.isNotEmpty()) {
                items(state.conversations, key = { it.id }) { conversation ->
                    Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                        ConversationElementComposable(
                            conversation = conversation,
                            currentAccountId = currentAccountId,
                            navController = navController,
                            isRequest = isRequestsTab,
                            isAccepting = conversation.id in acceptingRequestIds,
                            onAccept = onAcceptRequest?.let { accept -> { accept(conversation.id) } }
                        )
                    }
                }

                if (state.isLoading && !state.isRefreshing) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            LoadingComposable()
                        }
                    }
                }

                if (state.endReached && state.conversations.size > 10) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            EndOfListComposable()
                        }
                    }
                }
            }
        }

        if (!state.isLoading && state.error.isEmpty() && state.conversations.isEmpty()) {
            EmptyStateComposable(
                EmptyState(
                    icon = vectorResource(Res.drawable.mail),
                    heading = emptyHeading
                )
            )
        }

        if (!state.isRefreshing && state.conversations.isEmpty()) {
            LoadingComposable(isLoading = state.isLoading)
        }
        ErrorComposable(message = state.error)
    }

    InfiniteListHandler(lazyListState = listState) {
        onLoadMore()
    }
}

@Composable
private fun CreateNewConversation(
    close: () -> Unit, viewModel: ConversationsViewModel, navController: AppNavigator
) {

    AlertDialog(title = {
        Text(text = stringResource(Res.string.new_direct_message))
    }, text = {
        Column {
            OutlinedTextField(
                value = viewModel.newConversationUsername,
                onValueChange = {
                    viewModel.changeNewConversationUsername(it)
                },
                label = { Text(stringResource(Res.string.select_recipient)) },
                shape = RoundedCornerShape(12.dp),
            )
            if (viewModel.newConversationState.suggestions.isNotEmpty()) {
                Box(
                    modifier = Modifier.padding(top = 4.dp).clip(shape = RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        viewModel.newConversationState.suggestions.map {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(8.dp).clickable {
                                    viewModel.newConversationUsername = TextFieldValue(
                                        it.acct, selection = TextRange(it.acct.length)
                                    )
                                    viewModel.newConversationSelectedAccount = it
                                    viewModel.newConversationState = NewConversationState()
                                }) {
                                Text(
                                    text = "@${it.acct}",
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }, onDismissRequest = {
        close()
    }, confirmButton = {
        TextButton(enabled = viewModel.newConversationSelectedAccount != null, onClick = {
            viewModel.newConversationSelectedAccount?.let { selectedAccount ->
                navController.navigate(Destination.Chat(accountId = selectedAccount.id))
                close()
            }
        }) {
            Text(stringResource(Res.string.confirm))
        }
    }, dismissButton = {
        TextButton(onClick = {
            close()
        }) {
            Text(stringResource(Res.string.cancel))
        }
    })

}
