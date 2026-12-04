package com.example.jayalakshmi.presentation.main

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.core.ImageUtils
import com.example.jayalakshmi.data.MemberDirectory
import com.example.jayalakshmi.data.UserRepository
import com.example.jayalakshmi.presentation.calculations.CalculationsScreen
import com.example.jayalakshmi.presentation.home.HomeScreen
import com.example.jayalakshmi.presentation.materials.MaterialsScreen
import com.example.jayalakshmi.presentation.otherproduction.OtherProductionScreen
import com.example.jayalakshmi.presentation.polishing.PolishingScreen
import com.example.jayalakshmi.presentation.production.ProductionScreen
import com.example.jayalakshmi.presentation.sarees.SareesScreen
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TabItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainScreen(
    uid: String,
    mobile: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tabs = listOf(
        TabItem("Home", Icons.Default.Home),
        TabItem("Production", Icons.Default.Build),
        TabItem("Polishing", Icons.Default.Star),
        TabItem("Sarees", Icons.Default.Favorite),
        TabItem("Materials", Icons.Default.ShoppingCart)
    )

    var selected by rememberSaveable {
        mutableIntStateOf(0)
    }

    var showMore by rememberSaveable {
        mutableStateOf(false)
    }

    var showProfile by rememberSaveable {
        mutableStateOf(false)
    }

    var showOther by rememberSaveable {
        mutableStateOf(false)
    }

    var showCalc by rememberSaveable {
        mutableStateOf(false)
    }

    var photo by remember {
        mutableStateOf<String?>(null)
    }

    var saving by remember {
        mutableStateOf(false)
    }

    val name = MemberDirectory.nameFor(mobile)

    DisposableEffect(uid) {
        val reg = UserRepository.observePhoto(uid) {
            photo = it
        }

        onDispose {
            reg.remove()
        }
    }

    fun toast(msg: String) {
        Toast.makeText(
            context,
            msg,
            Toast.LENGTH_LONG
        ).show()
    }

    fun onPhotoPicked(uri: Uri) {
        saving = true

        scope.launch {
            val data = withContext(Dispatchers.IO) {
                ImageUtils.uriToBase64(context, uri)
            }

            if (data == null) {
                saving = false
                toast("Could not read this photo")
                return@launch
            }

            UserRepository.savePhoto(uid, mobile, data) { ok ->
                saving = false

                if (!ok) {
                    toast("Could not save photo. Check internet and Firestore rules")
                }
            }
        }
    }

    BackHandler(enabled = showMore) {
        showMore = false
    }

    BackHandler(enabled = showProfile) {
        showProfile = false
    }

    BackHandler(enabled = showOther) {
        showOther = false
    }

    // Calculations has its own BackHandler (loom detail -> loom list -> back),
    // so no extra BackHandler is needed here.

    Scaffold(
        containerColor = Ivory,
        contentWindowInsets = WindowInsets(
            0.dp,
            0.dp,
            0.dp,
            0.dp
        ),
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                tabs.forEachIndexed { index, tab ->

                    NavigationBarItem(
                        selected = !showMore &&
                                !showProfile &&
                                !showOther &&
                                !showCalc &&
                                selected == index,

                        onClick = {
                            showMore = false
                            showProfile = false
                            showOther = false
                            showCalc = false
                            selected = index
                        },

                        icon = {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label
                            )
                        },

                        label = {
                            Text(
                                tab.label,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        },

                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Burgundy,
                            selectedTextColor = Burgundy,
                            indicatorColor = SoftBeige,
                            unselectedIconColor = WarmGrey,
                            unselectedTextColor = WarmGrey
                        )
                    )
                }
            }
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {

            if (showProfile) {

                ProfileScreen(
                    name = name,
                    mobile = mobile,
                    photo = photo,
                    saving = saving,

                    onBack = {
                        showProfile = false
                    },

                    onPhotoPicked = {
                        onPhotoPicked(it)
                    },

                    onRemovePhoto = {
                        UserRepository.removePhoto(uid) { ok ->
                            if (!ok) {
                                toast("Could not remove photo")
                            }
                        }
                    }
                )

            } else if (showMore) {

                MoreScreen(
                    name = name,
                    mobile = mobile,
                    photo = photo,

                    onBack = {
                        showMore = false
                    },

                    onOpenProfile = {
                        showProfile = true
                    },

                    onLogout = onLogout
                )

            } else if (showOther) {

                OtherProductionScreen(
                    userName = name,
                    onBack = {
                        showOther = false
                    }
                )

            } else if (showCalc) {

                CalculationsScreen(
                    userName = name,
                    onBack = {
                        showCalc = false
                    }
                )

            } else {

                Crossfade(
                    targetState = selected,
                    animationSpec = tween(300),
                    label = "tabs"
                ) { tab ->

                    when (tab) {

                        0 -> HomeScreen(
                            name = name,
                            onMenuClick = {
                                showMore = true
                            },
                            onOpenOtherProduction = {
                                showOther = true
                            },
                            onOpenCalculations = {
                                showCalc = true
                            }
                        )

                        1 -> ProductionScreen(userName = name)

                        2 -> PolishingScreen(userName = name)

                        3 -> SareesScreen(userName = name)

                        else -> MaterialsScreen(userName = name)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComingSoon(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        bottomStart = 32.dp,
                        bottomEnd = 32.dp
                    )
                )
                .background(
                    Brush.verticalGradient(
                        listOf(Burgundy, BurgundyDark)
                    )
                )
        ) {

            Text(
                text = title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Ivory,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(
                        horizontal = 22.dp,
                        vertical = 24.dp
                    )
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(32.dp),

            horizontalAlignment = Alignment.CenterHorizontally,

            verticalArrangement = Arrangement.Center
        ) {

            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(SoftBeige),

                contentAlignment = Alignment.Center
            ) {

                Icon(
                    icon,
                    contentDescription = null,
                    tint = Burgundy,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Coming soon",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Burgundy
            )

            Spacer(Modifier.height(8.dp))

            Text(
                subtitle,
                color = WarmGrey,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}