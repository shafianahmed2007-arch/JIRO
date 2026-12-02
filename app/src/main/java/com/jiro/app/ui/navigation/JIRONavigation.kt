package com.jiro.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import com.jiro.app.ui.screens.*
import com.jiro.app.ui.theme.NavyBackground
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Timer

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
        NavItem("focus", "Focus", Icons.Rounded.Timer),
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
                Modifier.fillMaxWidth().background(NavyBackground).padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().height(72.dp)
                        .background(Brush.verticalGradient(listOf(Color(0xCC0B1734), Color(0xB307122B))), RoundedCornerShape(38.dp))
                        .border(1.dp, Color(0xFF668DDA).copy(alpha = .24f), RoundedCornerShape(38.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    val slotWidth = maxWidth / 3
                    val indicatorX by animateDpAsState(
                        targetValue = slotWidth * selectedIndex + (slotWidth - 54.dp) / 2,
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        label = "navIndicatorPosition"
                    )
                    Box(
                        Modifier.offset(x = indicatorX).size(width = 54.dp, height = 42.dp).align(Alignment.TopStart)
                            .background(Brush.verticalGradient(listOf(Color(0xFF2865FF).copy(.34f), Color(0xFF173B91).copy(.22f))), CircleShape)
                            .border(1.dp, Color(0xFF78A8FF).copy(alpha = .30f), CircleShape)
                    )
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        items.forEachIndexed { index, item ->
                            val selected = index == selectedIndex
                            val iconScale by animateFloatAsState(if (selected) 1.10f else 1f, tween(300, easing = FastOutSlowInEasing), label = "navIconScale$index")
                            Column(
                                Modifier.weight(1f).fillMaxHeight().clickable {
                                    nav.navigate(item.route) {
                                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(item.icon, contentDescription = item.label, tint = if (selected) Color(0xFFDCE9FF) else Color(0xFF8FA7D0), modifier = Modifier.size(23.dp).scale(iconScale))
                                Spacer(Modifier.height(4.dp))
                                Text(item.label, color = if (selected) Color(0xFFEAF2FF) else Color(0xFF8FA7D0), fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "focus", modifier = Modifier.padding(padding)) {
            composable("focus") { FocusScreen() }
            composable("habit") { HabitScreen() }
            composable("schedule") { ScheduleScreen() }
        }
    }
}
