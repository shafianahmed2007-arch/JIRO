package com.jiro.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import com.jiro.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PixelFont = FontFamily(Font(R.font.silkscreen_regular))
private val Night = Color(0xFF030712)
private val Panel = Color(0xFF0D1424)
private val Muted = Color(0xFF858DA2)
private val Blue = Color(0xFF628CF8)
private val BrightBlue = Color(0xFF8DB2FF)
private val Line = Color(0xFF27334B)

@Composable
fun WelcomeScreen(
    onSubmit: (isSignUp: Boolean, fullName: String, email: String, password: String, confirmPassword: String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onSocialSignIn: (String) -> Unit,
    loading: Boolean = false
) {
    var signUp by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    AuthBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (signUp) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp).clickable { signUp = false }
                    )
                }
            }

            Spacer(Modifier.height(if (signUp) 24.dp else 30.dp))
            Text(
                "JIRO",
                color = Color.White,
                fontFamily = PixelFont,
                fontWeight = FontWeight.Normal,
                fontSize = 34.sp,
                letterSpacing = 10.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A Product By ", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
                Text("B-Lab", color = Color(0xFFE5EAF5), fontSize = 11.sp, letterSpacing = 1.sp)
            }

            Spacer(Modifier.height(if (signUp) 34.dp else 40.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (signUp) "Create Your Account _" else "Welcome Back _",
                    color = Color(0xFFF4F6FC),
                    fontFamily = PixelFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (signUp) 18.sp else 20.sp,
                    letterSpacing = (-0.7).sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (signUp) "Build a calmer, more focused you." else "Let’s get you back on track.",
                    color = Muted,
                    fontSize = 15.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            if (signUp) {
                AuthInput("Full Name", Icons.Outlined.PersonOutline, value = fullName, onValueChange = { fullName = it }, keyboardType = KeyboardType.Text, imeAction = ImeAction.Next)
                Spacer(Modifier.height(10.dp))
            }
            AuthInput("Email address", Icons.Outlined.Email, value = email, onValueChange = { email = it }, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            Spacer(Modifier.height(14.dp))
            AuthInput(if (signUp) "Create Password" else "Password", Icons.Outlined.Lock, password = true, value = password, onValueChange = { password = it }, keyboardType = KeyboardType.Password, imeAction = if (signUp) ImeAction.Next else ImeAction.Done)
            if (signUp) {
                Spacer(Modifier.height(14.dp))
                AuthInput("Confirm Password", Icons.Outlined.Lock, password = true, value = confirmPassword, onValueChange = { confirmPassword = it }, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            } else {
                Box(Modifier.fillMaxWidth().padding(top = 13.dp), contentAlignment = Alignment.CenterEnd) {
                    Text("Forgot password?", color = Muted, fontSize = 12.sp, modifier = Modifier.clickable { onForgotPassword(email) })
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .shadow(14.dp, RoundedCornerShape(32.dp), ambientColor = Blue.copy(alpha = .25f))
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF8FB6FF), Color(0xFF496FD4), Color(0xFF15264D))))
                    .clickable(enabled = !loading) { onSubmit(signUp, fullName, email, password, confirmPassword) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    if (signUp) "Sign Up" else "Log In",
                    color = Color.White,
                    fontFamily = PixelFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(92.dp))
                Icon(Icons.Outlined.ArrowForward, null, tint = Color.White, modifier = Modifier.size(25.dp))
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f).height(1.dp).background(Line))
                Text("  or continue with  ", color = Muted, fontSize = 12.sp)
                Box(Modifier.weight(1f).height(1.dp).background(Line))
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                SocialCircle("f", Color(0xFFF4F6FC), onClick = { onSocialSignIn("Facebook") })
                SocialCircle("G", Color(0xFF4285F4), google = true, onClick = { onSocialSignIn("Google") })
            }
            Spacer(Modifier.height(34.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (signUp) "Already have an account?  " else "Don’t have an account?  ",
                    color = Muted,
                    fontSize = 12.sp
                )
                Text(
                    if (signUp) "Log In" else "Sign Up",
                    color = BrightBlue,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { signUp = !signUp }
                )
            }
        }
    }
}

@Composable
private fun AuthBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Night)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF315DBD).copy(alpha = .48f), Color.Transparent),
                    center = Offset(w * .05f, h * .08f),
                    radius = w * .75f
                ),
                radius = w * .75f,
                center = Offset(w * .05f, h * .08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF284DAD).copy(alpha = .42f), Color.Transparent),
                    center = Offset(w * 1.02f, h * .82f),
                    radius = w * .68f
                ),
                radius = w * .68f,
                center = Offset(w * 1.02f, h * .82f)
            )
            val top = Path().apply {
                moveTo(w * .78f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * .42f)
                cubicTo(w * .78f, h * .28f, w * .69f, h * .22f, w * .78f, 0f)
                close()
            }
            drawPath(top, Brush.linearGradient(listOf(Color(0xFF416DDA).copy(alpha = .55f), Color(0xFF0D1A3C).copy(alpha = .08f))))
            val lower = Path().apply {
                moveTo(0f, h * .80f)
                cubicTo(w * .18f, h * .72f, w * .20f, h * .90f, w * .44f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(lower, Brush.linearGradient(listOf(Color(0xFF315DC4).copy(alpha = .42f), Color.Transparent)))
            drawPath(top, Color(0xFF527CE0).copy(alpha = .28f), style = Stroke(width = 1.dp.toPx()))
        }
        content()
    }
}

@Composable
private fun AuthInput(
    hint: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    password: Boolean = false,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next
) {
    val focusManager = LocalFocusManager.current
    var visible by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF111A2D).copy(alpha = .94f), Color(0xFF080E1C).copy(alpha = .96f))))
            .border(1.dp, Color(0xFF34415A).copy(alpha = .62f), RoundedCornerShape(32.dp))
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD9E0EF), modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(25.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = { focusManager.clearFocus() }
            ),
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(hint, color = Muted, fontSize = 14.sp)
                    inner()
                }
            }
        )
        if (password) {
            Icon(
                if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                contentDescription = "Toggle password visibility",
                tint = Muted,
                modifier = Modifier.size(21.dp).clickable { visible = !visible }
            )
        }
    }
}

@Composable
private fun SocialCircle(label: String, tint: Color, google: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(Color(0xFF0D1424).copy(alpha = .9f))
            .border(1.dp, Color(0xFF34415A).copy(alpha = .7f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (google) {
            Text("G", color = Color(0xFF4285F4), fontSize = 27.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(label, color = tint, fontSize = 31.sp, fontWeight = FontWeight.Bold)
        }
    }
}
