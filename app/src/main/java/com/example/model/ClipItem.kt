package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class ClipItem(
    @DocumentId val id: String = "",
    val text: String = "",
    val title: String = "",
    val category: String = "Text",
    val isPinned: Boolean = false,
    val createdAt: Timestamp? = null,
    val sourceApp: String = "Manual",
    val aiSummary: String? = null,
    val userId: String = ""
)
