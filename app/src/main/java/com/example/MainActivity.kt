package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.navigation.Nexa17App
import com.example.ui.theme.Nexa17Theme
import com.example.ui.viewmodel.NexaAppViewModel
import com.example.ui.viewmodel.NexaViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before any UI or ViewModel
        configureAppCheck(this, intent)

        // STEP 2: Dark edge-to-edge system bars matching NEXA17 deep black palette
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            Nexa17Theme {
                val appViewModel: NexaAppViewModel = viewModel(
                    factory = NexaViewModelFactory(application)
                )
                Nexa17App(viewModel = appViewModel)
            }
        }
    }
}
