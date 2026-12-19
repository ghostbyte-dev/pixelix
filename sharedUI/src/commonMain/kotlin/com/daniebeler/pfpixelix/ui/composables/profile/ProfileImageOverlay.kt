package com.daniebeler.pfpixelix.ui.composables.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Fullscreen avatar viewer. Expands from [sourceBounds] (window coordinates of the
 * small avatar) and collapses back into it. Dismiss by tapping the background,
 * dragging in any direction, or pressing back.
 */
@Composable
fun ProfileImageOverlay(
    model: Any?,
    errorPainter: Painter?,
    sourceBounds: Rect,
    onSourceHidden: (Boolean) -> Unit,
    onDismissed: () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val progress = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var containerBounds by remember { mutableStateOf(Rect.Zero) }
    var isClosing by remember { mutableStateOf(false) }

    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val fullFadeDistancePx = with(density) { 300.dp.toPx() }
    val marginPx = with(density) { 24.dp.toPx() }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }

    val isMeasured = containerBounds != Rect.Zero
    LaunchedEffect(isMeasured) {
        if (isMeasured) {
            repeat(2) { withFrameNanos { } }
            onSourceHidden(true)
        }
    }

    fun close() {
        if (isClosing) return
        isClosing = true
        scope.launch {
            launch { drag.animateTo(Offset.Zero, tween(280, easing = FastOutSlowInEasing)) }
            progress.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            onSourceHidden(false)
            repeat(2) { withFrameNanos { } }
            onDismissed()
        }
    }

    Dialog(
        onDismissRequest = ::close, properties = DialogProperties(
            usePlatformDefaultWidth = false, dismissOnClickOutside = false
        )
    ) {
        DisableDialogWindowEffects()

        Box(
            modifier = Modifier.fillMaxSize().onGloballyPositioned {
                containerBounds = Rect(it.positionOnScreen(), it.size.toSize())
            }.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::close
            ).pointerInput(Unit) {
                detectDragGestures(onDrag = { change, amount ->
                    if (isClosing) return@detectDragGestures
                    change.consume()
                    scope.launch { drag.snapTo(drag.value + amount) }
                }, onDragEnd = {
                    if (drag.value.getDistance() > dismissThresholdPx) {
                        close()
                    } else {
                        scope.launch { drag.animateTo(Offset.Zero, spring()) }
                    }
                }, onDragCancel = {
                    scope.launch { drag.animateTo(Offset.Zero, spring()) }
                })
            }, contentAlignment = Alignment.Center
        ) {
            // Scrim
            Box(Modifier.fillMaxSize().graphicsLayer {
                val dragFraction = (drag.value.getDistance() / fullFadeDistancePx).coerceIn(0f, 1f)
                alpha = 0.9f * progress.value * (1f - dragFraction)
            }.background(Color.Black))

            if (containerBounds != Rect.Zero) {
                val targetPx = min(containerBounds.width, containerBounds.height) - 2 * marginPx

                AsyncImage(
                    model = model,
                    error = errorPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(with(density) { targetPx.toDp() })
                        .pointerInput(Unit) { detectTapGestures { /* don't close on image tap */ } }
                        .graphicsLayer {
                            val p = progress.value
                            val dragFraction =
                                (drag.value.getDistance() / fullFadeDistancePx).coerceIn(0f, 1f)

                            val startScale = sourceBounds.width / targetPx
                            val scale = lerp(startScale, 1f, p) * (1f - 0.2f * dragFraction)

                            // The image sits at the container's center when p == 1.
                            val startOffset = sourceBounds.center - containerBounds.center
                            translationX = lerp(startOffset.x, 0f, p) + drag.value.x
                            translationY = lerp(startOffset.y, 0f, p) + drag.value.y
                            scaleX = scale
                            scaleY = scale
                            shape = CircleShape
                            clip = true
                        })
            }
        }
    }
}