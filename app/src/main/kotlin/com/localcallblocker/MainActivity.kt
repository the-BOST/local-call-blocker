package com.localcallblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localcallblocker.ui.nav.AppNavigation
import com.localcallblocker.ui.onboarding.OnboardingScreen
import com.localcallblocker.ui.theme.LocalCallBlockerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            LocalCallBlockerTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val viewModel: MainViewModel = hiltViewModel()
                    val onboardingComplete by viewModel.onboardingComplete.collectAsStateWithLifecycle()
                    when (onboardingComplete) {
                        null -> Unit // brief loading; window background is shown
                        false -> OnboardingScreen(onFinished = { /* flow flips to AppNavigation */ })
                        true -> AppNavigation()
                    }
                }
            }
        }
    }
}
