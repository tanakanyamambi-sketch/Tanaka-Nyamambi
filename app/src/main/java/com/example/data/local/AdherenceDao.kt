package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AdherenceLog
import kotlinx.coroutines.flow.Flow

@Dao
interface AdherenceDao {
    @Query("SELECT * FROM adherence_logs WHERE dateString = :dateString")
    fun getLogsForDate(dateString: String): Flow<List<AdherenceLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateLog(log: AdherenceLog)

    @Query("DELETE FROM adherence_logs WHERE medicationId = :medicationId")
    suspend fun deleteLogsForMedication(medicationId: Long)
}
