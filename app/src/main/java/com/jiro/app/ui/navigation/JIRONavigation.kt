package com.jiro.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.jiro.app.R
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
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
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
    val prefs = remember { context.getSharedPreferences("jiro_profile_ui", android.content.Context.MODE_PRIVATE) }
    var user by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var page by remember { mutableStateOf("home") }
    var photoUri by remember { mutableStateOf(prefs.getString("profile_photo_uri", null)) }
    val imagePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
            prefs.edit().putString("profile_photo_uri", photoUri).apply()
        }
    }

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
    val provider = user?.optJSONObject("app_metadata")?.optString("provider")
        .orEmpty().ifBlank { "Email" }
    val panel = Color(0xB30A1732)
    val line = Color(0xFF20365F)
    val accent = Color(0xFF78A5FF)
    val titleFont = FontFamily(Font(R.font.silkscreen_regular))

    Box(Modifier.fillMaxSize().background(Color(0xFF020716))) {
        ProfileSpaceBackground()
        when (page) {
            "home" -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("·JIRO", color = Color(0xFFEAF1FF), fontFamily = titleFont,
                        fontSize = 18.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.Start))
                    Spacer(Modifier.height(34.dp))
                    ProfileAvatar(photoUri, 116.dp) { imagePicker.launch(arrayOf("image/*")) }
                    Spacer(Modifier.height(18.dp))
                    Text(fullName.ifBlank { if (loading) "Loading profile…" else "JIRO User" },
                        color = Color.White, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold)
                    Text(if (username.isNotBlank()) "@$username" else email,
                        color = accent, fontFamily = titleFont, fontSize = 9.sp)
                    Spacer(Modifier.height(32.dp))
                    ProfileOption(Icons.Rounded.Person, "Account Information", "Name, username & more") { page = "account" }
                    Spacer(Modifier.height(12.dp))
                    ProfileOption(Icons.Rounded.Security, "Privacy & Security Terms", null) { page = "privacy" }
                    Spacer(Modifier.height(12.dp))
                    ProfileOption(Icons.Rounded.Info, "About JIRO", "Version 1.0.0") { page = "about" }
                    Spacer(Modifier.height(34.dp))
                    Row(Modifier.fillMaxWidth(.72f).background(panel, RoundedCornerShape(40.dp))
                        .border(1.dp, line, RoundedCornerShape(40.dp)).clickable { onLogout() }
                        .padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(12.dp))
                        Text("Log Out", color = accent, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }
            "account" -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileBackButton { page = "home" }
                        Spacer(Modifier.width(14.dp))
                        Text("·JIRO", color = Color.White, fontFamily = titleFont, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(28.dp))
                    Column(Modifier.fillMaxWidth().background(
                        Brush.verticalGradient(listOf(Color(0xE6102144), Color(0xE607122B))),
                        RoundedCornerShape(34.dp)
                    ).border(1.dp, Color(0xFF4389FF), RoundedCornerShape(34.dp))
                        .padding(horizontal = 22.dp, vertical = 22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileAvatar(photoUri, 78.dp) { imagePicker.launch(arrayOf("image/*")) }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Account Information", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                                Text("Your account details in JIRO", color = accent, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        HorizontalDivider(color = line)
                        Spacer(Modifier.height(18.dp))
                        Text("PROFILE PHOTO", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color(0x80101F3D)).clickable { imagePicker.launch(arrayOf("image/*")) }
                            .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AddAPhoto, null, tint = accent, modifier = Modifier.size(25.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Upload profile image", color = Color.White, fontSize = 14.sp)
                                Text("Choose a photo from your device", color = Color(0xFF91A9D8), fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        ProfileEditField("Name", fullName, { fullName = it })
                        Spacer(Modifier.height(14.dp))
                        ProfileEditField("Username", username, {
                            username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24)
                        })
                        Spacer(Modifier.height(14.dp))
                        Text("EMAIL ADDRESS", color = accent, fontSize = 10.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(email.ifBlank { "Not available" }, color = Color.White, fontSize = 14.sp)
                        Spacer(Modifier.height(22.dp))
                        HorizontalDivider(color = line)
                        Spacer(Modifier.height(16.dp))
                        Text("SIGN-IN METHODS", color = accent, fontSize = 10.sp, letterSpacing = 1.4.sp)
                        Spacer(Modifier.height(10.dp))
                        ProviderRow("Google", "G", provider.equals("google", true), Color(0xFF4285F4))
                        Spacer(Modifier.height(9.dp))
                        ProviderRow("Facebook", "f", provider.equals("facebook", true), Color(0xFF1877F2))
                        Text(
                            "Google and Facebook account linking are not enabled yet. Your current sign-in method is $provider.",
                            color = Color(0xFF91A9D8), fontSize = 10.sp, lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = {
                                if (fullName.isBlank() || username.isBlank()) {
                                    Toast.makeText(context, "Name and username are required.", Toast.LENGTH_SHORT).show()
                                } else scope.launch {
                                    saving = true
                                    runCatching { repository.updateProfile(fullName.trim(), username.trim()) }
                                        .onSuccess {
                                            user = it
                                            Toast.makeText(context, "Account information updated.", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Update failed.", Toast.LENGTH_LONG).show()
                                        }
                                    saving = false
                                }
                            },
                            enabled = !saving && !loading,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B55C9))
                        ) { Text(if (saving) "Saving…" else "Save Changes", color = Color.White) }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            "privacy" -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileBackButton { page = "home" }
                        Spacer(Modifier.width(14.dp))
                        Text("·JIRO", color = Color.White, fontFamily = titleFont, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(54.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(150.dp).background(
                            Brush.radialGradient(listOf(Color(0xFF164BB8).copy(alpha = .42f), Color.Transparent)),
                            CircleShape
                        ), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Security, null, tint = Color(0xFF69A5FF), modifier = Modifier.size(94.dp))
                        }
                    }
                    Text("Privacy & Security", color = Color.White, fontFamily = titleFont,
                        fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                    Text("Your privacy matters to us.", color = accent, fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 34.dp))
                    PrivacyInfoCard(Icons.Rounded.Person, "Your Data, Our Priority",
                        "We collect the information needed to provide JIRO features, such as account details and data you choose to save.")
                    Spacer(Modifier.height(14.dp))
                    PrivacyInfoCard(Icons.Rounded.VisibilityOff, "No Tracking, No Ads",
                        "JIRO is designed as an ad-free experience. We do not use your focus or habit data to target advertisements.")
                    Spacer(Modifier.height(14.dp))
                    PrivacyInfoCard(Icons.Rounded.Security, "Security & Privacy",
                        "Your account is protected by Supabase authentication and encrypted connections. No online service can guarantee absolute security.")
                    Spacer(Modifier.height(30.dp))
                    Text("Overview", color = Color.White, fontFamily = titleFont, fontSize = 16.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(
                        "At JIRO, we respect your privacy. Your account and saved information should remain under your control. We use the information needed to operate the app and provide its features. We do not sell personal information for advertising.",
                        color = Color(0xFF9FB2D7), fontSize = 14.sp, lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 20.dp)
                    )
                    Text("JIRO  •  Version 1.0.0", color = accent, fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                }
            }
            else -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProfileBackButton { page = "home" }
                        Spacer(Modifier.width(14.dp))
                        Text("About JIRO", color = Color.White, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(105.dp))
                    Text("J", color = Color(0xFF3D91FF), fontFamily = titleFont, fontSize = 100.sp,
                        modifier = Modifier.shadow(22.dp, CircleShape, ambientColor = Color(0xFF167BFF)))
                    Spacer(Modifier.height(22.dp))
                    Text("About JIRO", color = Color.White, fontFamily = titleFont, fontSize = 23.sp)
                    Text("Focus Better, Live Better", color = accent, fontSize = 16.sp,
                        modifier = Modifier.padding(top = 14.dp))
                    Spacer(Modifier.height(66.dp))
                    Text(
                        "JIRO is a productivity and focus companion app, designed to help you stay away from distractions, build better habits, and achieve more.",
                        color = Color(0xFFA6B8DA), fontSize = 16.sp, lineHeight = 25.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(62.dp))
                    Text("Built by B Lab, powered by Purpose.", color = Color(0xFFA6B8DA), fontSize = 14.sp)
                    Spacer(Modifier.height(66.dp))
                    Column(Modifier.fillMaxWidth(.72f).clip(RoundedCornerShape(40.dp))
                        .background(panel).border(1.dp, line, RoundedCornerShape(40.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Version", color = accent, fontSize = 13.sp)
                        Text("1.0.0", color = Color.White, fontSize = 19.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(uri: String?, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(uri) {
        uri?.let { savedUri ->
            runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(savedUri))?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF07152F))
        .border(1.dp, Color(0xFF4C91FF), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = "Profile photo",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.Person, contentDescription = "Upload profile photo",
                tint = Color(0xFF65A2FF), modifier = Modifier.size(size * .56f))
        }
        Box(Modifier.align(Alignment.BottomEnd).size(27.dp).background(Color(0xFF174FC1), CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AddAPhoto, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun ProfileEditField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(label.uppercase(), color = Color(0xFF78A5FF), fontSize = 10.sp, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value, onValueChange = onValueChange, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF4D8FFF), unfocusedBorderColor = Color(0xFF263B68),
                cursorColor = Color(0xFF78A5FF)
            )
        )
    }
}

@Composable
private fun ProviderRow(label: String, mark: String, connected: Boolean, tint: Color) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(Color(0x80101F3D)).border(1.dp, Color(0xFF263B68), RoundedCornerShape(16.dp))
        .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(mark, color = tint, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(13.dp))
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(if (connected) "Connected" else "Not connected", color = if (connected) Color(0xFF83C9A0) else Color(0xFF91A9D8), fontSize = 11.sp)
    }
}

@Composable
private fun ProfileBackButton(onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x80101F3D))
        .border(1.dp, Color(0xFF263B68), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Text("‹", color = Color(0xFF78A5FF), fontSize = 32.sp)
    }
}

