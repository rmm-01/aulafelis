package com.aulafelis.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

fun Modifier.animateItemEntry(index: Int, delayPerItem: Int = 50): Modifier = composed {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        val delay = (index * delayPerItem).coerceAtMost(400)
        alpha.animateTo(1f, tween(durationMillis = 300, delayMillis = delay, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        val delay = (index * delayPerItem).coerceAtMost(400)
        offsetY.animateTo(0f, tween(durationMillis = 300, delayMillis = delay, easing = FastOutSlowInEasing))
    }

    graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
    }
}
