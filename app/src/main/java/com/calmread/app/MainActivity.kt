package com.calmread.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.ui.navigation.CalmReadNavHost
import com.calmread.app.ui.theme.CalmReadTheme
import com.calmread.app.ui.viewmodel.CalmReadViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Read exact last-used theme synchronously BEFORE super/setContent to eliminate cold-start flash
        val cachedTheme = (application as CalmReadApp).repository.preferences.getCachedThemeMode()
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bootBgArgb = when (cachedTheme) {
            ReaderThemeMode.DARK -> Color.parseColor("#111315")
            ReaderThemeMode.SEPIA -> Color.parseColor("#F4ECDC")
            ReaderThemeMode.E_INK -> Color.WHITE
            ReaderThemeMode.LIGHT -> Color.parseColor("#FAF8F4")
            ReaderThemeMode.SYSTEM -> if (systemDark) Color.parseColor("#111315") else Color.parseColor("#FAF8F4")
        }
        val bootDark = cachedTheme == ReaderThemeMode.DARK ||
            (cachedTheme == ReaderThemeMode.SYSTEM && systemDark)

        window.decorView.setBackgroundColor(bootBgArgb)
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { bootDark },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { bootDark }
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !bootDark
            isAppearanceLightNavigationBars = !bootDark
        }

        setContent {
            val viewModel: CalmReadViewModel = viewModel()
            val prefs by viewModel.prefs.collectAsStateWithLifecycle(initialValue = null)
            var activeTheme by remember { mutableStateOf(cachedTheme) }
            prefs?.let { activeTheme = it.readerTheme }

            CalmReadTheme(themeMode = activeTheme) {
                CalmReadNavHost(viewModel = viewModel)
            }
        }
    }
}
