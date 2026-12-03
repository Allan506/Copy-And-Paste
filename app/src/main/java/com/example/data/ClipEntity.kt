package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clips")
data class ClipEntity(
    @PrimaryKey val id: String,
    val text: String,
    val title: String,
    val category: String,
    val isPinned: Boolean,
    val createdAtMillis: Long,
    val sourceApp: String,
    val aiSummary: String?,
    val userId: String,
    val isSynced: Boolean = true
)
