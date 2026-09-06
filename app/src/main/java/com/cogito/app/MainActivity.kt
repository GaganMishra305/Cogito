package com.cogito.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cogito.app.ui.navigation.NavGraph
import com.cogito.app.ui.theme.CogitoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as CogitoApplication

        setContent {
            CogitoTheme {
                NavGraph(app = app)
            }
        }
    }
}
