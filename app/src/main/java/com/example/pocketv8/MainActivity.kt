package com.example.pocketv8

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.pocketv8.data.SafetyRepository
import com.example.pocketv8.ui.AboutScreen
import com.example.pocketv8.ui.MainScreen
import com.example.pocketv8.ui.PocketV8Theme
import com.example.pocketv8.ui.PrivacyWebViewScreen
import com.example.pocketv8.ui.SafetyNoticeDialog
import com.example.pocketv8.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class Route { Main, About, Privacy }

class MainActivity : ComponentActivity() {

    // Owned by the Activity for this Demo. For background playback later, hand the
    // AudioEngine off to AudioForegroundService and bind to it from here.
    private val viewModel by lazy { MainViewModel(application) }
    private val safetyRepo by lazy { SafetyRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketV8Theme {
                val acknowledged by safetyRepo.acknowledged.collectAsState(initial = false)
                var route by rememberSaveable { mutableStateOf(Route.Main) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (route) {
                        Route.Main -> MainScreen(
                            viewModel = viewModel,
                            onAbout = { route = Route.About }
                        )
                        Route.About -> AboutScreen(
                            onBack = { route = Route.Main },
                            onPrivacy = { route = Route.Privacy }
                        )
                        Route.Privacy -> PrivacyWebViewScreen(onBack = { route = Route.About })
                    }
                }

                // First-launch safety notice; dismissed for good once accepted.
                if (!acknowledged) {
                    SafetyNoticeDialog(onUnderstand = {
                        lifecycleScope.launch { safetyRepo.setAcknowledged() }
                    })
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Release sensors + audio when the Activity is torn down.
        viewModel.destroy()
    }
}
