package com.afrina.aimuse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.rememberNavController
import com.afrina.aimuse.ai.RuntimeErrorMonitor
import com.afrina.aimuse.ai.configureAppCheck
import com.afrina.aimuse.navigation.AfrinaNavGraph
import com.afrina.aimuse.ui.theme.AfrinaAimuseTheme
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AfrinaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install lightweight local crash/error capture for AI self-diagnosis
        RuntimeErrorMonitor.install(this)
        // Configure Firebase App Check before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val isRtlEnabled by viewModel.isRtlEnabled.collectAsState()
            val layoutDirection = if (isRtlEnabled) LayoutDirection.Rtl else LayoutDirection.Ltr

            AfrinaAimuseTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        val navController = rememberNavController()
                        AfrinaNavGraph(navController = navController, viewModel = viewModel)
                    }
                }
            }
        }
    }
}
