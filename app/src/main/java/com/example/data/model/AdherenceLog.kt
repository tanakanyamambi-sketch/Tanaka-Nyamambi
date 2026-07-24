package com.example.data.model

import androidx.room.Entity

@Entity(tableName = "adherence_logs", primaryKeys = ["medicationId", "dateString"])
data class AdherenceLog(
    val medicationId: Long,
    val dateString: String, // YYYY-MM-DD
    val status: String, // TAKEN, SKIPPED, PENDING
    val timestamp: Long = System.currentTimeMillis()
)
