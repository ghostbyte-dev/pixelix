package com.daniebeler.pfpixelix.ui.composables.direct_messages.conversations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.Conversation
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.timeAgo
import org.jetbrains.compose.resources.painterResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.default_avatar

@Composable
fun ConversationElementComposable(
    conversation: Conversation,
    currentAccountId: String,
    navController: AppNavigator
) {
    val timeAgoText = produceState(initialValue = "", conversation.lastActivityAt) {
        value = if (!conversation.lastActivityAt.isNullOrEmpty()) timeAgo(conversation.lastActivityAt) else ""
    }

    val isUnread = conversation.unread || conversation.unreadCount > 0
    val unreadGreen = Color(0xFF4CAF50)

    val otherAccount = conversation.accounts.firstOrNull { it.id != currentAccountId }
        ?: conversation.accounts.firstOrNull()

    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                if (otherAccount != null) {
                    navController.navigate(Destination.Chat(otherAccount.id))
                }
            }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        AsyncImage(
            model = otherAccount?.avatar,
            error = painterResource(Res.drawable.default_avatar),
            contentDescription = "",
            modifier = Modifier
                .height(46.dp)
                .width(46.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = otherAccount?.acct.orEmpty(),
                fontWeight = FontWeight.SemiBold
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
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End
        ) {
            if (timeAgoText.value.isNotEmpty()) {
                Text(
                    text = timeAgoText.value,
                    color = if (isUnread) unreadGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (isUnread) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(unreadGreen)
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