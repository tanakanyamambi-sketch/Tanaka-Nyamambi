package com.example.data.repository

import com.example.data.local.AdherenceDao
import com.example.data.local.MedicationDao
import com.example.data.model.AdherenceLog
import com.example.data.model.InteractionAlert
import com.example.data.model.MedicationItem
import com.example.data.remote.RxNavService
import kotlinx.coroutines.flow.Flow

class MedicationRepository(
    private val medicationDao: MedicationDao,
    private val adherenceDao: AdherenceDao,
    private val rxNavService: RxNavService,
    private val interactionAnalyzer: InteractionAnalyzer
) {
    val allMedications: Flow<List<MedicationItem>> = medicationDao.getAllMedications()

    fun getAdherenceLogsForDate(dateString: String): Flow<List<AdherenceLog>> {
        return adherenceDao.getLogsForDate(dateString)
    }

    suspend fun addMedication(item: MedicationItem): Long {
        // Try looking up RxCUI from RxNav API if not already supplied
        var finalItem = item
        if (finalItem.rxcui.isNullOrBlank()) {
            val resolvedRxcui = fetchRxcuiForTerm(item.name)
            if (resolvedRxcui != null) {
                finalItem = item.copy(rxcui = resolvedRxcui)
            }
        }
        return medicationDao.insertMedication(finalItem)
    }

    suspend fun updateMedication(item: MedicationItem) {
        medicationDao.updateMedication(item)
    }

    suspend fun deleteMedication(item: MedicationItem) {
        medicationDao.deleteMedication(item)
        adherenceDao.deleteLogsForMedication(item.id)
    }

    suspend fun setAdherenceStatus(medicationId: Long, dateString: String, status: String) {
        val log = AdherenceLog(
            medicationId = medicationId,
            dateString = dateString,
            status = status,
            timestamp = System.currentTimeMillis()
        )
        adherenceDao.insertOrUpdateLog(log)
    }

    suspend fun analyzeInteractions(medications: List<MedicationItem>): List<InteractionAlert> {
        return interactionAnalyzer.analyzeStack(medications)
    }

    suspend fun searchRxNavSuggestions(query: String): List<String> {
        if (query.trim().length < 2) return emptyList()
        return try {
            val response = rxNavService.getSpellingSuggestions(query.trim())
            response.suggestionGroup?.suggestionList?.suggestion ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchRxcuiForTerm(term: String): String? {
        return try {
            val response = rxNavService.getApproximateMatch(term.trim())
            val candidateList = response.approximateGroup?.candidate
            candidateList?.firstOrNull()?.rxcui
        } catch (e: Exception) {
            null
        }
    }
}
