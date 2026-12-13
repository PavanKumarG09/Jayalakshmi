package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Weavers (a document in weavers/{uid}) see only Production. Everyone else sees [members]. */
@Composable
fun WeaverGate(uid: String, onLogout: () -> Unit, members: @Composable () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember(uid) { mutableStateOf<Result<String?>?>(null) }

    LaunchedEffect(uid, attempt) {
        result = null
        result = try {
            val doc = FirebaseFirestore.getInstance()
                .collection("weavers").document(uid).get().await()
            Result.success(if (doc.exists()) doc.getString("name") ?: "Weaver" else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    val current = result
    if (current != null && current.isSuccess) {
        val weaverName = current.getOrNull()
        if (weaverName == null) {
            members()
        } else {
            Column(Modifier.fillMaxSize().background(Ivory)) {
                Box(Modifier.weight(1f)) {
                    ProductionScreen(userName = weaverName, weaverMode = true)
                }
                TextButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .navigationBarsPadding()
                ) { Text("Logout", color = Burgundy) }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().background(Ivory),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (current == null) {
                CircularProgressIndicator(color = Burgundy)
            } else {
                Text("Could not check your account. Check the internet.")
                TextButton(onClick = { attempt++ }) { Text("Retry", color = Burgundy) }
                TextButton(onClick = onLogout) { Text("Logout", color = Burgundy) }
            }
        }
    }
}