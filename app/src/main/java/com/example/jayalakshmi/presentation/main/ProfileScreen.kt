package com.example.jayalakshmi.presentation.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun ProfileScreen(
    name: String,
    mobile: String,
    photo: String?,
    saving: Boolean,
    onBack: () -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoPicked(uri)
    }
    fun pick() {
        launcher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 22.dp, top = 12.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Ivory
                    )
                }
                Text(
                    "Profile",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Ivory
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(140.dp)
        ) {
            Avatar(photo = photo, name = name, size = 140.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Burgundy)
                    .clickable { pick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = "Change photo",
                    tint = AntiqueGold,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            name,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = Burgundy,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "+91 $mobile",
            color = WarmGrey,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        if (saving) {
            CircularProgressIndicator(
                color = Burgundy,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(24.dp)
            )
        } else {
            Button(
                onClick = { pick() },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Burgundy,
                    contentColor = Ivory
                ),
                modifier = Modifier
                    .padding(horizontal = 40.dp)
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    if (photo == null) "Add photo" else "Change photo",
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (photo != null) {
                TextButton(
                    onClick = onRemovePhoto,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Remove photo", color = WarmGrey)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                InfoRow("Name", name)
                HorizontalDivider(color = SoftBeige)
                InfoRow("Mobile", "+91 $mobile")
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Your name is linked to your login and cannot be changed.",
            color = WarmGrey,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = WarmGrey, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}