package com.example.jayalakshmi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.jayalakshmi.data.AuthRepository
import com.example.jayalakshmi.presentation.auth.LoginScreen
import com.example.jayalakshmi.presentation.auth.SplashScreen
import com.example.jayalakshmi.presentation.main.MemberMainScreen
import com.example.jayalakshmi.presentation.production.WeaverGate
import com.example.jayalakshmi.ui.theme.JayalakshmiTheme

private enum class Screen { Splash, Login, Home }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JayalakshmiTheme {
                var screen by remember { mutableStateOf(Screen.Splash) }
                var isLoading by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }

                Crossfade(
                    targetState = screen,
                    animationSpec = tween(700),
                    label = "screens"
                ) { current ->
                    when (current) {
                        Screen.Splash -> SplashScreen(onFinished = {
                            screen = if (AuthRepository.isLoggedIn()) Screen.Home
                            else Screen.Login
                        })

                        Screen.Login -> LoginScreen(
                            isLoading = isLoading,
                            errorMessage = error,
                            onLoginClick = { mobile, password ->
                                isLoading = true
                                error = null
                                AuthRepository.login(mobile, password) { err ->
                                    isLoading = false
                                    if (err == null) {
                                        viewModelStore.clear() // drop the previous user's data
                                        screen = Screen.Home
                                    } else {
                                        error = err
                                    }
                                }
                            }
                        )

                        Screen.Home -> {
                            val uid = remember { AuthRepository.currentUid() }
                            val mobile = remember { AuthRepository.currentMobile() }
                            val logout = {
                                AuthRepository.logout()
                                screen = Screen.Login
                            }
                            WeaverGate(uid = uid, onLogout = logout) {
                                MemberMainScreen(
                                    uid = uid,
                                    mobile = mobile,
                                    onLogout = logout
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}