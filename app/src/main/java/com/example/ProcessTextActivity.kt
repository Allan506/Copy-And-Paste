package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.data.ClipRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ProcessTextActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val selectedText = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()

        if (!selectedText.isNullOrBlank()) {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("ClipSync", selectedText))

            val uid = Firebase.auth.currentUser?.uid ?: "local_user"
            CoroutineScope(Dispatchers.IO).launch {
                val repository = ClipRepository(applicationContext, uid)
                repository.addClip(selectedText)
            }
            Toast.makeText(this, "📋 ¡Texto copiado y guardado en ClipSync!", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
