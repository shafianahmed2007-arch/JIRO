package com.jiro.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.jiro.app.R
import kotlin.math.sin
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
                ProfileScreen(repository = authRep@Composable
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
            val meta = it.optJSONObject("user_metadata")
            fullName = meta?.optString("full_name").orEmpty().ifBlank { it.optString("email").substringBefore("@") }
            username = meta?.optString("username").orEmpty()
        }.onFailure { Toast.makeText(context, it.message ?: "Could not load profile.", Toast.LENGTH_LONG).show() }
        loading = false
    }
    val email = user?.optString("email").orEmpty()
    val userId = user?.optString("id").orEmpty()
    val provider = user?.optJSONObject("app_metadata")?.optString("provider").orEmpty().ifBlank { "Email" }
    val accent = Color(0xFF78A5FF)
    val panel = Color(0xB509142C)
    val pixel = remember { FontFamily(Font(R.font.silkscreen_regular)) }

    if (page == "home") {
        Box(Modifier.fillMaxSize().background(Color(0xFF020716))) {
            ProfileSpaceBackground()
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("·JIRO", color = Color(0xFFEAF1FF), fontFamily = pixel, fontSize = 19.sp,
                    letterSpacing = 1.5.sp, modifier = Modifier.align(Alignment.Start))
                Spacer(Modifier.height(28.dp))
                Box(
                    Modifier.size(116.dp).shadow(24.dp, CircleShape, ambientColor = Color(0xFF2478FF).copy(alpha = .8f))
                        .background(Brush.radialGradient(listOf(Color(0xFF0B2456), Color(0xFF050D21), Color(0xFF020716))), CircleShape)
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("J", color = accent, fontFamily = pixel, fontSize = 46.sp)
                    Text("▪", color = accent, fontSize = 15.sp, modifier = Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 24.dp))
                }
                Spacer(Modifier.height(15.dp))
                Text(fullName.ifBlank { if (loading) "Loading profile…" else "JIRO User" },
                    color = Color.White, fontFamily = pixel, fontSize = 14.sp, maxLines = 1)
                Spacer(Modifier.height(5.dp))
                Text(if (username.isNotBlank()) "@$username" else email,
                    color = Color(0xFF8FB4FF), fontFamily = pixel, fontSize = 8.sp, maxLines = 1)
                Spacer(Modifier.height(20.dp))
                Box {
                    Row(
                        Modifier.fillMaxWidth(.84f).background(panel, RoundedCornerShape(40.dp))
                            .border(1.dp, Color(0xFF314778), RoundedCornerShape(40.dp))
                            .clickable { providerMenu = true }.padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        when (provider.lowercase()) {
                            "google" -> GoogleMark(22.dp)
                            "facebook" -> FacebookMark(22.dp)
                            else -> Text("•", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Signed in with $provider", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.weight(1f))
                        Text("⌄", color = accent, fontSize = 24.sp)
                    }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        DropdownMenuItem(text = { Text(if (provider.equals("email", true)) "Email · Connected" else "Email · Sign-in option") }, onClick = { providerMenu = false })
                        DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically) {
                            GoogleMark(20.dp); Spacer(Modifier.width(10.dp)); Text(if (provider.equals("google", true)) "Google · Connected" else "Google · Sign-in option")
                        } }, onClick = { providerMenu = false })
                        DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically) {
                            FacebookMark(20.dp); Spacer(Modifier.width(10.dp)); Text("Facebook · Coming soon")
                        } }, onClick = { providerMenu = false })
                    }
                }
                Spacer(Modifier.height(28.dp))
                ProfileOption(Icons.Rounded.Person, "Account Information", "Name, username & more") { editing = true }
                Spacer(Modifier.height(12.dp))
                ProfileOption(Icons.Rounded.Security, "Privacy & Security Terms", null) { page = "privacy" }
                Spacer(Modifier.height(12.dp))
                ProfileOption(Icons.Rounded.Info, "About JIRO", "Version 1.0.0") { page = "about" }
                Spacer(Modifier.height(30.dp))
                Row(
                    Modifier.fillMaxWidth(.72f).background(panel, RoundedCornerShape(40.dp))
                        .border(1.dp, Color(0xFF314778), RoundedCornerShape(40.dp))
                        .clickable { onLogout() }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Logout, null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Log Out", color = accent, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    } else {
        val privacy = page == "privacy"
        val title = if (privacy) "Privacy & Security" else "About JIRO"
        val body = if (privacy) {
            "At JIRO, we take the privacy and security of our users and their account information seriously. We use Supabase Authentication to manage sign-in and account sessions, and information is transmitted through encrypted HTTPS connections. Access to account information is limited to the authenticated services and operations needed to provide the app’s features. We aim to collect and process only the information required to operate and improve JIRO, such as account details and the data you choose to save in the app. Your password is handled by the authentication provider and is not displayed in your profile. Some information may be processed by service providers that help us operate authentication, hosting, and data storage. No internet-connected service can honestly guarantee that information is impossible for anyone to access; we work to use appropriate safeguards and access controls."
        } else {
            "JIRO is a productivity companion created to help people build focus, maintain consistent habits, and organize their schedules in one calm, connected space. JIRO is a product by B-Lab, built around the idea that useful technology should feel clear, thoughtful, and dependable.\n\nApp version: 1.0.0\nProduct: JIRO\nParent team: B-Lab"
        }
        Column(Modifier.fillMaxSize().background(Color(0xFF020716)).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
            TextButton(onClick = { page = "home" }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) {
                Text("‹  Back to Profile", color = accent)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF263B68), RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text(body, color = Color(0xFFD8E3F8), style = MaterialTheme.typography.bodyLarge, lineHeight = 25.sp)
            }
            Spacer(Modifier.height(24.dp))
            if (!privacy) Text("JIRO  •  1.0.0", color = Color(0xFF91A9D8), style = MaterialTheme.typography.labelMedium)
        }
    }
    if (editing) {
        AlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { Text("Account Information") },
            text = { Column {
                Text("User ID", color = accent, style = MaterialTheme.typography.labelMedium)
                Text(userId.ifBlank { if (loading) "Loading…" else "Unavailable" }, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full name") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = username, onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
                    label = { Text("Username") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Text("Email: $email", style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { TextButton(onClick = {
                if (fullName.isBlank() || username.isBlank()) Toast.makeText(context, "Name and username are required.", Toast.LENGTH_SHORT).show()
                else scope.launch {
                    saving = true
                    runCatching { repository.updateProfile(fullName.trim(), username.trim()) }
                        .onSuccess { user = it; editing = false; Toast.makeText(context, "Profile updated.", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, it.message ?: "Update failed.", Toast.LENGTH_LONG).show() }
                    saving = false
                }
            }, enabled = !saving) { Text(if (saving) "Saving…" else "Save") } },
            dismissButton = { TextButton(onClick = { editing = false }, enabled = !saving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileSpaceBackground() {
    val transition = rememberInfiniteTransition(label = "profileSpace")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "spaceMotion")
    val glow by transition.animateFloat(.4f, .85f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "planetPulse")
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawCircle(Brush.radialGradient(listOf(Color(0xFF08265F).copy(alpha = .32f), Color.Transparent), Offset(w * .78f, h * .20f), w * .58f),
            w * .58f, Offset(w * .78f, h * .20f))
        val cx = w * .79f + sin(phase * 6.28f) * w * .012f
        val cy = h * .205f; val r = w * .43f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF2F73FF).copy(alpha = glow * .30f), Color.Transparent), Offset(cx, cy), r * 1.3f), r * 1.3f, Offset(cx, cy))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF102B62), Color(0xFF050D21), Color(0xFF020716)), Offset(cx - r * .2f, cy - r * .15f), r), r, Offset(cx, cy))
        drawCircle(Color(0xFF5B9CFF).copy(alpha = glow), r, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
        for (i in 0 until 34) {
            val bx = ((i * 73) % 997) / 997f
            val by = ((i * 191) % 991) / 991f
            val x = ((bx + phase * (if (i % 2 == 0) .018f else -.018f) + 1f) % 1f) * w
            val y = (by + sin(phase * 6.28f + i) * .012f).let { ((it + 1f) % 1f) * h }
            drawCircle(Color(0xFF9BC3FF).copy(alpha = .2f + (i % 4) * .12f), (1f + (i % 3) * .35f).dp.toPx(), Offset(x, y))
        }
    }
}

@Composable
private fun GoogleMark(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val sw = this.size.minDimension * .2f
        drawArc(Color(0xFF4285F4), -45f, 90f, false, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawArc(Color(0xFF34A853), 45f, 90f, false, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawArc(Color(0xFFFBBC05), 135f, 90f, false, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawArc(Color(0xFFEA4335), 225f, 90f, false, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawLine(Color(0xFF4285F4), Offset(size.width * .48f, size.height * .52f), Offset(size.width * .94f, size.height * .52f), sw)
    }
}

@Composable
private fun FacebookMark(size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Text("f", color = Color(0xFF1877F2), fontSize = (size.value * .95f).sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ProfileOption(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xB5101A36), Color(0xC9071026))), RoundedCornerShape(24.dp))
        .border(1.dp, Color(0xFF263B68).copy(alpha = .72f), RoundedCornerShape(24.dp))
        .clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color(0xFF6F9FFF), modifier = Modifier.size(32.dp))
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, color = Color(0xFF91A9D8), style = MaterialTheme.typography.bodyMedium)
        }
        Text("›", color = Color(0xFF78A5FF), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 8.dp))
    }
}
