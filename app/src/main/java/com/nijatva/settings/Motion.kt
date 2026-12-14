package com.nijatva.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale

/**
 * Motion.
 *
 * A Pixel does not feel like a Pixel because of its colours — every app has colours. It feels like
 * one because things move the way real objects move: they accelerate into a press, settle with a
 * slight overshoot, and take about the same time to do it every time.
 *
 * Three rules, taken from Material's motion guidance:
 *
 *   press       the thing you touch shrinks very slightly, and springs back
 *   settle      a spring, not a linear ramp — nothing in the physical world stops linearly
 *   duration    short. A transition you notice is a transition that is too slow.
 *
 * All of this runs on the Compose version this project already has. Material 3 Expressive adds
 * more, but it is not required for any of it.
 */
object Motion {

    /** The press feedback: 4% smaller while held. Enough to feel, not enough to see. */
    private const val PRESS_SCALE = 0.96f

    /** Fast enough to read as a response rather than an animation. */
    private const val PRESS_DURATION = 90

    /** How long a screen takes to replace another. */
    const val SCREEN_DURATION = 220

    /** A spring that settles without looking bouncy on a list row. */
    fun <T> settle() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** For anything that must feel immediate. */
    fun <T> quick() = tween<T>(durationMillis = PRESS_DURATION)
}

/**
 * A clickable row that responds to being held.
 *
 * `clickable` on its own gives a ripple, which is a Material 2 idea and does not move the surface.
 * A press that also shrinks slightly is the thing that reads as Material 3.
 */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) Motion.PRESS_SCALE else 1f,
        animationSpec = Motion.quick(),
        label = "press",
    )
    this
        .scale(scale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}
