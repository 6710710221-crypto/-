package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RoadInspectApp
import com.example.ui.RoadViewModel
import com.example.ui.theme.RoadInspectTheme

class MainActivity : ComponentActivity() {
    private var deepLinkDestination by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkDestination = extractDeepLink(intent)

        setContent {
            RoadInspectTheme {
                val vm: RoadViewModel = viewModel()
                RoadInspectApp(
                    viewModel = vm,
                    deepLinkDestination = deepLinkDestination
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLinkDestination = extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "roadinspect") return null
        val host = data.host.orEmpty()
        val path = data.path.orEmpty()
        return when {
            host == "report" -> "report"
            host == "case" && path.length > 1 -> "case/${path.removePrefix("/")}"
            else -> null
        }
    }
}
