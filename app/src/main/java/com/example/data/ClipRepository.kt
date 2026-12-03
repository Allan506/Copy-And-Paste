package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.ai.AiHelper
import com.example.model.ClipItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val TAG = "ClipRepository"

class ClipRepository(context: Context, private val userId: String) {
    private val dbId = try {
        context.getString(R.string.firestore_database_id)
    } catch (e: Exception) {
        "ai-studio-android-clipsync-fadbc0d6-1dcc-4929-8c90-4116fba03e1c"
    }
    private val firestore = FirebaseFirestore.getInstance(dbId)
    private val clipsCollection = firestore.collection("users").document(userId).collection("clips")

    fun observeClips(): Flow<List<ClipItem>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = clipsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed.", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(ClipItem::class.java)?.copy(id = doc.id)
                    }
                    trySend(items)
                }
            }

        awaitClose { listener.remove() }
    }

    suspend fun addClip(text: String, manualCategory: String? = null): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(IllegalStateException("Not authenticated"))
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Text cannot be empty"))

            val (aiCat, aiSummary) = AiHelper.analyzeClip(trimmed)
            val category = manualCategory ?: aiCat
            val title = trimmed.lines().firstOrNull()?.take(40) ?: "Clip"

            val newItem = ClipItem(
                text = trimmed,
                title = title,
                category = category,
                isPinned = false,
                createdAt = Timestamp.now(),
                sourceApp = "ClipSync",
                aiSummary = aiSummary,
                userId = userId
            )

            clipsCollection.add(newItem).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add clip", e)
            Result.failure(e)
        }
    }

    suspend fun deleteClip(clipId: String): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(IllegalStateException("Not authenticated"))
            clipsCollection.document(clipId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete clip", e)
            Result.failure(e)
        }
    }

    suspend fun togglePin(clipId: String, currentPinned: Boolean): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(IllegalStateException("Not authenticated"))
            clipsCollection.document(clipId).update("isPinned", !currentPinned).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle pin", e)
            Result.failure(e)
        }
    }
}
