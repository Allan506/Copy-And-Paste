package com.example.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.TextSelectionActivity
import com.example.data.ClipRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScreenTextService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null

    companion object {
        var instance: ScreenTextService? = null
        const val ACTION_EXTRACT_SCREEN_TEXT = "com.example.ACTION_EXTRACT_SCREEN_TEXT"
        const val ACTION_TOGGLE_FLOATING_BUTTON = "com.example.ACTION_TOGGLE_FLOATING_BUTTON"
        var isFloatingButtonEnabled = true
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showFloatingButton()
        Toast.makeText(this, "ClipSync: Selector de pantalla activo", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        removeFloatingButton()
        if (instance == this) {
            instance = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Event listener
    }

    override fun onInterrupt() {
        // Interrupt
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EXTRACT_SCREEN_TEXT -> {
                openSelectionActivity()
            }
            ACTION_TOGGLE_FLOATING_BUTTON -> {
                if (floatingView == null) {
                    showFloatingButton()
                } else {
                    removeFloatingButton()
                }
            }
        }
        return START_NOT_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showFloatingButton() {
        if (floatingView != null || windowManager == null) return

        try {
            val buttonContainer = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(28, 20, 28, 20)

                val backgroundShape = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 48f
                    setColor(Color.parseColor("#1E293B"))
                    setStroke(3, Color.parseColor("#38BDF8"))
                }
                background = backgroundShape
                elevation = 16f

                val textView = TextView(this@ScreenTextService).apply {
                    text = "📋 Copiar"
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                addView(textView)
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.END
                x = 0
                y = 0
            }

            var initialX = 0
            var initialY = 0
            var initialTouchX = 0f
            var initialTouchY = 0f
            var isClick = true

            buttonContainer.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isClick = true
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val diffX = (initialTouchX - event.rawX).toInt()
                        val diffY = (event.rawY - initialTouchY).toInt()
                        if (Math.abs(diffX) > 10 || Math.abs(diffY) > 10) {
                            isClick = false
                        }
                        params.x = initialX + diffX
                        params.y = initialY + diffY
                        windowManager?.updateViewLayout(buttonContainer, params)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (isClick) {
                            openSelectionActivity()
                        }
                        true
                    }
                    else -> false
                }
            }

            windowManager?.addView(buttonContainer, params)
            floatingView = buttonContainer
            isFloatingButtonEnabled = true
        } catch (e: Exception) {
            android.util.Log.e("ScreenTextService", "Error showing floating button", e)
        }
    }

    fun removeFloatingButton() {
        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (e: Exception) {
                // ignore
            }
            floatingView = null
            isFloatingButtonEnabled = false
        }
    }

    fun openSelectionActivity() {
        val blocks = getScreenTextBlocks()
        val intent = Intent(this, TextSelectionActivity::class.java).apply {
            putStringArrayListExtra("EXTRA_TEXT_BLOCKS", blocks)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
    }

    fun getScreenTextBlocks(): ArrayList<String> {
        val rawList = mutableListOf<String>()

        try {
            // First check all application windows (e.g. WhatsApp, Chrome)
            val appWindows = windows.filter {
                it.type == AccessibilityWindowInfo.TYPE_APPLICATION
            }
            if (appWindows.isNotEmpty()) {
                for (w in appWindows) {
                    w.root?.let { extractTextFromNode(it, rawList) }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ScreenTextService", "Error querying windows", e)
        }

        if (rawList.isEmpty()) {
            rootInActiveWindow?.let { extractTextFromNode(it, rawList) }
        }

        val parsedBlocks = mutableListOf<String>()

        for (item in rawList.distinct()) {
            val trimmed = item.trim()
            if (trimmed.length > 1) {
                parsedBlocks.add(trimmed)
                // Split multi-line messages (such as WhatsApp credentials and messages)
                if (trimmed.contains("\n")) {
                    val lines = trimmed.lines()
                        .map { it.trim() }
                        .filter { it.length > 1 && it != trimmed }
                    parsedBlocks.addAll(lines)
                }
            }
        }

        return ArrayList(parsedBlocks.distinct())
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
