package com.jiro.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.R
import kotlinx.coroutines.delay
import kotlin.math.max

private val StartPixel = FontFamily(Font(R.font.silkscreen_regular))

@Composable
fun GetStartedScreen(onGetStarted: () -> Unit) {
    var launching by remember { mutableStateOf(false) }
    val lightExpansion = remember { Animatable(0f) }
    val buttonAlpha = remember { Animatable(1f) }
    val buttonScale = remember { Animatable(1f) }
    val planetPulse = rememberInfiniteTransition(label = "planetGlow")
    val glowAlpha by planetPulse.animateFloat(
        initialValue = .48f, targetValue = .88f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "planetGlowAlpha"
    )
    val glowScale by planetPulse.animateFloat(
        initialValue = .88f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "planetGlowScale"
    )

    LaunchedEffect(launching) {
        if (launching) {
            coroutineScope {
                val fade = launch { buttonAlpha.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing)) }
                val shrink = launch { buttonScale.animateTo(.94f, animationSpec = tween(300, easing = FastOutSlowInEasing)) }
                val expansion = launch { lightExpansion.animateTo(1f, animationSpec = tween(1050)) }
                fade.join()
                shrink.join()
                expansion.join()
            }
            delay(120)
            onGetStarted()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF020715))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF174BD1).copy(alpha = .55f), Color.Transparent),
                    center = Offset(0f, h * .02f), radius = w * .88f
                ), radius = w * .88f, center = Offset(0f, h * .02f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF153B9F).copy(alpha = .34f), Color.Transparent),
                    center = Offset(w, h * .86f), radius = w * .75f
                ), radius = w * .75f, center = Offset(w, h * .86f)
            )

            val horizon = Offset(w * .5f, h * .78f)
            val domeRadius = w * .72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0B2E89).copy(alpha = .42f), Color(0xFF071638).copy(alpha = .18f), Color.Transparent),
                    center = horizon, radius = domeRadius
                ), radius = domeRadius, center = horizon
            )
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF4B83FF).copy(alpha = .95f), Color(0xFF143B9E).copy(alpha = .42f), Color.Transparent)
                ),
                startAngle = 190f, sweepAngle = 160f, useCenter = false,
                topLeft = Offset(horizon.x - domeRadius, horizon.y - domeRadius * .30f),
                size = androidx.compose.ui.geometry.Size(domeRadius * 2f, domeRadius * 2f),
                style = Stroke(width = 2.dp.toPx())
            )
            val planetCenter = Offset(w * .5f, h * .64f)
            val planetRadius = 24.dp.toPx() * glowScale
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to Color.White.copy(alpha = .96f),
                        .22f to Color(0xFFB9D7FF).copy(alpha = glowAlpha),
                        .58f to Color(0xFF70A5FF).copy(alpha = glowAlpha * .72f),
                        1f to Color.Transparent
                    ), center = planetCenter, radius = planetRadius * 2.8f
                ), radius = planetRadius * 2.8f, center = planetCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, Color(0xFF70A5FF).copy(alpha = .88f), Color(0xFF1E58D8).copy(alpha = .12f)),
                    center = planetCenter, radius = planetRadius
                ), radius = planetRadius, center = planetCenter
            )

            if (lightExpansion.value > 0f) {
                val maxRadius = max(size.width, size.height) * 1.55f * lightExpansion.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFFB9D7FF), .20f to Color(0xFF4C8EFF),
                            .48f to Color(0xFF174BD1), 1f to Color(0xFF020715).copy(alpha = .98f)
                        ), center = Offset(w * .5f, h * .70f), radius = maxRadius
                    ), radius = maxRadius, center = Offset(w * .5f, h * .70f)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Text("JIRO", color = Color(0xFFF2F6FF), fontFamily = StartPixel,
                fontSize = 42.sp, letterSpacing = 8.sp)
            Spacer(Modifier.height(12.dp))
            Text("Focus. Build. Grow.", color = Color(0xFF9AAED2), fontSize = 14.sp, letterSpacing = .5.sp)
            Spacer(Modifier.weight(1.18f))
            Row(
                modifier = Modifier.graphicsLayer { alpha = buttonAlpha.value; scaleX = buttonScale.value; scaleY = buttonScale.value }
                    .width(178.dp).height(54.dp)
                    .shadow(18.dp, RoundedCornerShape(30.dp), ambientColor = Color(0xFF286BFF).copy(alpha = .42f))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF142B61).copy(alpha = .96f), Color(0xFF080F25).copy(alpha = .98f))))
                    .border(1.dp, Color(0xFF557FD7).copy(alpha = .55f), RoundedCornerShape(30.dp))
                    .clickable(enabled = !launching) { launching = true }.padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Text("Get Started", color = Color.White, fontFamily = StartPixel, fontSize = 10.sp, fontWeight = FontWeight.Normal)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Outlined.ArrowForward, contentDescription = null, tint = Color(0xFFDDEAFF), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
