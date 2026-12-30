package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Size
import com.daniebeler.pfpixelix.domain.model.Message
import com.daniebeler.pfpixelix.ui.composables.hashtagMentionText.HashtagsMentionsTextView
import com.daniebeler.pfpixelix.ui.composables.post.HeartRedColor
import com.daniebeler.pfpixelix.ui.composables.post.GifVideo
import com.daniebeler.pfpixelix.ui.composables.post.VideoPlayerContent
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.utils.formatLocalizedTime
import com.daniebeler.pfpixelix.utils.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.cancel
import pixelix.app.generated.resources.close
import pixelix.app.generated.resources.copy
import pixelix.app.generated.resources.copy_text
import pixelix.app.generated.resources.default_avatar
import pixelix.app.generated.resources.delete
import pixelix.app.generated.resources.delete_message
import pixelix.app.generated.resources.heart
import pixelix.app.generated.resources.heart_filled
import pixelix.app.generated.resources.like
import pixelix.app.generated.resources.likes_
import pixelix.app.generated.resources.this_action_cannot_be_undone
import pixelix.app.generated.resources.this_message_was_deleted_by_the_user
import pixelix.app.generated.resources.trash
import pixelix.app.generated.resources.unlike
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun ChatElementComposable(
    message: Message,
    isGroupChat: Boolean = false,
    showSenderInfo: Boolean = false,
    hasPrevSameSender: Boolean = false,
    hasNextSameSender: Boolean = false,
    senderName: String = "",
    senderAvatar: String = "",
    deleteMessage: () -> Unit,
    onToggleLike: () -> Unit,
    onLikesClick: () -> Unit,
    openUrl: (url: String) -> Unit,
    navController: AppNavigator
) {
    var showMenu by remember { mutableStateOf(false) }
    val showDeleteMessageDialog = remember { mutableStateOf(false) }
    var showMediaDialog by remember { mutableStateOf<Message?>(null) }
    var volumeOn by rememberSaveable { mutableStateOf(true) }
    // Servers don't tell each other that a video was converted from a GIF, so GIFs from other servers
    // can only be recognized by their content.
    var isSilentClip by rememberSaveable(message.media) { mutableStateOf(false) }
    val mediaType = if (isSilentClip) Message.TYPE_GIFV else message.type

    val backgroundColor = if (message.isAuthor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    val textColor = if (message.isAuthor) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val linkColor = if (message.isAuthor) MaterialTheme.colorScheme.inversePrimary else MaterialTheme.colorScheme.primary
    val arrangement = if (message.isAuthor) Arrangement.End else Arrangement.Start
    val contentAlignment = if (message.isAuthor) Alignment.TopEnd else Alignment.TopStart

    val hasMedia = message.media != null && !message.isDeleted
    val showLikes = message.likesCount > 0 && !message.isDeleted
    var isSingleLineBubble by remember(message.id, message.text, hasMedia) { mutableStateOf(!hasMedia) }
    val isPill = isSingleLineBubble && !hasMedia
    val normalCorner = if (isPill) CornerSize(50) else CornerSize(20.dp)
    val groupedCorner = CornerSize(6.dp)
    val bubbleShape = if (message.isAuthor) {
        RoundedCornerShape(
            topStart = normalCorner,
            topEnd = if (hasPrevSameSender) groupedCorner else normalCorner,
            bottomEnd = if (hasNextSameSender) groupedCorner else normalCorner,
            bottomStart = normalCorner
        )
    } else {
        RoundedCornerShape(
            topStart = if (hasPrevSameSender) groupedCorner else normalCorner,
            topEnd = normalCorner,
            bottomEnd = normalCorner,
            bottomStart = if (hasNextSameSender) groupedCorner else normalCorner
        )
    }
    val horizontalPadding = 14.dp
    val verticalPadding = 7.dp
    val textBackground = Modifier
        .background(backgroundColor)
        .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    val topOuterPadding = if (hasPrevSameSender) 1.dp else 4.dp
    val bottomOuterPadding = if (hasNextSameSender) 1.dp else 4.dp

    val messageTime = remember(message.timestamp, message.timeAgo) {
        if (message.timestamp.isNotEmpty()) {
            formatLocalizedTime(message.timestamp).ifEmpty { message.timeAgo }
        } else {
            message.timeAgo
        }
    }

    Row(
        modifier = Modifier
            .padding(top = topOuterPadding, bottom = bottomOuterPadding)
            .fillMaxWidth(),
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isAuthor && isGroupChat) {
            if (showSenderInfo) {
                AsyncImage(
                    model = senderAvatar,
                    error = painterResource(Res.drawable.default_avatar),
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Spacer(modifier = Modifier.width(36.dp))
            }
        }

        Box(modifier = Modifier.fillMaxWidth(0.75f), contentAlignment = contentAlignment) {
            Column {
                if (!message.isAuthor && isGroupChat && showSenderInfo && senderName.isNotBlank()) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 2.dp, start = 4.dp)
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .padding(bottom = if (showLikes) LikesBadgeOverhang else 0.dp)
                            .clip(bubbleShape)
                            .longPressable(enabled = !message.isDeleted) { showMenu = true }
                            // Media fills the whole bubble, only the text below it has a background
                            .then(if (hasMedia) Modifier else textBackground)
                    ) {
                        if (message.isDeleted) {
                            Column {
                                Text(
                                    text = stringResource(Res.string.this_message_was_deleted_by_the_user),
                                    fontStyle = FontStyle.Italic,
                                    color = textColor.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (messageTime.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = messageTime,
                                        color = textColor.copy(alpha = 0.72f),
                                        style = MaterialTheme.typography.labelSmall,
                                        lineHeight = 1.2.em,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        } else {
                            MediaWithText {
                                message.media?.let { media ->
                                    MessageMedia(
                                        media = media,
                                        type = mediaType,
                                        onClick = { showMediaDialog = message.copy(type = mediaType) },
                                        volumeOn = volumeOn,
                                        onToggleVolume = { volumeOn = !volumeOn },
                                        time = if (message.text.isBlank()) messageTime else "",
                                        // Leaves enough room to read the text below
                                        minWidth = if (message.text.isBlank()) 0.dp else 200.dp,
                                        knownSize = message.mediaSize,
                                        onSilentClipDetected = { isSilentClip = true }
                                    )
                                }

                                if (message.text.isNotBlank()) {
                                    MessageTextWithTime(
                                        text = message.text,
                                        time = messageTime,
                                        textColor = textColor,
                                        linkColor = linkColor,
                                        hasMedia = hasMedia,
                                        onSingleLineBubbleChanged = { singleLine ->
                                            if (isSingleLineBubble != singleLine) {
                                                isSingleLineBubble = singleLine
                                            }
                                        },
                                        onOpenUrl = openUrl,
                                        modifier = if (hasMedia) Modifier.fillMaxWidth().then(textBackground) else Modifier,
                                        navController = navController
                                    )
                                } else if (!hasMedia && messageTime.isNotEmpty()) {
                                    Text(
                                        text = messageTime,
                                        color = textColor.copy(alpha = 0.72f),
                                        style = MaterialTheme.typography.labelSmall,
                                        lineHeight = 1.2.em
                                    )
                                }
                            }
                        }
                    }
                    if (showLikes) {
                        LikesBadge(
                            likesCount = message.likesCount,
                            onClick = onLikesClick,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp)
                        )
                    }
                    MessageMenu(
                        message = message,
                        expanded = showMenu,
                        onDismiss = { showMenu = false },
                        onToggleLike = onToggleLike,
                        onDelete = { showDeleteMessageDialog.value = true }
                    )
                }
            }
        }

        if (showDeleteMessageDialog.value) {
            AlertDialog(icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.trash),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }, title = {
                Text(text = stringResource(Res.string.delete_message))
            }, text = {
                Text(text = stringResource(Res.string.this_action_cannot_be_undone))
            }, onDismissRequest = {
                showDeleteMessageDialog.value = false
            }, confirmButton = {
                TextButton(onClick = {
                    showDeleteMessageDialog.value = false
                    deleteMessage()
                }) {
                    Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }, dismissButton = {
                TextButton(onClick = {
                    showDeleteMessageDialog.value = false
                }) {
                    Text(stringResource(Res.string.cancel))
                }
            })
        }

        showMediaDialog?.let {
            MediaDialogChat(it, volumeOn = volumeOn, onToggleVolume = { volumeOn = !volumeOn }, closeDialog = { showMediaDialog = null })
        }
    }
}

