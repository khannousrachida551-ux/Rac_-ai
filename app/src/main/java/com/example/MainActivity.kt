package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.core.configureAppCheck
import com.example.ui.RacAiRoot
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RacAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        // STEP 2: Enable dark-styled edge-to-edge system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // STEP 3: Render RAC AI RTL Compose UI
        setContent {
            RacAiTheme {
                RacAiRoot()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RacAiPreview() {
    RacAiTheme {
        AuthScreen(onAuthSuccess = {})
    }
}
