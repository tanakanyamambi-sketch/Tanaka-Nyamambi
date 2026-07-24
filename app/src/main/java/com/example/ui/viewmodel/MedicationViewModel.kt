package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdherenceLog
import com.example.data.model.InteractionAlert
import com.example.data.model.MedicationItem
import com.example.data.repository.MedicationRepository
import com.example.utils.PdfExportUtil
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedicationViewModel(private val repository: MedicationRepository) : ViewModel() {

    val medications: StateFlow<List<MedicationItem>> = repository.allMedications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedDate = MutableStateFlow(getTodayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    @OptIn(FlowPreview::class)
    val adherenceLogs: StateFlow<List<AdherenceLog>> = _selectedDate
        .flatMapLatest { dateStr -> repository.getAdherenceLogsForDate(dateStr) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _interactionAlerts = MutableStateFlow<List<InteractionAlert>>(emptyList())
    val interactionAlerts: StateFlow<List<InteractionAlert>> = _interactionAlerts.asStateFlow()

    private val _isAnalyzingInteractions = MutableStateFlow(false)
    val isAnalyzingInteractions: StateFlow<Boolean> = _isAnalyzingInteractions.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _pdfFile = MutableStateFlow<File?>(null)
    val pdfFile: StateFlow<File?> = _pdfFile.asStateFlow()

    init {
        // Automatically check interactions whenever medications list changes
        viewModelScope.launch {
            medications.collect { medList ->
                if (medList.isNotEmpty()) {
                    runInteractionCheck(medList)
                } else {
                    _interactionAlerts.value = emptyList()
                }
            }
        }
    }

    fun setSelectedDate(dateString: String) {
        _selectedDate.value = dateString
    }

    fun addMedication(
        name: String,
        dosage: String,
        frequency: String,
        category: String,
        purpose: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val item = MedicationItem(
                name = name.trim(),
                dosage = dosage.trim(),
                frequency = frequency.trim(),
                category = category,
                purpose = purpose.trim(),
                notes = notes.trim()
            )
            repository.addMedication(item)
        }
    }

    fun updateMedication(item: MedicationItem) {
        viewModelScope.launch {
            repository.updateMedication(item)
        }
    }

    fun deleteMedication(item: MedicationItem) {
        viewModelScope.launch {
            repository.deleteMedication(item)
        }
    }

    fun setAdherence(medicationId: Long, status: String) {
        viewModelScope.launch {
            repository.setAdherenceStatus(medicationId, _selectedDate.value, status)
        }
    }

    fun runInteractionCheck(currentMeds: List<MedicationItem> = medications.value) {
        viewModelScope.launch {
            _isAnalyzingInteractions.value = true
            val alerts = repository.analyzeInteractions(currentMeds)
            _interactionAlerts.value = alerts
            _isAnalyzingInteractions.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            viewModelScope.launch {
                _isSearching.value = true
                val suggestions = repository.searchRxNavSuggestions(query)
                _searchSuggestions.value = suggestions
                _isSearching.value = false
            }
        } else {
            _searchSuggestions.value = emptyList()
        }
    }

    fun generatePdfReport(context: Context): File? {
        val file = PdfExportUtil.generatePdfReport(
            context = context,
            medications = medications.value,
            alerts = interactionAlerts.value
        )
        _pdfFile.value = file
        return file
    }

    fun clearPdfFile() {
        _pdfFile.value = null
    }

    fun seedSampleDataIfEmpty() {
        viewModelScope.launch {
            if (medications.value.isEmpty()) {
                repository.addMedication(
                    MedicationItem(
                        name = "Lisinopril",
                        dosage = "10 mg",
                        frequency = "Once Daily (Morning)",
                        category = "Prescription",
                        purpose = "High blood pressure",
                        rxcui = "29046"
                    )
                )
                repository.addMedication(
                    MedicationItem(
                        name = "Potassium Chloride",
                        dosage = "20 mEq",
                        frequency = "Once Daily",
                        category = "Supplement",
                        purpose = "Electrolyte balance",
                        rxcui = "8591"
                    )
                )
                repository.addMedication(
                    MedicationItem(
                        name = "Vitamin D3",
                        dosage = "2000 IU",
                        frequency = "With Lunch",
                        category = "Supplement",
                        purpose = "Bone & immune health",
                        rxcui = "665030"
                    )
                )
            }
        }
    }

    companion object {
        fun getTodayDateString(): String {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return format.format(Date())
        }
    }
}

class MedicationViewModelFactory(private val repository: MedicationRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedicationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MedicationViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