/**
 * Detects long presses on the whole element, even on children that handle taps themselves, like
 * links, mentions and media. Those children still receive normal taps.
 */
@Composable
private fun Modifier.longPressable(enabled: Boolean, onLongPress: () -> Unit): Modifier {
    if (!enabled) return this
    val haptics = LocalHapticFeedback.current
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    return this
        .semantics {
            onLongClick {
                currentOnLongPress()
                true
            }
        }
        .pointerInput(haptics) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (awaitLongPressOrCancellation(down.id) == null) return@awaitEachGesture
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnLongPress()
                // Consume the rest before the children see it, so releasing doesn't also open the link
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
}

@Composable
private fun MessageMenu(
    message: Message,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit
) {
    @Suppress("DEPRECATION") // LocalClipboard can't create text entries in common code
    val clipboard = LocalClipboardManager.current

    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(if (message.liked) Res.string.unlike else Res.string.like)) },
            leadingIcon = {
                Icon(
                    imageVector = vectorResource(if (message.liked) Res.drawable.heart_filled else Res.drawable.heart),
                    contentDescription = null,
                    tint = if (message.liked) HeartRedColor else LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
            },
            onClick = {
                onDismiss()
                onToggleLike()
            }
        )
        if (message.text.isNotBlank()) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.copy_text)) },
                leadingIcon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.copy),
                    contentDescription = null,
                    tint = if (message.liked) HeartRedColor else LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
            },
                onClick = {
                    onDismiss()
                    clipboard.setText(AnnotatedString(message.text))
                }
            )
        }
        if (message.isAuthor) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.trash),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                },
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

