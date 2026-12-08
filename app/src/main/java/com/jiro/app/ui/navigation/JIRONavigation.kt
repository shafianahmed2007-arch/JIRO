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
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.util.UUID
import android.widget.Toast
import kotlinx.coroutines.launch
import com.jiro.app.data.auth.SupabaseAuthRepository
import com.jiro.app.data.auth.SignUpResult
import com.jiro.app.data.repository.JiroCloudDataRepository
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
    val context = LocalContext.current
    val authRepository = remember { SupabaseAuthRepository(context.applicationContext) }
    val cloudRepository = remember { JiroCloudDataRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val googleWebClientId = "YOUR_GOOGLE_WEB_CLIENT_ID.apps.googleusercontent.com"
    var authenticated by remember { mutableStateOf(false) }
    var showGetStarted by remember { mutableStateOf(false) }
    var restoringSession by remember { mutableStateOf(true) }
    var authLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        authenticated = authRepository.restoreSession()
        restoringSession = false
    }

    DisposableEffect(authenticated) {\n        if (!authenticated) return@DisposableEffect onDispose { }\n        val history = context.getSharedPreferences("jiro_focus_history", android.content.Context.MODE_PRIVATE)\n        val streak = context.getSharedPreferences("jiro_focus_streak", android.content.Context.MODE_PRIVATE)\n        val schedules = context.getSharedPreferences("jiro_schedules", android.content.Context.MODE_PRIVATE)\n        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->\n            scope.launch { runCatching { cloudRepository.syncLocalChanges() } }\n        }\n        history.registerOnSharedPreferenceChangeListener(listener)\n        streak.registerOnSharedPreferenceChangeListener(listener)\n        schedules.registerOnSharedPreferenceChangeListener(listener)\n        onDispose {\n            history.unregisterOnSharedPreferenceChangeListener(listener)\n            streak.unregisterOnSharedPreferenceChangeListener(listener)\n            schedules.unregisterOnSharedPreferenceChangeListener(listener)\n        }\n    }\n\n    if (!authenticated) {
        when {
            restoringSession -> Box(Modifier.fillMaxSize().background(NavyBackground))
            showGetStarted -> GetStartedScreen(onGetStarted = { authenticated = true })
            else -> WelcomeScreen(
                loading = authLoading,
                onSubmit = { isSignUp, fullName, email, password, confirmPassword ->
                    val cleanEmail = email.trim()
                    when {
                        cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                            Toast.makeText(context, "Enter a valid email address.", Toast.LENGTH_SHORT).show()
                        password.length < 6 ->
                            Toast.makeText(context, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                        isSignUp && fullName.isBlank() ->
                            Toast.makeText(context, "Enter your full name.", Toast.LENGTH_SHORT).show()
                        isSignUp && password != confirmPassword ->
                            Toast.makeText(context, "Passwords do not match.", Toast.LENGTH_SHORT).show()
                        else -> scope.launch {
                            authLoading = true
                            try {
                                if (isSignUp) {
                                    when (authRepository.signUp(fullName, cleanEmail, password)) {
                                        SignUpResult.SignedIn -> {
                                            Toast.makeText(context, "Account created successfully.", Toast.LENGTH_LONG).show()
                                            showGetStarted = true
                                        }
                                        SignUpResult.EmailConfirmationRequired ->
                                            Toast.makeText(context, "Account created, but no session was returned. Please log in.", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    authRepository.signIn(cleanEmail, password)
                                    Toast.makeText(context, "Login successful.", Toast.LENGTH_SHORT).show()
                                    showGetStarted = true
                                }
                            } catch (error: Exception) {
                                Toast.makeText(context, error.message ?: "Authentication failed. Try again.", Toast.LENGTH_LONG).show()
                            } finally {
                                authLoading = false
                            }
                        }
                    }
                },
                onForgotPassword = { email ->
                    val cleanEmail = email.trim()
                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                        Toast.makeText(context, "Enter your email address first.", Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            try {
                                authRepository.sendPasswordReset(cleanEmail)
                                Toast.makeText(context, "Password reset email sent. Check your inbox.", Toast.LENGTH_LONG).show()
                            } catch (error: Exception) {
                                Toast.makeText(context, error.message ?: "Could not send reset email.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                onSocialSignIn = { provider ->
                    if (provider.equals("Google", ignoreCase = true)) {
                        scope.launch {
                            authLoading = true
                            try {
                                check(!googleWebClientId.startsWith("YOUR_")) {
                                    "Google OAuth is not configured yet. Add the Web Client ID in JIRONavigation.kt."
                                }
                                val rawNonce = UUID.randomUUID().toString()
                                val hashedNonce = MessageDigest.getInstance("SHA-256")
                                    .digest(rawNonce.toByteArray(Charsets.UTF_8))
                                    .joinToString("") { "%02x".format(it) }
                                val credentialManager = CredentialManager.create(context)
                                suspend fun getGoogleCredential(authorizedOnly: Boolean): GoogleIdTokenCredential {
                                    val option = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(authorizedOnly)
                                        .setServerClientId(googleWebClientId)
                                        .setNonce(hashedNonce)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(option)
                                        .build()
                                    val result = credentialManager.getCredential(request = request, context = context)
                                    val credential = result.credential
                                    check(credential is CustomCredential &&
                                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                        "Google did not return a valid sign-in credential."
                                    }
                                    return GoogleIdTokenCredential.createFrom(credential.data)
                                }
                                val googleCredential = try {
                                    getGoogleCredential(true)
                                } catch (_: NoCredentialException) {
                                    getGoogleCredential(false)
                                }
                                authRepository.signInWithGoogleIdToken(googleCredential.idToken, rawNonce)
                                Toast.makeText(context, "Google login successful.", Toast.LENGTH_SHORT).show()
                                runCatching { cloudRepository.migrateAndPull() }
                                showGetStarted = true
                            } catch (error: Exception) {
                                Toast.makeText(context, error.message ?: "Google sign-in failed.", Toast.LENGTH_LONG).show()
                            } finally {
                                authLoading = false
                            }
                        }
                    } else {
                        Toast.makeText(context, "$provider sign-in is not configured yet.", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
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
