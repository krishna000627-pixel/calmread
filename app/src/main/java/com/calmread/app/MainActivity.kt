package com.calmread.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calmread.app.ui.navigation.CalmReadNavHost
import com.calmread.app.ui.theme.CalmReadTheme
import com.calmread.app.ui.viewmodel.CalmReadViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CalmReadViewModel = viewModel()
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            CalmReadTheme(themeMode = prefs.readerTheme) {
                CalmReadNavHost(viewModel = viewModel)
            }
        }
    }
}
