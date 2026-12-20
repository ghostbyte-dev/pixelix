package com.daniebeler.pfpixelix.ui.composables.direct_messages.conversations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.formatConversationTimestamp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.accept
import pixelix.app.generated.resources.default_avatar
import pixelix.app.generated.resources.notification_off
import pixelix.app.generated.resources.yesterday

@Composable
fun ConversationElementComposable(
    conversation: Conversation,
    currentAccountId: String,
    navController: AppNavigator,
    isRequest: Boolean = false,
    isAccepting: Boolean = false,
    onAccept: (() -> Unit)? = null
) {
    val yesterdayLabel = stringResource(Res.string.yesterday)
    val formattedTime = remember(conversation.lastActivityAt, yesterdayLabel) {
        conversation.lastActivityAt?.let { formatConversationTimestamp(it, yesterdayLabel) }.orEmpty()
    }

    val isUnread = conversation.unread || conversation.unreadCount > 0
    val unreadColor = MaterialTheme.colorScheme.primary

    val otherAccounts = conversation.accounts
        .filter { it.id != currentAccountId }
        .ifEmpty { conversation.accounts }

    val namesText = otherAccounts.joinToString(", ") { account ->
        account.displayname?.takeIf { it.isNotBlank() }
            ?: account.username.takeIf { it.isNotBlank() }
            ?: account.acct
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate(Destination.Chat(conversationId = conversation.id))
            }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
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
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .clip(CircleShape)
                )
            }
        } else {
            val singleAccount = otherAccounts.firstOrNull()
            AsyncImage(
                model = singleAccount?.avatar,
                error = painterResource(Res.drawable.default_avatar),
                contentDescription = "",
                modifier = Modifier
                    .height(46.dp)
                    .width(46.dp)
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = namesText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = conversation.lastMessageText ?: conversation.lastPost?.content.orEmpty(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isRequest && onAccept != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onAccept,
                    enabled = !isAccepting,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                ) {
                    if (isAccepting) {
                        LoadingComposable(
                            modifier = Modifier.size(18.dp),
                            size = 18.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.accept),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End
        ) {
            if (formattedTime.isNotEmpty()) {
                Text(
                    text = formattedTime,
                    color = if (isUnread && !conversation.isMuted) unreadColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isUnread && !conversation.isMuted) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (conversation.isMuted) {
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = vectorResource(Res.drawable.notification_off),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (isUnread) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(unreadColor)
                        .padding(horizontal = if (conversation.unreadCount > 0) 6.dp else 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (conversation.unreadCount > 0) {
                        Text(
                            text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary)
                        )
                    }
                }
            }
        }
    }
}