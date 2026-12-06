package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.configureAppCheck
import com.example.ui.navigation.KuyogAppNavigation
import com.example.ui.theme.KuyogLiveTheme

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: KuyogAppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure Firebase App Check before any Compose UI or Firebase AI Logic calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        appContainer = KuyogAppContainer(applicationContext)

        setContent {
            val appViewModel: AppViewModel = viewModel(
                factory = AppViewModel.factory(appContainer)
            )
            val prefs by appViewModel.preferences.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        appContainer.voiceController.stop()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            KuyogLiveTheme(themeMode = prefs.themeMode) {
                KuyogAppNavigation(
                    container = appContainer,
                    appViewModel = appViewModel
                )
            }
        }
    }

    override fun onDestroy() {
        if (::appContainer.isInitialized) {
            appContainer.voiceController.release()
        }
        super.onDestroy()
    }
}
