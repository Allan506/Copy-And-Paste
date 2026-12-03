package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class ClipSyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
            Log.d("ClipSyncApp", "FirebaseApp initialized in Application class")
        } catch (e: Exception) {
            Log.e("ClipSyncApp", "Failed to initialize FirebaseApp in Application class", e)
        }
    }
}
