package com.jiro.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import com.jiro.app.ui.screens.*
import com.jiro.app.ui.theme.NavyBackground
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.outlined.Home

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun JIRONavigation() {
    val nav = rememberNavController()
    var authenticated by remember { mutableStateOf(false) }
    var showGetStarted by remember { mutableStateOf(false) }

    if (!authenticated) {
        if (showGetStarted) GetStartedScreen(onGetStarted = { authenticated = true })
        else WelcomeScreen(onContinue = { showGetStarted = true })
        return
    }

    val items = listOf(
        NavItem("focus", "Focus", Icons.Outlined.Home),
        NavItem("habit", "Habit Track", Icons.Rounded.BarChart),
        NavItem("schedule", "Scheduling", Icons.Rounded.CalendarMonth)
    )

    Scaffold(
        containerColor = NavyBackground,
        bottomBar = {
            val current by nav.currentBackStackEntryAsState()
            val selectedRoute = current?.destination?.route ?: "focus"
            val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
            Box(
                Modifier.fillMaxWidth().background(Color.Transparent).padding(bottom = 7.dp, top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth(.82f).widthIn(max = 350.dp).height(68.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xCC101C38), Color(0xB308142D))),
                            RoundedCornerShape(40.dp)
                        )
                        .border(1.dp, Color(0xFF7899D8).copy(alpha = .30f), RoundedCornerShape(40.dp))
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    val slotWidth = maxWidth / 3
                    val indicatorX by animateDpAsState(
                        targetValue = slotWidth * selectedIndex + (slotWidth - 48.dp) / 2,
                        animationSpec = tween(460, easing = FastOutSlowInEasing),
                        label = "navBubblePosition"
                    )
                    Box(
                        Modifier.offset(x = indicatorX - 7.dp).size(62.dp).align(Alignment.CenterStart)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF168CFF).copy(alpha = .34f), Color(0xFF2865FF).copy(alpha = .17f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        Modifier.offset(x = indicatorX).size(48.dp).align(Alignment.CenterStart)
                            .shadow(22.dp, CircleShape, ambientColor = Color(0xFF168CFF).copy(alpha = .90f), spotColor = Color(0xFF4C8EFF).copy(alpha = .82f))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF2C73FF).copy(alpha = .62f), Color(0xFF1745A8).copy(alpha = .34f), Color(0xFF0B1736).copy(alpha = .55f))
                                ),
                                CircleShape
                            )
                            .border(1.dp, Color(0xFF79B1FF).copy(alpha = .72f), CircleShape)
                    )
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        items.forEachIndexed { index, item ->
                            val selected = index == selectedIndex
                            val scale by animateFloatAsState(
                                targetValue = if (selected) 1.13f else 1f,
                                animationSpec = tween(320, easing = FastOutSlowInEasing),
                                label = "navScale$index"
                            )
                            Box(
                                Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    nav.navigate(item.route) {
                                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) Color(0xFFEAF2FF) else Color(0xFF8FA7D0),
                                    modifier = Modifier.size(25.dp).scale(scale).then(if (selected) Modifier.shadow(13.dp, CircleShape, ambientColor = Color(0xFF168CFF).copy(alpha = .85f), spotColor = Color(0xFF4C8EFF).copy(alpha = .70f)) else Modifier)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "focus", modifier = Modifier.padding(padding)) {
            composable("focus") { FocusScreen(onInsightClick = { nav.navigate("insight") }) }
            composable("insight") { InsightScreen(onBack = { nav.popBackStack() }) }
            composable("habit") { HabitScreen() }
            composable("schedule") { ScheduleScreen() }
        }
    }
}
