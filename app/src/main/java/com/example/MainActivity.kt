package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.remote.RxNavService
import com.example.data.repository.InteractionAnalyzer
import com.example.data.repository.MedicationRepository
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MedStackTheme
import com.example.ui.viewmodel.MedicationViewModel
import com.example.ui.viewmodel.MedicationViewModelFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MedicationViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room Database & DAOs
        val database = AppDatabase.getInstance(this)
        val medicationDao = database.medicationDao()
        val adherenceDao = database.adherenceDao()

        // 2. Initialize Retrofit & RxNav API Service
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(RxNavService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        val rxNavService = retrofit.create(RxNavService::class.java)

        // 3. Initialize Interaction Analyzer & Repository
        val interactionAnalyzer = InteractionAnalyzer(rxNavService)
        val repository = MedicationRepository(
            medicationDao = medicationDao,
            adherenceDao = adherenceDao,
            rxNavService = rxNavService,
            interactionAnalyzer = interactionAnalyzer
        )

        // 4. Initialize ViewModel
        val factory = MedicationViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[MedicationViewModel::class.java]

        // Seed sample data on first launch so user can immediately test
        viewModel.seedSampleDataIfEmpty()

        setContent {
            MedStackTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        viewModel = viewModel,
                        modifier = Modifier
                    )
                }
            }
        }
    }
}
