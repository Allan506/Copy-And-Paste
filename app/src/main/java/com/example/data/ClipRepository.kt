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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val TAG = "ClipRepository"

class ClipRepository(context: Context, private val userId: String) {
    private val localDao = ClipDatabase.getDatabase(context).clipDao()

    private val dbId = try {
        context.getString(R.string.firestore_database_id)
    } catch (e: Exception) {
        "ai-studio-android-clipsync-fadbc0d6-1dcc-4929-8c90-4116fba03e1c"
    }

    private val firestore by lazy {
        try {
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(TAG, "Firestore initialization fallback to local Room", e)
            null
        }
    }

    private val clipsCollection get() = firestore?.collection("users")?.document(userId)?.collection("clips")

    fun observeClips(): Flow<List<ClipItem>> {
        val remoteCollection = clipsCollection
        if (remoteCollection == null || userId == "local_user") {
            return localDao.observeClips(userId).map { list ->
                list.map { entity ->
                    ClipItem(
                        id = entity.id,
                        text = entity.text,
                        title = entity.title,
                        category = entity.category,
                        isPinned = entity.isPinned,
                        createdAt = Timestamp(entity.createdAtMillis / 1000, 0),
                        sourceApp = entity.sourceApp,
                        aiSummary = entity.aiSummary,
                        userId = entity.userId
                    )
                }
            }
        }

        return callbackFlow {
            if (userId.isBlank()) {
                trySend(emptyList())
                close()
                return@callbackFlow
            }

            val listener = remoteCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Remote listen error, fallback gracefully", error)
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
    }

    suspend fun addClip(text: String, manualCategory: String? = null): Result<Unit> {
        return try {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Text cannot be empty"))

            val (aiCat, aiSummary) = AiHelper.analyzeClip(trimmed)
            val category = manualCategory ?: aiCat
            val title = trimmed.lines().firstOrNull()?.take(40) ?: "Clip"
            val id = UUID.randomUUID().toString()

            val nowMillis = System.currentTimeMillis()
            localDao.insertClip(
                ClipEntity(
                    id = id,
                    text = trimmed,
                    title = title,
                    category = category,
                    isPinned = false,
                    createdAtMillis = nowMillis,
                    sourceApp = "ClipSync",
                    aiSummary = aiSummary,
                    userId = userId
                )
            )

            clipsCollection?.let { col ->
                try {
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
                    col.document(id).set(newItem).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Cloud sync pending or offline", e)
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add clip", e)
            Result.failure(e)
        }
    }

    suspend fun deleteClip(clipId: String): Result<Unit> {
        return try {
            localDao.deleteClip(clipId)
            clipsCollection?.let { col ->
                try {
                    col.document(clipId).delete().await()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed remote delete", e)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete clip", e)
            Result.failure(e)
        }
    }

    suspend fun togglePin(clipId: String, currentPinned: Boolean): Result<Unit> {
        return try {
            val newPinned = !currentPinned
            localDao.updatePinned(clipId, newPinned)
            clipsCollection?.let { col ->
                try {
                    col.document(clipId).update("isPinned", newPinned).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed remote pin update", e)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle pin", e)
            Result.failure(e)
        }
    }
}
