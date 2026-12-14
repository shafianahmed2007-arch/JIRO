package com.jiro.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.outlined.Home

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun JIRONavigation() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val authRepository = remember { SupabaseAuthRepository(context.applicationContext) }
    val cloudRepository = remember { JiroCloudDataRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val googleWebClientId = "798394845710-q6h4rnenn8noctvktk09em4817lo2n8a.apps.googleusercontent.com"
    var authenticated by remember { mutableStateOf(false) }
    var showGetStarted by remember { mutableStateOf(false) }
    var restoringSession by remember { mutableStateOf(true) }
    var authLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        authenticated = authRepository.restoreSession()
        restoringSession = false
    }

    DisposableEffect(authenticated) {
        if (!authenticated) return@DisposableEffect onDispose { }
        val history = context.getSharedPreferences("jiro_focus_history", android.content.Context.MODE_PRIVATE)
        val streak = context.getSharedPreferences("jiro_focus_streak", android.content.Context.MODE_PRIVATE)
        val schedules = context.getSharedPreferences("jiro_schedules", android.content.Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            scope.launch { runCatching { cloudRepository.syncLocalChanges() } }
        }
        history.registerOnSharedPreferenceChangeListener(listener)
        streak.registerOnSharedPreferenceChangeListener(listener)
        schedules.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            history.unregisterOnSharedPreferenceChangeListener(listener)
            streak.unregisterOnSharedPreferenceChangeListener(listener)
            schedules.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    if (!authenticated) {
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
    } else {

    val items = listOf(
        NavItem("focus", "Focus", Icons.Outlined.Home),
        NavItem("habit", "Habit Track", Icons.Rounded.BarChart),
        NavItem("schedule", "Scheduling", Icons.Rounded.CalendarMonth),
        NavItem("profile", "Profile", Icons.Rounded.Person)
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
                    val slotWidth = maxWidth / 4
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
            composable("profile") {
                ProfileScreen(repository = authRepository, onLogout = {
                    scope.launch {
                        runCatching { authRepository.signOut() }
                        authenticated = false
                        showGetStarted = false
                        nav.navigate("focus") { popUpTo(nav.graph.startDestinationId) { inclusive = true } }
                    }
                })
            }
        }
    }
    }
}


