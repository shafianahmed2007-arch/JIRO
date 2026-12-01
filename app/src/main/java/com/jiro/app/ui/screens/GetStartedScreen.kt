package com.jiro.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max

private val StartPixel = FontFamily(Font(R.font.silkscreen_regular))

@Composable
fun GetStartedScreen(onGetStarted: () -> Unit) {
    var launching by remember { mutableStateOf(false) }
    val expansion = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }

    LaunchedEffect(launching) {
        if (launching) {
            coroutineScope {
                launch { glowAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing)) }
                launch { expansion.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            }
            onGetStarted()
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF020715)).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0xFF174BD1).copy(alpha = .55f), Color.Transparent), Offset(0f, h * .02f), w * .88f), w * .88f, Offset(0f, h * .02f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF153B9F).copy(alpha = .34f), Color.Transparent), Offset(w, h * .86f), w * .75f), w * .75f, Offset(w, h * .86f))
            val horizon = Offset(w * .5f, h * .78f)
            val domeRadius = w * .72f
            drawCircle(Brush.radialGradient(listOf(Color(0xFF0B2E89).copy(alpha = .42f), Color(0xFF071638).copy(alpha = .18f), Color.Transparent), horizon, domeRadius), domeRadius, horizon)
            drawArc(Brush.verticalGradient(listOf(Color(0xFF4B83FF).copy(alpha = .95f), Color(0xFF143B9E).copy(alpha = .42f), Color.Transparent)), 190f, 160f, false, topLeft = Offset(horizon.x - domeRadius, horizon.y - domeRadius * .30f), size = androidx.compose.ui.geometry.Size(domeRadius * 2f, domeRadius * 2f), style = Stroke(2.dp.toPx()))
            drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFF70A5FF).copy(alpha = .8f), Color.Transparent), Offset(w * .5f, h * .64f), 24.dp.toPx()), 24.dp.toPx(), Offset(w * .5f, h * .64f))
            if (expansion.value > 0f) {
                val radius = max(w, h) * (0.12f + 1.85f * expansion.value)
                val alpha = (glowAlpha.value * (1f - expansion.value * .12f)).coerceIn(0f, 1f)
                drawCircle(Brush.radialGradient(
                    colorStops = arrayOf(0f to Color(0xFFEAF4FF).copy(alpha = alpha), .12f to Color(0xFF8DBBFF).copy(alpha = alpha), .34f to Color(0xFF347AFF).copy(alpha = alpha * .92f), .72f to Color(0xFF123BBA).copy(alpha = alpha * .76f), 1f to Color(0xFF020715).copy(alpha = alpha * .96f)),
                    center = Offset(w * .5f, h * .68f), radius = radius
                ), radius, Offset(w * .5f, h * .68f))
            }
        }

        Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            Text("JIRO", color = Color(0xFFF2F6FF), fontFamily = StartPixel, fontSize = 42.sp, letterSpacing = 8.sp)
            Spacer(Modifier.height(12.dp))
            Text("Focus. Build. Grow.", color = Color(0xFF9AAED2), fontSize = 14.sp, letterSpacing = .5.sp)
            Spacer(Modifier.weight(1.18f))
            Row(
                Modifier.width(178.dp).height(54.dp).shadow(18.dp, RoundedCornerShape(30.dp), ambientColor = Color(0xFF286BFF).copy(alpha = .42f))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF142B61).copy(alpha = .96f), Color(0xFF080F25).copy(alpha = .98f))))
                    .border(1.dp, Color(0xFF557FD7).copy(alpha = .55f), RoundedCornerShape(30.dp))
                    .clickable(enabled = !launching) { launching = true }.padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Text("Get Started", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Outlined.ArrowForward, null, tint = Color(0xFFDDEAFF), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
