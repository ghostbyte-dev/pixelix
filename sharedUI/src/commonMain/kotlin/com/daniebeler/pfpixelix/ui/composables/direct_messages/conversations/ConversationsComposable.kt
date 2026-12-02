package com.daniebeler.pfpixelix.ui.composables.direct_messages.conversations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.domain.service.platform.PlatformFeatures
import com.daniebeler.pfpixelix.ui.composables.SheetItem
import com.daniebeler.pfpixelix.ui.composables.states.EmptyState
import com.daniebeler.pfpixelix.ui.composables.states.EmptyStateComposable
import com.daniebeler.pfpixelix.ui.composables.states.EndOfListComposable
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposable
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.CustomPullToRefreshBox
import com.daniebeler.pfpixelix.ui.composables.widgets.InfiniteListHandler
import com.daniebeler.pfpixelix.ui.composables.widgets.ScreenScaffold
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.add
import pixelix.app.generated.resources.cancel
import pixelix.app.generated.resources.confirm
import pixelix.app.generated.resources.conversations
import pixelix.app.generated.resources.direct_messages_encryption_description
import pixelix.app.generated.resources.help
import pixelix.app.generated.resources.mail
import pixelix.app.generated.resources.new_direct_message
import pixelix.app.generated.resources.select_recipient
import pixelix.app.generated.resources.warning
import pixelix.app.generated.resources.you_don_t_have_any_notifications

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsComposable(
    navController: AppNavigator,
    viewModel: ConversationsViewModel = metroViewModel(key = "conversations-viewmodel-key")
) {

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }
    val showNewChatDialog = remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    ScreenScaffold(
        title = stringResource(Res.string.conversations),
        navController = navController,
        actions = {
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
    ) {
        CustomPullToRefreshBox(
            isRefreshing = viewModel.conversationsState.isRefreshing,
            onRefresh = { viewModel.refresh() },
            enabled = PlatformFeatures.supportsPullToRefresh,
            modifier = Modifier.fillMaxSize(),
            animatedBox = true
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 28.dp, bottom = 60.dp),
            ) {
                    if (viewModel.conversationsState.conversations.isNotEmpty()) {
                        items(viewModel.conversationsState.conversations, key = {
                            it.id
                        }) {
                            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                                ConversationElementComposable(
                                    conversation = it,
                                    currentAccountId = viewModel.currentAccountId,
                                    navController = navController
                                )
                            }
                        }

                        if (viewModel.conversationsState.isLoading && !viewModel.conversationsState.isRefreshing) {
                            item {
                                Box(
                                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                                ) {
                                    LoadingComposable()
                                }
                            }
                        }

                        if (viewModel.conversationsState.endReached && viewModel.conversationsState.conversations.size > 10) {
                            item {
                                Box(
                                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                                ) {
                                    EndOfListComposable()
                                }
                            }
                        }
                    }
                }

            if (!viewModel.conversationsState.isLoading && viewModel.conversationsState.error.isEmpty() && viewModel.conversationsState.conversations.isEmpty()) {
                EmptyStateComposable(
                    EmptyState(
                        icon = vectorResource(Res.drawable.mail),
                        heading = stringResource(
                            Res.string.you_don_t_have_any_notifications
                        )
                    )
                )
            }

            if (!viewModel.conversationsState.isRefreshing && viewModel.conversationsState.conversations.isEmpty()) {
                LoadingComposable(isLoading = viewModel.conversationsState.isLoading)
            }
            ErrorComposable(message = viewModel.conversationsState.error)
        }

        InfiniteListHandler(lazyListState = listState) {
            viewModel.getConversationsPaginated()
        }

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
            if (viewModel.newConversationSelectedAccount != null) {
                navController.navigate(Destination.Chat(viewModel.newConversationSelectedAccount!!.id))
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
