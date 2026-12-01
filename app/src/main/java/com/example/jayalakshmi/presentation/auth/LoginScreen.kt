package com.example.jayalakshmi.presentation.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun LoginScreen(
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onLoginClick: (mobile: String, password: String) -> Unit = { _, _ -> }
) {
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Burgundy,
        unfocusedBorderColor = Color(0xFFE0D5C2),
        focusedLabelColor = Burgundy,
        unfocusedLabelColor = WarmGrey,
        cursorColor = Burgundy,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedTextColor = Charcoal,
        unfocusedTextColor = Charcoal
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp))
                .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 38.dp.toPx()
                val r = 6.dp.toPx()
                var y = step / 2
                var row = 0
                while (y < size.height) {
                    var x = step / 2 + if (row % 2 == 0) 0f else step / 2
                    while (x < size.width) {
                        val p = Path().apply {
                            moveTo(x, y - r)
                            lineTo(x + r, y)
                            lineTo(x, y + r)
                            lineTo(x - r, y)
                            close()
                        }
                        drawPath(p, AntiqueGold.copy(alpha = 0.16f))
                        x += step
                    }
                    y += step / 2
                    row++
                }
            }

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { -it / 3 },
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 40.dp)
                ) {
                    Text(
                        text = "Jayalakshmi",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        letterSpacing = 1.5.sp,
                        color = Ivory
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .height(1.5.dp)
                            .fillMaxWidth(0.25f)
                            .background(AntiqueGold)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "POWER LOOM  •  SILK & SAREES",
                        fontSize = 11.sp,
                        letterSpacing = 2.5.sp,
                        color = AntiqueGold
                    )
                }
            }
        }

        // Login card
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Spacer(Modifier.height(250.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(800, delayMillis = 250)) +
                        slideInVertically(tween(800, delayMillis = 250)) { it / 4 }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 10.dp
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "Welcome back",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Burgundy
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sign in to manage your looms",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGrey
                        )

                        Spacer(Modifier.height(26.dp))

                        OutlinedTextField(
                            value = mobile,
                            onValueChange = {
                                if (it.length <= 10 && it.all { c -> c.isDigit() }) mobile = it
                                localError = null
                            },
                            label = { Text("Mobile number") },
                            prefix = { Text("+91  ", color = Charcoal) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; localError = null },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None
                            else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                TextButton(onClick = { showPassword = !showPassword }) {
                                    Text(
                                        if (showPassword) "Hide" else "Show",
                                        color = AntiqueGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val shownError = localError ?: errorMessage
                        if (shownError != null) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = shownError,
                                color = StatusPending,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(Modifier.height(26.dp))

                        Button(
                            onClick = {
                                when {
                                    mobile.length != 10 ->
                                        localError = "Enter a valid 10-digit mobile number"
                                    password.length < 6 ->
                                        localError = "Password must be at least 6 characters"
                                    else -> onLoginClick(mobile, password)
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Burgundy,
                                contentColor = Ivory,
                                disabledContainerColor = Burgundy.copy(alpha = 0.6f),
                                disabledContentColor = Ivory
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = AntiqueGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.height(22.dp)
                                )
                            } else {
                                Text(
                                    "Sign In",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}