@Composable
private fun PrivacyInfoCard(icon: ImageVector, title: String, body: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Color(0xB3091731)).border(1.dp, Color(0xFF1D3158), RoundedCornerShape(24.dp))
        .padding(18.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(58.dp).background(Color(0xFF0B2455), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFF65A2FF), modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text(body, color = Color(0xFF9FB2D7), fontSize = 13.sp, lineHeight = 19.sp)
        }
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
    val motion = rememberInfiniteTransition(label = "profileAmbientMotion")
    val shapePhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "profileShapePhase"
    )

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF102F91).copy(alpha = .35f), Color.Transparent),
                Offset(w * .5f, h * .28f), w * .78f
            ),
            w * .78f, Offset(w * .5f, h * .28f)
        )
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF09245F).copy(alpha = .26f), Color.Transparent),
                Offset(w, h), w * .72f
            ),
            w * .72f, Offset(w, h)
        )

        // Same subtle geometric ambient motion used by the Focus screen.
        drawCircle(
            Color(0xFF568BFF).copy(alpha = .045f),
            radius = w * .24f,
            center = Offset(w * (.94f - .075f * shapePhase), h * (.20f + .055f * shapePhase)),
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            Color(0xFF568BFF).copy(alpha = .035f),
            radius = w * .34f,
            center = Offset(w * (.96f - .035f * shapePhase), h * (.18f + .025f * shapePhase)),
            style = Stroke(width = 1.dp.toPx())
        )
        rotate(degrees = shapePhase * 42f, pivot = Offset(w * .16f, h * .58f)) {
            drawRoundRect(
                Color(0xFF6C9DFF).copy(alpha = .035f),
                topLeft = Offset(w * .05f, h * .48f),
                size = androidx.compose.ui.geometry.Size(w * .22f, w * .22f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        drawRoundRect(
            Color(0xFF6C9DFF).copy(alpha = .03f),
            topLeft = Offset(w * (.76f + .065f * shapePhase), h * (.66f - .055f * shapePhase)),
            size = androidx.compose.ui.geometry.Size(w * .15f, w * .15f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Floating dust particles drift slowly, matching Focus.
        repeat(14) { i ->
            val seed = i.toFloat()
            val baseX = ((i * 73 + 31) % 997) / 997f * w
            val baseY = ((i * 137 + 83) % 991) / 991f * h
            val phase = shapePhase * 6.283f + seed * 1.71f
            val x = baseX + kotlin.math.sin(phase * .72f) * (8.dp.toPx() + (i % 4) * 2.dp.toPx())
            val y = baseY + kotlin.math.cos(phase) * (19.dp.toPx() + (i % 5) * 3.dp.toPx())
            val pulse = .075f + ((kotlin.math.sin(phase * 1.35f) + 1f) * .045f)
            val radius = (1.2f + (i % 4) * .48f).dp.toPx()
            drawCircle(Color(0xFF9BC3FF).copy(alpha = pulse * .34f), radius = radius * 3.2f, center = Offset(x, y))
            drawCircle(Color(0xFFC5DDFF).copy(alpha = pulse), radius = radius, center = Offset(x, y))
            if (i % 5 == 0) {
                val tail = 7.dp.toPx() + (i % 3) * 2.dp.toPx()
                drawLine(
                    Color(0xFF8AB8FF).copy(alpha = pulse * .48f),
                    Offset(x - 1.dp.toPx(), y + tail),
                    Offset(x + 1.dp.toPx(), y - tail),
                    strokeWidth = .8.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }

        // Soft blue nebula glows, with no planets or large decorative objects.
        val glowShift = kotlin.math.sin(shapePhase * 6.283f) * 18.dp.toPx()
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF2D69FF).copy(alpha = .11f), Color.Transparent),
                Offset(w * .16f, h * .62f + glowShift), w * .24f
            ),
            radius = w * .24f,
            center = Offset(w * .16f, h * .62f + glowShift)
        )
    }
}

