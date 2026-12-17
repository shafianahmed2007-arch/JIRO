package com.jiro.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.jiro.app.R

@Composable
fun AnimatedMascot(
    modifier: Modifier = Modifier,
    contentDescription: String = "JIRO mascot"
) {
    val motion = rememberInfiniteTransition(label = "mascotIdleMotion")
    val tilt by motion.animateFloat(
        initialValue = -1.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotTilt"
    )
    val bob by motion.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotBob"
    )
    Image(
        painter = painterResource(id = R.drawable.jiro_mascot),
        contentDescription = contentDescription,
        modifier = modifier.graphicsLayer {
            rotationZ = tilt
            translationY = bob * density
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.58f)
        }
    )
}
