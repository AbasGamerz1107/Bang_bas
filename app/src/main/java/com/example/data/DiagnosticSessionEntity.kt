package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnostic_sessions")
data class DiagnosticSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bikeModelName: String,
    val ecuCode: String,
    val startedAtMillis: Long,
    val durationSeconds: Int,
    val sampleCount: Int,
    val peakRpm: Int,
    val maxTempC: Float,
    val dtcSummary: String,
    val csvData: String,
    val isBenchDemo: Boolean
)
