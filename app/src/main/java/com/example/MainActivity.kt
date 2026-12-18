package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.NexifyApp
import com.example.ui.NexifyViewModel
import com.example.ui.theme.NexifyTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    val app = application as NexifyApplication
    val viewModel =
      ViewModelProvider(
        this,
        NexifyViewModel.Factory(
          app,
          app.container.musicRepository,
          app.container.audioEngine,
          app.container.installedGamesManager,
        ),
      )[NexifyViewModel::class.java]

    setContent {
      NexifyTheme {
        NexifyApp(viewModel = viewModel)
      }
    }
  }
}
