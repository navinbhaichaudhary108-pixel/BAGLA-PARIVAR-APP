package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val HARNESS_PREFS_NAME = "bagla_appcheck_harness_state"
private const val HARNESS_TOKEN_INJECTED_KEY = "harness_debug_token_injected"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Initializes FirebaseApp and installs the appropriate Firebase App Check provider factory.
 * - When launched by the AI Studio emulator/test harness with FIREBASE_APPCHECK_DEBUG_TOKEN,
 *   persists the token synchronously and installs DebugAppCheckProviderFactory.
 * - When installed directly as a sideloaded APK on a physical phone (no harness debug token),
 *   uses RecaptchaAppCheckProviderFactory (works without Google Play Store / Play Integrity).
 * Returns true if FirebaseApp is available and ready, or false if Firebase initialization failed.
 */
fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    val firebaseReady = try {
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

    if (!firebaseReady) {
        Log.e(TAG, "FirebaseApp is not initialized; skipping App Check setup.")
        return false
    }

    try {
        val recaptchaSiteKey = run {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).trim() else ""
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val harnessPrefs = context.getSharedPreferences(HARNESS_PREFS_NAME, Context.MODE_PRIVATE)
            val hasRegisteredHarnessToken = harnessPrefs.getBoolean(HARNESS_TOKEN_INJECTED_KEY, false)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads the secret.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                harnessPrefs.edit()
                    .putBoolean(HARNESS_TOKEN_INJECTED_KEY, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")

                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed (intent token).")
            } else if (hasRegisteredHarnessToken || recaptchaSiteKey.isBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed (persisted harness token or fallback).")
            } else {
                // Direct sideloaded Debug APK on a real phone: use reCAPTCHA Enterprise
                // instead of an unregistered random Debug token (which causes HTTP 403).
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(recaptchaSiteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for direct APK install.")
            }
        } else {
            if (recaptchaSiteKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(recaptchaSiteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
            }
        }
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to install Firebase App Check provider", t)
    }

    return true
}