private val Message.mediaSize: GeometrySize?
    get() {
        val width = mediaWidth?.takeIf { it > 0 } ?: return null
        val height = mediaHeight?.takeIf { it > 0 } ?: return null
        return GeometrySize(width.toFloat(), height.toFloat())
    }

/** How far the likes badge hangs out below the message bubble. */
private val LikesBadgeOverhang = 18.dp

@Composable
private fun LikesBadge(likesCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.heart_filled),
            contentDescription = stringResource(Res.string.likes_),
            tint = HeartRedColor,
            modifier = Modifier.size(15.dp)
        )
        if (likesCount > 1) {
            Text(
                text = likesCount.toString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                lineHeight = 1.17.em
            )
        }
    }
}

/** Places the elements below each other, all following ones being exactly as wide as the first. */
@Composable
private fun MediaWithText(content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val first = measurables.firstOrNull()?.measure(constraints)
        val width = first?.width ?: 0
        val others = measurables.drop(1).map {
            it.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = 0))
        }
        val placeables = listOfNotNull(first) + others
        layout(width, placeables.sumOf { it.height }) {
            var y = 0
            placeables.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

@Composable
private fun MessageTextWithTime(
    text: String,
    time: String,
    textColor: Color,
    linkColor: Color,
    hasMedia: Boolean,
    onSingleLineBubbleChanged: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    navController: AppNavigator
) {
    val layoutStateRef = remember(text) {
        object {
            var textLayoutResult: TextLayoutResult? = null
            var maxWidth: Int = Int.MAX_VALUE
            var timeWidth: Int = 0
            var horizontalGap: Int = 0
        }
    }

    Layout(
        modifier = modifier,
        content = {
            HashtagsMentionsTextView(
                text = text,
                mentions = null,
                navController = navController,
                openUrl = { url -> onOpenUrl(url) },
                onTextLayoutChange = { result ->
                    layoutStateRef.textLayoutResult = result
                    val lineCount = result.lineCount
                    val lastIndex = (lineCount - 1).coerceAtLeast(0)
                    val lastLineWidth = if (lineCount > 0) {
                        ceil(result.getLineRight(lastIndex) - result.getLineLeft(lastIndex)).toInt()
                    } else {
                        0
                    }
                    val canFit = layoutStateRef.timeWidth == 0 ||
                            (lastLineWidth + layoutStateRef.horizontalGap + layoutStateRef.timeWidth <= layoutStateRef.maxWidth)
                    onSingleLineBubbleChanged(!hasMedia && lineCount <= 1 && canFit)
                },
                textStyle = SpanStyle(color = textColor),
                primaryStyle = SpanStyle(color = linkColor, fontWeight = FontWeight.Bold),
                // Text selection would swallow the long press that opens the message menu
                selectable = false
            )
            if (time.isNotEmpty()) {
                Text(
                    text = time,
                    color = textColor.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 1.2.em
                )
            }
        }
    ) { measurables, constraints ->
        val horizontalGap = 8.dp.roundToPx()
        val timeDrop = 2.dp.roundToPx()
        val wrapGap = 2.dp.roundToPx()

        val timePlaceable = measurables.getOrNull(1)?.measure(
            constraints.copy(minWidth = 0, minHeight = 0)
        )
        val timeWidth = timePlaceable?.width ?: 0
        val timeHeight = timePlaceable?.height ?: 0

        layoutStateRef.maxWidth = constraints.maxWidth
        layoutStateRef.timeWidth = timeWidth
        layoutStateRef.horizontalGap = horizontalGap

        val textPlaceable = measurables[0].measure(constraints.copy(minWidth = 0))
        val result = layoutStateRef.textLayoutResult
        val lineCount = result?.lineCount ?: 1
        val lastLineWidth = if (result != null && lineCount > 0) {
            val lastIndex = lineCount - 1
            ceil(result.getLineRight(lastIndex) - result.getLineLeft(lastIndex)).toInt()
        } else {
            textPlaceable.width
        }

        val canFitOnLastLine = timeWidth == 0 ||
            (lastLineWidth + horizontalGap + timeWidth <= constraints.maxWidth)

        val contentWidth = if (timePlaceable == null) {
            textPlaceable.width
        } else if (canFitOnLastLine) {
            max(textPlaceable.width, lastLineWidth + horizontalGap + timeWidth)
        } else {
            max(textPlaceable.width, timeWidth)
        }
        val totalWidth = max(constraints.minWidth, contentWidth)

        val timeY = if (timePlaceable == null) {
            0
        } else if (canFitOnLastLine) {
            max(0, textPlaceable.height - timeHeight + timeDrop)
        } else {
            textPlaceable.height + wrapGap
        }

        val totalHeight = if (timePlaceable == null) {
            textPlaceable.height
        } else if (canFitOnLastLine) {
            max(textPlaceable.height, timeY + timeHeight)
        } else {
            timeY + timeHeight
        }

        layout(totalWidth, totalHeight) {
            textPlaceable.placeRelative(0, 0)
            timePlaceable?.placeRelative(totalWidth - timeWidth, timeY)
        }
    }
}

@Composable
private fun MediaDialogChat(
    message: Message, volumeOn: Boolean, onToggleVolume: () -> Unit, closeDialog: () -> Unit
) {
    val zoomState = rememberZoomState()
    var isLoading by remember { mutableStateOf(true) }
    if (message.media == null) {
        return
    }
    Dialog(
        onDismissRequest = closeDialog,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f))
                .clickable(interactionSource = null, indication = null) { closeDialog() },
            contentAlignment = Alignment.Center
        ) {
            LoadingComposable(isLoading)
            Box(modifier = Modifier.zIndex(2f).zoomable(zoomState)
                .clickable(interactionSource = null, indication = null) { }) {
                if (message.type == Message.TYPE_GIFV) {
                    var size by remember { mutableStateOf(message.mediaSize) }
                    GifVideo(
                        url = message.media,
                        onSizeKnown = { if (size == null) size = it },
                        modifier = Modifier.fillMaxWidth().aspectRatio(size?.let { it.width / it.height } ?: 1f)
                    )
                } else if (message.type != "video") {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current).data(
                            message.media
                        ).size(Size.ORIGINAL).precision(Precision.EXACT).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        onSuccess = { state ->
                        })
                } else {
                    VideoPlayerContent(
                        id = "chat-${message.id}",
                        url = message.media,
                        aspectRatio = null,
                        volumeOn = volumeOn,
                        onToggleVolume = { onToggleVolume() },
                        autoplay = false,
                        allowFullscreenOnClick = true,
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