@Composable
private fun ProfileScreen(repository: SupabaseAuthRepository, onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var providerMenu by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("home") }

    LaunchedEffect(Unit) {
        runCatching { repository.getCurrentUser() }.onSuccess {
            user = it
            val metadata = it.optJSONObject("user_metadata")
            fullName = metadata?.optString("full_name").orEmpty()
                .ifBlank { it.optString("email").substringBefore("@") }
            username = metadata?.optString("username").orEmpty()
        }.onFailure {
            Toast.makeText(context, it.message ?: "Could not load profile.", Toast.LENGTH_LONG).show()
        }
        loading = false
    }

    val email = user?.optString("email").orEmpty()
    val userId = user?.optString("id").orEmpty()
    val provider = user?.optJSONObject("app_metadata")?.optString("provider")
        .orEmpty().ifBlank { "Email" }
    val panel = Color(0xB3101D3A)
    val line = Color(0xFF263B68)
    val accent = Color(0xFF78A5FF)

    if (page == "home") {
        Box(Modifier.fillMaxSize().background(Color(0xFF020716))) {
            ProfileSpaceBackground()
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("·JIRO", color = Color(0xFFEAF1FF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.Start))
                Spacer(Modifier.height(34.dp))
                Box(Modifier.size(116.dp)
                    .background(Brush.radialGradient(listOf(Color(0xFF397DFF).copy(alpha = .28f), Color.Transparent)), CircleShape)
                    .border(1.dp, accent.copy(alpha = .75f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, contentDescription = "Default profile picture",
                        tint = accent, modifier = Modifier.size(66.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text(fullName.ifBlank { if (loading) "Loading profile…" else "JIRO User" },
                    color = Color.White, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(if (username.isNotBlank()) "@$username" else email,
                    color = accent, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(24.dp))
                Box {
                    Row(Modifier.fillMaxWidth(.86f).background(panel, RoundedCornerShape(40.dp))
                        .border(1.dp, line, RoundedCornerShape(40.dp)).clickable { providerMenu = true }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Text(if (provider.equals("google", true)) "G" else "•",
                            color = Color(0xFF4285F4), fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Text("Signed in with $provider", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(10.dp))
                        Text("⌄", color = accent, style = MaterialTheme.typography.titleLarge)
                    }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        DropdownMenuItem(text = { Text("$provider · Connected") }, onClick = { providerMenu = false })
                        DropdownMenuItem(text = { Text("Facebook · Coming soon") }, onClick = { providerMenu = false })
                    }
                }
                Spacer(Modifier.height(28.dp))
                ProfileOption(Icons.Rounded.Person, "Account Information", "Name, username & more") { editing = true }
                Spacer(Modifier.height(12.dp))
                ProfileOption(Icons.Rounded.Security, "Privacy & Security Terms", null) {
                    page = "privacy"
                }
                Spacer(Modifier.height(12.dp))
                ProfileOption(Icons.Rounded.Info, "About JIRO", "Version 1.0.0") {
                    page = "about"
                }
                Spacer(Modifier.height(34.dp))
                Row(Modifier.fillMaxWidth(.72f).background(panel, RoundedCornerShape(40.dp))
                    .border(1.dp, line, RoundedCornerShape(40.dp)).clickable { onLogout() }
                    .padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(12.dp))
                    Text("Log Out", color = accent, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    } else {
        val isPrivacy = page == "privacy"
        val pageTitle = if (isPrivacy) "Privacy & Security" else "About JIRO"
        val body = if (isPrivacy) {
            "At JIRO, we take the privacy and security of our users and their account information seriously. We use Supabase Authentication to manage sign-in and account sessions, and information is transmitted through encrypted HTTPS connections. Access to account information is limited to the authenticated services and operations needed to provide the app’s features. We aim to collect and process only the information required to operate and improve JIRO, such as account details and the data you choose to save in the app. Your password is handled by the authentication provider and is not displayed in your profile. Never share your password or sign-in codes with anyone. Some information may be processed by service providers that help us operate authentication, hosting, and data storage. No internet-connected service can honestly guarantee that information is impossible for anyone to access; we work to use appropriate safeguards and access controls, and we will continue improving them as JIRO develops. If you have a question about your account or privacy, contact the JIRO team through the official support channel."
        } else {
            "JIRO is a productivity companion created to help people build focus, maintain consistent habits, and organize their schedules in one calm, connected space. The app brings together Focus tools, Habit Track, and Scheduling to support steady progress without unnecessary complexity. JIRO is a product by B-Lab, built around the idea that useful technology should feel clear, thoughtful, and dependable. We are continuing to develop the experience, improve reliability, and add features based on real user needs. Thank you for being part of the early JIRO journey.\n\nApp version: 1.0.0\nProduct: JIRO\nParent team: B-Lab"
        }

        Column(
            Modifier.fillMaxSize().background(NavyBackground).statusBarsPadding()
                .navigationBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            TextButton(onClick = { page = "home" }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) {
                Text("‹  Back to Profile", color = accent, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(12.dp))
            Text(pageTitle, color = Color.White, style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(24.dp))
                .border(1.dp, line, RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text(body, color = Color(0xFFD8E3F8), style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 25.sp)
            }
            Spacer(Modifier.height(24.dp))
            if (!isPrivacy) {
                Text("JIRO  •  1.0.0", color = Color(0xFF91A9D8), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { Text("Account Information") },
            text = {
                Column {
                    Text("User ID", style = MaterialTheme.typography.labelMedium, color = accent)
                    Text(userId.ifBlank { if (loading) "Loading…" else "Unavailable" }, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it },
                        label = { Text("Full name") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = username, onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
                        label = { Text("Username") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Text("Email: $email", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fullName.isBlank() || username.isBlank()) {
                        Toast.makeText(context, "Name and username are required.", Toast.LENGTH_SHORT).show()
                    } else scope.launch {
                        saving = true
                        runCatching { repository.updateProfile(fullName.trim(), username.trim()) }
                            .onSuccess { user = it; editing = false; Toast.makeText(context, "Profile updated.", Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, it.message ?: "Update failed.", Toast.LENGTH_LONG).show() }
                        saving = false
                    }
                }, enabled = !saving) { Text(if (saving) "Saving…" else "Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }, enabled = !saving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileOption(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color(0xB3101D3A), RoundedCornerShape(24.dp))
        .border(1.dp, Color(0xFF263B68), RoundedCornerShape(24.dp))
        .clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFF6F9FFF), modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, color = Color(0xFF91A9D8), style = MaterialTheme.typography.bodyMedium)
        }
        Text("›", color = Color(0xFF78A5FF), style = MaterialTheme.typography.headlineLarge)
    }
}



@Composable
private fun ProfileSpaceBackground() {
    val transition = rememberInfiniteTransition(label = "profileSpace")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "particleDrift"
    )
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "planetGlow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020716))
    ) {
        Box(
            modifier = Modifier
                .size(330.dp)
                .align(Alignment.TopEnd)
                .offset(x = 112.dp, y = 82.dp)
                .shadow(36.dp, CircleShape, ambientColor = Color(0xFF286DFF).copy(alpha = glow))
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF16366F),
                            Color(0xFF07142F),
                            Color(0xFF020716)
                        )
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF78AFFF).copy(alpha = glow),
                            Color(0xFF173D8A).copy(alpha = 0.25f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        val particlePositions = listOf(
            0 to 150, 42 to 260, 105 to 390, 185 to 175,
            245 to 330, 285 to 520, 65 to 610, 205 to 720,
            12 to 850, 155 to 960, 270 to 1080, 90 to 1190
        )
        particlePositions.forEachIndexed { index, point ->
            val drift = if (index % 2 == 0) phase * 18f else -phase * 18f
            Box(
                modifier = Modifier
                    .offset(x = (point.first.toFloat() + drift).dp, y = point.second.dp)
                    .size(if (index % 3 == 0) 3.dp else 2.dp)
                    .shadow(5.dp, CircleShape, ambientColor = Color(0xFF75A9FF).copy(alpha = glow))
                    .background(Color(0xFFB8D4FF).copy(alpha = 0.25f + glow * 0.45f), CircleShape)
            )
        }
    }
}

