package com.example

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.service.ScreenTextService

class CaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val screenService = ScreenTextService.instance
        val screenBlocks = screenService?.getScreenTextBlocks() ?: arrayListOf()

        var clipboardText = ""
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clipData = clipboard.primaryClip
            if (clipData != null && clipData.itemCount > 0) {
                clipboardText = clipData.getItemAt(0).text?.toString()?.trim().orEmpty()
            }
        } catch (e: Exception) {
            android.util.Log.e("CaptureActivity", "Error reading clipboard", e)
        }

        if (screenBlocks.isNotEmpty() || clipboardText.isNotBlank()) {
            val selectionIntent = Intent(this, TextSelectionActivity::class.java).apply {
                putStringArrayListExtra("EXTRA_TEXT_BLOCKS", screenBlocks)
                putExtra("EXTRA_CLIPBOARD_TEXT", clipboardText)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(selectionIntent)
        } else {
            Toast.makeText(this, "No se detectó texto en la pantalla ni en el portapapeles", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
