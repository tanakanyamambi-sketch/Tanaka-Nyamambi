package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MedicationItem
import com.example.ui.components.AddMedicationDialog
import com.example.ui.components.PdfExportDialog
import com.example.ui.viewmodel.MedicationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MedicationViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val medications by viewModel.medications.collectAsState()
    val adherenceLogs by viewModel.adherenceLogs.collectAsState()
    val interactionAlerts by viewModel.interactionAlerts.collectAsState()
    val isAnalyzingInteractions by viewModel.isAnalyzingInteractions.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val searchSuggestions by viewModel.searchSuggestions.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val pdfFile by viewModel.pdfFile.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MedicationItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "MedStack",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.generatePdfReport(context) },
                        modifier = Modifier.testTag("export_pdf_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export PDF Stack Summary",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                // Tab 0: Stack
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(imageVector = Icons.Default.Layers, contentDescription = "My Stack")
                    },
                    label = { Text("My Stack", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_tab_stack")
                )

                // Tab 1: Interactions
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (interactionAlerts.isNotEmpty()) {
                                    Badge { Text("${interactionAlerts.size}") }
                                }
                            }
                        ) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = "Interactions")
                        }
                    },
                    label = { Text("Safety Check", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_tab_interactions")
                )

                // Tab 2: Daily Checklist
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(imageVector = Icons.Default.Checklist, contentDescription = "Daily Plan")
                    },
                    label = { Text("Daily Checklist", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_tab_checklist")
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        when (selectedTab) {
            0 -> StackScreen(
                medications = medications,
                alerts = interactionAlerts,
                onAddClick = {
                    editingItem = null
                    showAddDialog = true
                },
                onEditMedication = { item ->
                    editingItem = item
                    showAddDialog = true
                },
                onDeleteMedication = { item ->
                    viewModel.deleteMedication(item)
                },
                onNavigateToInteractions = { selectedTab = 1 },
                modifier = Modifier.padding(innerPadding)
            )

            1 -> InteractionsScreen(
                medications = medications,
                alerts = interactionAlerts,
                isAnalyzing = isAnalyzingInteractions,
                onRunCheck = { viewModel.runInteractionCheck() },
                modifier = Modifier.padding(innerPadding)
            )

            2 -> ChecklistScreen(
                medications = medications,
                adherenceLogs = adherenceLogs,
                selectedDate = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) },
                onSetAdherence = { id, status -> viewModel.setAdherence(id, status) },
                modifier = Modifier.padding(innerPadding)
            )
        }

        // Add/Edit Dialog
        if (showAddDialog) {
            AddMedicationDialog(
                initialItem = editingItem,
                searchSuggestions = searchSuggestions,
                isSearching = isSearching,
                onSearchQueryChanged = { query -> viewModel.onSearchQueryChanged(query) },
                onDismiss = {
                    showAddDialog = false
                    editingItem = null
                },
                onSave = { name, dosage, frequency, category, purpose, notes ->
                    val currentEdit = editingItem
                    if (currentEdit != null) {
                        viewModel.updateMedication(
                            currentEdit.copy(
                                name = name,
                                dosage = dosage,
                                frequency = frequency,
                                category = category,
                                purpose = purpose,
                                notes = notes
                            )
                        )
                    } else {
                        viewModel.addMedication(name, dosage, frequency, category, purpose, notes)
                    }
                    showAddDialog = false
                    editingItem = null
                }
            )
        }

        // PDF Dialog
        pdfFile?.let { file ->
            PdfExportDialog(
                context = context,
                pdfFile = file,
                onDismiss = { viewModel.clearPdfFile() }
            )
        }
    }
}
