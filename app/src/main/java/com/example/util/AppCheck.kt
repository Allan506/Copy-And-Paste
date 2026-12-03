package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheck"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appCheckInstance = Firebase.appCheck
        if (com.example.BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
            if (!debugToken.isNullOrBlank()) {
                val prefs = context.getSharedPreferences("com.google.firebase.appcheck.debug.store", Context.MODE_PRIVATE)
                prefs.edit().putString("debug_token", debugToken).commit()
                Log.d(TAG, "Injected debug token from intent")
            }
            appCheckInstance.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "Installed Debug App Check Provider Factory")
        } else {
            val siteKey = try {
                context.getString(R.string.recaptcha_site_key)
            } catch (e: Exception) {
                "6LdXcD4uAAAAANTIcFeKpU8SmAcaLPnhi6ee9HtN"
            }
            appCheckInstance.installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
            Log.d(TAG, "Installed Recaptcha App Check Provider Factory")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to configure App Check", e)
    }
}
