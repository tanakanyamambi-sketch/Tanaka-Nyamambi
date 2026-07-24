package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medications")
data class MedicationItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val frequency: String,
    val purpose: String,
    val category: String = "Prescription", // Prescription, Supplement, OTC
    val rxcui: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class InteractionSeverity {
    HIGH,
    MODERATE,
    MINOR,
    SAFE
}

data class InteractionAlert(
    val id: String,
    val med1Name: String,
    val med2Name: String,
    val severity: InteractionSeverity,
    val description: String,
    val recommendation: String,
    val source: String = "RxNav NIH API"
)
