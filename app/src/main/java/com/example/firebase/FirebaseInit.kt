package com.example.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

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
