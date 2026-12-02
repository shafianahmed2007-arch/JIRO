package com.jiro.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Timer
import androidx.navigation.compose.*
import com.jiro.app.ui.screens.*
import com.jiro.app.ui.theme.NavyBackground

private data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun JIRONavigation() {
    val nav = rememberNavController()
    var authenticated by remember { mutableStateOf(false) }
    var showGetStarted by remember { mutableStateOf(false) }

    if (!authenticated) {
        if (showGetStarted) {
            GetStartedScreen(onGetStarted = { authenticated = true })
        } else {
            WelcomeScreen(onContinue = { showGetStarted = true })
        }
        return
    }

    val items = listOf(
        NavItem("focus", "Focus", Icons.Rounded.Timer),
        NavItem("habit", "Habit", Icons.Rounded.BarChart),
        NavItem("schedule", "Schedule", Icons.Rounded.CalendarMonth)
    )

    Scaffold(
        containerColor = NavyBackground,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.fillMaxWidth().height(66.dp),
                containerColor = NavyBackground,
                contentColor = Color(0xFFEAF1FF),
                tonalElevation = 0.dp,
                windowInsets = WindowInsets(0.dp)
            ) {
                val current by nav.currentBackStackEntryAsState()
                val selected = current?.destination?.route

                items.forEach { item ->
                    NavigationBarItem(
                        selected = selected == item.route,
                        onClick = {
                            nav.navigate(item.route) {
                                popUpTo(nav.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFBBD4FF),
                            selectedTextColor = Color(0xFFEAF1FF),
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = Color(0xFF9AAED0),
                            unselectedTextColor = Color(0xFF9AAED0)
                        ),
                        icon = { val iconScale by animateFloatAsState(if (selected == item.route) 1.12f else 1f, animationSpec = tween(260), label = "navIconScale"); Icon(item.icon, null, modifier = Modifier.size(24.dp).scale(iconScale)) },
                        label = { Text(if (item.route == "habit") "Habit Track" else item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "focus",
            modifier = Modifier.padding(padding)
        ) {
            composable("focus") {
                FocusScreen()
            }

            composable("habit") {
                HabitScreen()
            }

            composable("schedule") {
                ScheduleScreen()
            }
        }
    }
}
