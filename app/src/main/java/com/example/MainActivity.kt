package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.AppDatabase
import com.example.data.TimePilotRepository
import com.example.ui.TimePilotApp
import com.example.ui.TimePilotViewModel
import com.example.ui.TimePilotViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Room Database and Repository
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = TimePilotRepository(database)

    // Instantiate TimePilot ViewModel with its custom factory
    val factory = TimePilotViewModelFactory(application, repository)
    val viewModel = ViewModelProvider(this, factory)[TimePilotViewModel::class.java]

    setContent {
      val themeMode by viewModel.themeMode.collectAsState()
      MyApplicationTheme(themeMode = themeMode) { 
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
            TimePilotApp(viewModel = viewModel)
          }
        }
      }
    }
  }
}

