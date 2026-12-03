package com.example

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import com.example.data.ClipRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    Toast.makeText(this, "📋 ¡Texto guardado en ClipSync!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "El portapapeles está vacío", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "No hay texto copiado en el portapapeles", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al capturar: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
