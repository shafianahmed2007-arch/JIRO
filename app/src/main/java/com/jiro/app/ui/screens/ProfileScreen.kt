package com.jiro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.jiro.app.ui.theme.NavyBackground

private val ProfileBlue = Color(0xFF4F86FF)
private val ProfileText = Color(0xFFF1F5FF)
private val ProfileMuted = Color(0xFF91A8D0)
private val ProfileCard = Color(0x99101C38)

@Composable
fun ProfileScreen(
    userId: String,
    email: String,
    fullName: String,
    username: String,
    provider: String,
    loading: Boolean,
    onSave: suspend (String, String) -> Unit,
    onLogout: () -> Unit
) {
    var name by remember(fullName) { mutableStateOf(fullName) }
    var handle by remember(username) { mutableStateOf(username) }
    var editing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().background(NavyBackground).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("PROFILE", color = ProfileText, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(104.dp).shadow(22.dp, CircleShape, ambientColor = ProfileBlue.copy(alpha = .65f), spotColor = ProfileBlue.copy(alpha = .55f))
                .background(Brush.radialGradient(listOf(Color(0xFF244FAD), Color(0xFF101D3D), Color(0xFF071126))), CircleShape)
                .border(1.5.dp, ProfileBlue.copy(alpha = .8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Person, null, tint = Color(0xFF8DB4FF), modifier = Modifier.size(58.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(name.ifBlank { "JIRO User" }, color = ProfileText, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        Text(if (handle.isNotBlank()) "@$handle" else email, color = ProfileMuted, fontSize = 14.sp)
        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.fillMaxWidth().background(ProfileCard, RoundedCornerShape(28.dp))
                .border(1.dp, Color(0xFF4667A8).copy(alpha = .32f), RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.AccountCircle, null, tint = ProfileBlue, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Signed in with $provider", color = ProfileText, fontSize = 15.sp)
                Text("Your connected sign-in method", color = ProfileMuted, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.ExpandMore, null, tint = ProfileBlue)
        }
        Spacer(Modifier.height(18.dp))
        ProfileActionCard("Account Information", "Name, username & more", Icons.Rounded.Person, "Edit") {
            editing = !editing
        }
        if (editing) {
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().background(ProfileCard, RoundedCornerShape(22.dp))
                    .border(1.dp, Color(0xFF4667A8).copy(alpha = .30f), RoundedCornerShape(22.dp)).padding(16.dp)
            ) {
                Text("Full name", color = ProfileMuted, fontSize = 12.sp)
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = profileFieldColors())
                Spacer(Modifier.height(8.dp))
                Text("Username", color = ProfileMuted, fontSize = 12.sp)
                OutlinedTextField(value = handle, onValueChange = { handle = it.filter { c -> c.isLetterOrDigit() || c == '_' }.take(24) }, singleLine = true, prefix = { Text("@", color = ProfileMuted) }, modifier = Modifier.fillMaxWidth(), colors = profileFieldColors())
                Spacer(Modifier.height(8.dp))
                Text("Email address", color = ProfileMuted, fontSize = 12.sp)
                Text(email, color = ProfileText, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            saving = true
                            message = null
                            try {
                                onSave(name, handle)
                                message = "Profile updated."
                                editing = false
                            } catch (e: Exception) { message = e.message ?: "Could not update profile." }
                            finally { saving = false }
                        }
                    },
                    enabled = !saving && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF214A9D)),
                    shape = CircleShape
                ) { Text(if (saving) "Saving..." else "Save Changes") }
            }
        }
        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(message!!, color = ProfileMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        ProfileActionCard("Privacy & Security Terms", "How JIRO protects account data", Icons.Rounded.Security, "Read") {
            message = "JIRO uses encrypted connections and access-controlled services to protect account information. Authentication tokens are protected on your device, and account data is handled by the services required to operate JIRO. No online service can promise that data is inaccessible to everyone; we work to limit access and protect information."
        }
        Spacer(Modifier.height(16.dp))
        ProfileActionCard("About JIRO", "Version 1.0.0", Icons.Rounded.Info, " ") { }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().background(ProfileCard, RoundedCornerShape(22.dp))
                .border(1.dp, Color(0xFF4667A8).copy(alpha = .28f), RoundedCornerShape(22.dp)).padding(16.dp)
        ) {
            Text("Account ID", color = ProfileMuted, fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            Text(userId.ifBlank { if (loading) "Loading..." else "Unavailable" }, color = ProfileText, fontSize = 11.sp)
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(.72f).height(54.dp),
            shape = CircleShape,
            border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.horizontalGradient(listOf(ProfileBlue.copy(alpha = .55f), ProfileBlue.copy(alpha = .22f)))),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ProfileBlue)
        ) {
            Icon(Icons.Rounded.Logout, null)
            Spacer(Modifier.width(10.dp))
            Text("Log Out", fontSize = 15.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("JIRO  •  1.0.0", color = ProfileMuted.copy(alpha = .65f), fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ProfileActionCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(ProfileCard, RoundedCornerShape(24.dp))
            .border(1.dp, Color(0xFF4667A8).copy(alpha = .32f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = ProfileBlue, modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = ProfileText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = ProfileMuted, fontSize = 12.sp)
        }
        Text(action, color = ProfileBlue, fontSize = 12.sp)
        Spacer(Modifier.width(5.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = ProfileBlue)
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ProfileText,
    unfocusedTextColor = ProfileText,
    focusedBorderColor = ProfileBlue,
    unfocusedBorderColor = Color(0xFF344A75),
    focusedLabelColor = ProfileBlue,
    unfocusedLabelColor = ProfileMuted,
    cursorColor = ProfileBlue
)
