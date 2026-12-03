package com.example

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import com.example.data.ClipRepository
import com.example.service.ScreenTextService
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var captured = false

        // 1. Try reading screen text if Accessibility is active
        val screenService = ScreenTextService.instance
        if (screenService != null) {
            screenService.captureAllScreenText()
            captured = true
        }

        // 2. Also capture current clipboard
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clipData = clipboard.primaryClip
            if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString()?.trim().orEmpty()
                if (text.isNotBlank()) {
                    val uid = Firebase.auth.currentUser?.uid ?: "local_user"
                    CoroutineScope(Dispatchers.IO).launch {
                        val repository = ClipRepository(applicationContext, uid)
                        repository.addClip(text)
                    }
                    if (!captured) {
                        Toast.makeText(this, "📋 ¡Texto guardado en ClipSync!", Toast.LENGTH_SHORT).show()
                    }
                    captured = true
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CaptureActivity", "Error reading clipboard", e)
        }

        if (!captured) {
            Toast.makeText(this, "No se detectó texto en portapapeles ni pantalla", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
