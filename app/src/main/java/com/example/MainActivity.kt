package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.components.NexaOfficialLogo
import com.example.ui.navigation.Nexa17App
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.Nexa17Theme
import com.example.ui.theme.NexaBrightCyan
import com.example.ui.theme.NexaIceGray
import com.example.ui.theme.NexaNavyCanvas
import com.example.ui.viewmodel.NexaAppViewModel
import com.example.ui.viewmodel.NexaAuthViewModel
import com.example.ui.viewmodel.NexaAuthViewModelFactory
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
                val authViewModel: NexaAuthViewModel = viewModel(
                    factory = NexaAuthViewModelFactory(application)
                )
                val accountState by authViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    authViewModel.trySilentSignIn(this@MainActivity)
                }

                val activeUser = accountState.currentUser
                when {
                    accountState.isInitializing -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NexaNavyCanvas)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                NexaOfficialLogo(size = 84.dp, cornerRadius = 22.dp)
                                Spacer(modifier = Modifier.height(16.dp))
                                CircularProgressIndicator(
                                    color = NexaBrightCyan,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Verificando sesión de NEXA17...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexaIceGray
                                )
                            }
                        }
                    }

                    activeUser == null -> {
                        AuthScreen(
                            isSigningIn = accountState.isSigningIn,
                            errorMessage = accountState.errorMessage,
                            onGoogleSignIn = { authViewModel.signInWithGoogle(this@MainActivity) }
                        )
                    }

                    else -> {
                        val activeUid = activeUser.uid
                        key(activeUid) {
                            val appViewModel: NexaAppViewModel = viewModel(
                                key = activeUid,
                                factory = NexaViewModelFactory(application, activeUid)
                            )
                            Nexa17App(
                                viewModel = appViewModel,
                                accountState = accountState,
                                onSignOut = { authViewModel.signOut() }
                            )
                        }
                    }
                }
            }
        }
    }
}
