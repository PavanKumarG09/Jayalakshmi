package com.example.jayalakshmi.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

object AuthRepository {
    private const val DOMAIN = "@jayalakshmi.app"
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun currentUid(): String = auth.currentUser?.uid ?: ""

    fun currentMobile(): String =
        auth.currentUser?.email?.removeSuffix(DOMAIN) ?: ""

    fun login(mobile: String, password: String, onResult: (String?) -> Unit) {
        auth.signInWithEmailAndPassword(mobile + DOMAIN, password)
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { e ->
                onResult(
                    when (e) {
                        is FirebaseAuthInvalidUserException,
                        is FirebaseAuthInvalidCredentialsException ->
                            "Wrong mobile number or password"
                        is FirebaseNetworkException ->
                            "No internet connection"
                        else -> "Something went wrong. Try again"
                    }
                )
            }
    }

    fun logout() {
        auth.signOut()
    }
}