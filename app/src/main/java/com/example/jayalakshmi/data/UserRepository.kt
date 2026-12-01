package com.example.jayalakshmi.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

object UserRepository {
    private val db get() = FirebaseFirestore.getInstance()

    fun observePhoto(uid: String, onChange: (String?) -> Unit): ListenerRegistration =
        db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            onChange(snap.getString("photo"))
        }

    fun savePhoto(uid: String, mobile: String, base64: String, onDone: (Boolean) -> Unit) {
        val data = hashMapOf<String, Any>(
            "photo" to base64,
            "mobile" to mobile,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun removePhoto(uid: String, onDone: (Boolean) -> Unit) {
        db.collection("users").document(uid)
            .set(hashMapOf<String, Any>("photo" to FieldValue.delete()), SetOptions.merge())
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }
}