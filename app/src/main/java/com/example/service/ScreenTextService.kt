package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.example.data.ClipRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScreenTextService : AccessibilityService() {
    companion object {
        var instance: ScreenTextService? = null
        const val ACTION_EXTRACT_SCREEN_TEXT = "com.example.ACTION_EXTRACT_SCREEN_TEXT"
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Toast.makeText(this, "ClipSync: Copia de pantalla activada", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive observation; capture happens on user demand
    }

    override fun onInterrupt() {
        // Interrupted
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_EXTRACT_SCREEN_TEXT) {
            captureAllScreenText()
        }
        return START_NOT_STICKY
    }

    fun getScreenTextBlocks(): ArrayList<String> {
        val rootNode = rootInActiveWindow ?: return arrayListOf()
        val textList = mutableListOf<String>()
        extractTextFromNode(rootNode, textList)
        return ArrayList(textList.distinct().filter { it.isNotBlank() })
    }

    fun captureAllScreenText() {
        val rootNode = rootInActiveWindow
        if (rootNode == null) {
            Toast.makeText(this, "No se pudo leer la pantalla actual", Toast.LENGTH_SHORT).show()
            return
        }

        val textList = mutableListOf<String>()
        extractTextFromNode(rootNode, textList)

        val fullText = textList.distinct().filter { it.isNotBlank() }.joinToString("\n\n")

        if (fullText.isNotBlank()) {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("ScreenCapture", fullText))

            val uid = Firebase.auth.currentUser?.uid ?: "local_user"
            CoroutineScope(Dispatchers.IO).launch {
                val repository = ClipRepository(applicationContext, uid)
                repository.addClip(fullText)
            }

            Toast.makeText(this, "✨ ¡Texto de la pantalla copiado al portapapeles!", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "No se detectó texto en la pantalla actual", Toast.LENGTH_SHORT).show()
        }
    }

    private fun extractTextFromNode(node: AccessibilityNodeInfo?, collected: MutableList<String>) {
        if (node == null) return

        val text = node.text?.toString()?.trim()
        if (!text.isNullOrBlank() && text.length > 1) {
            collected.add(text)
        }

        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrBlank() && desc != text && desc.length > 2) {
            collected.add(desc)
        }

        for (i in 0 until node.childCount) {
            extractTextFromNode(node.getChild(i), collected)
        }
    }
}
