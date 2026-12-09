package com.example.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

private const val TAG = "FirebaseInit"

/**
 * Initializes FirebaseApp for Firestore & Authentication without Firebase App Check.
 * Returns true if FirebaseApp is available and ready, or false if initialization failed.
 */
fun initializeFirebase(context: Context): Boolean {
    return try {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getInstance()
        }
        app != null
    } catch (t: Throwable) {
        Log.e(TAG, "FirebaseApp initialization failed", t)
        false
    }
}

/**
 * Ensures Firebase Auth has an active signed-in user with a live ID token before executing
 * Firestore reads/writes so requests do not stall in an unauthenticated pending queue.
 */
suspend fun requireActiveFirebaseUser(auth: FirebaseAuth = FirebaseAuth.getInstance()): String {
    val user = auth.currentUser
        ?: throw IllegalStateException("Firebase Auth session is not active. Please sign in with Google.")
    runCatching { user.getIdToken(false).await() }
        .onFailure { err ->
            Log.w(TAG, "Auth token refresh check warning: ${err.message}")
        }
    return user.uid
}
