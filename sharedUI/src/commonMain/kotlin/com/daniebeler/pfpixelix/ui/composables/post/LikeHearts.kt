package com.daniebeler.pfpixelix.ui.composables.post

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.heart_filled
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

private val HeartSize = 96.dp
private val FloatDistance = 90.dp

internal class LikeHeart(val id: Int, val position: Offset, val tilt: Float)

/** Hearts currently animating; every double tap adds its own. */
@Stable
internal class LikeHeartsState {
    private var nextId = 0
    val hearts = mutableStateListOf<LikeHeart>()

    fun add(position: Offset) {
        hearts.add(LikeHeart(nextId++, position, Random.nextInt(-20, 21).toFloat()))
    }
}

/** Draws the hearts of [state] centered on their tap positions, relative to this layout. */
@Composable
internal fun LikeHearts(state: LikeHeartsState, modifier: Modifier = Modifier) {
    // Tap positions are physical pixels from the left, also in right-to-left layouts.
    Box(modifier = modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
        state.hearts.forEach { heart ->
            key(heart.id) {
                AnimatedLikeHeart(heart, onFinished = { state.hearts.remove(heart) })
            }
        }
    }
}

/** Pops in with a bounce, then floats up while fading out. */
@Composable
private fun AnimatedLikeHeart(heart: LikeHeart, onFinished: () -> Unit) {
    val pop = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            pop.animateTo(
                1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        delay(600.milliseconds)
        exit.animateTo(1f, tween(durationMillis = 450, easing = EaseIn))
        onFinished()
    }

    Icon(
        imageVector = vectorResource(Res.drawable.heart_filled),
        contentDescription = null,
        tint = HeartRedColor,
        modifier = Modifier
            .absoluteOffset {
                val radius = HeartSize.toPx() / 2
                IntOffset(
                    (heart.position.x - radius).roundToInt(),
                    (heart.position.y - radius).roundToInt()
                )
            }
            .size(HeartSize)
            .graphicsLayer {
                val scale = pop.value * (1f + 0.2f * exit.value)
                scaleX = scale
                scaleY = scale
                rotationZ = heart.tilt * pop.value
                translationY = -FloatDistance.toPx() * exit.value
                alpha = 1f - exit.value
            }
    )
}
