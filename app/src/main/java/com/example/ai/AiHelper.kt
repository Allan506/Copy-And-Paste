package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig

private const val TAG = "AiHelper"

object AiHelper {
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    suspend fun analyzeClip(text: String): Pair<String, String> {
        return try {
            val prompt = """
                Analyze this text copied to clipboard. Return exactly in format: CATEGORY | Summary
                Allowed categories: URL, Code, Note, Phone, Email, Address.
                Summary should be a concise 1-sentence description or key takeaway.
                
                Text: "$text"
            """.trimIndent()

            val response = model.generateContent(prompt)
            val result = response.text.orEmpty().trim()
            if (result.contains("|")) {
                val parts = result.split("|", limit = 2)
                val cat = parts[0].trim().let { if (it in listOf("URL", "Code", "Note", "Phone", "Email", "Address")) it else "Note" }
                val summary = parts[1].trim()
                Pair(cat, summary)
            } else {
                Pair("Note", result.take(120))
            }
        } catch (e: Exception) {
            Log.e(TAG, "AI analysis failed", e)
            val cat = when {
                text.startsWith("http://") || text.startsWith("https://") || text.contains("www.") -> "URL"
                text.contains("{") || text.contains("fun ") || text.contains("class ") || text.contains("import ") || text.contains("def ") -> "Code"
                text.matches(Regex(".*[0-9]{7,}.*")) && text.length < 20 -> "Phone"
                text.contains("@") && text.contains(".") -> "Email"
                else -> "Note"
            }
            Pair(cat, text.take(80) + if (text.length > 80) "..." else "")
        }
    }

    suspend fun translateText(text: String, targetLanguage: String): String {
        return try {
            val prompt = """
                Translate the following text accurately into $targetLanguage. Provide ONLY the translated text without introductory phrases, commentary, or markdown code fences.
                
                Text: "$text"
            """.trimIndent()

            val response = model.generateContent(prompt)
            response.text.orEmpty().trim()
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            "Translation error."
        }
    }
}
