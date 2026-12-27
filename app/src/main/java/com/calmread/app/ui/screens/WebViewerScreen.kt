package com.calmread.app.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.ReaderBodySkeleton
import com.calmread.app.ui.theme.LocalCalmReadExtras
import java.net.URI

/**
 * Theme-matched built-in WebView viewer for external links & papers.
 * - Matches Paper / Sepia / Night / E-Ink background immediately (no white flash!)
 * - Enables Android WebView Algorithmic Darkening / Force Dark in Night mode
 * - Applies gentle CSS color-scheme / sepia / grayscale styling for visual harmony
 * - Shows a calm skeleton veil until initial page pixels arrive
 * - If a site asks for human verification (e.g., Cloudflare), user can complete it
 *   directly in the visible page or tap Open in Browser.
 */
@SuppressLint("SetJavaScriptEnabled")
@Suppress("DEPRECATION")
@Composable
fun WebViewerScreen(
    url: String,
    title: String,
    themeMode: ReaderThemeMode,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalCalmHaptics.current
    val extras = LocalCalmReadExtras.current

    var loadProgress by remember { mutableIntStateOf(0) }
    var pageReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val hostLabel = remember(url) {
        runCatching { URI(url).host?.removePrefix("www.") ?: url }.getOrDefault(url)
    }
    val surfaceArgb = MaterialTheme.colorScheme.background.toArgb()
    val isNight = extras.isDark
    val isSepia = themeMode == ReaderThemeMode.SEPIA
    val isEInk = extras.isEInk

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                haptics?.tick()
                if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { hostLabel },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = hostLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = {
                haptics?.tick()
                pageReady = false
                webViewRef?.reload()
            }) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reload",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = {
                haptics?.tap()
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }) {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = "Open in browser",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            CalmDivider()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(surfaceArgb)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false

                        // Match active CalmRead theme natively inside WebView
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            settings.isAlgorithmicDarkeningAllowed = isNight
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            settings.forceDark = if (isNight) {
                                WebSettings.FORCE_DARK_ON
                            } else {
                                WebSettings.FORCE_DARK_OFF
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = false

                            override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                super.onPageFinished(view, loadedUrl)
                                view?.let { injectThemeStyle(it, isNight, isSepia, isEInk) }
                                pageReady = true
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                if (newProgress >= 35) pageReady = true
                            }
                        }
                        loadUrl(url)
                        webViewRef = this
                    }
                },
                update = { view ->
                    view.setBackgroundColor(surfaceArgb)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        view.settings.isAlgorithmicDarkeningAllowed = isNight
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        view.settings.forceDark = if (isNight) {
                            WebSettings.FORCE_DARK_ON
                        } else {
                            WebSettings.FORCE_DARK_OFF
                        }
                    }
                },
                onRelease = { view ->
                    view.stopLoading()
                    view.destroy()
                }
            )

            // Calm themed loading cover (prevents blinding white flash on open)
            androidx.compose.animation.AnimatedVisibility(
                visible = !pageReady,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(if (isEInk) 0 else 260))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "Opening $hostLabel…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ReaderBodySkeleton()
                    ReaderBodySkeleton()
                }
            }
        }
    }
}

private fun injectThemeStyle(
    webView: WebView,
    isNight: Boolean,
    isSepia: Boolean,
    isEInk: Boolean
) {
    val css = when {
        isNight -> ":root { color-scheme: dark !important; } body { background-color: #111315 !important; color: #ECEAE4 !important; } a { color: #88B9AC !important; }"
        isSepia -> "html { filter: sepia(0.32) contrast(0.96) !important; background-color: #F4ECDC !important; }"
        isEInk -> "html { filter: grayscale(1) contrast(1.18) !important; background-color: #FFFFFF !important; }"
        else -> ""
    }
    if (css.isBlank()) return
    val js = """
        (function() {
            var id = 'calmread-theme-style';
            var existing = document.getElementById(id);
            if (existing) existing.remove();
            var style = document.createElement('style');
            style.id = id;
            style.innerHTML = ${"\""}$css${"\""};
            document.head && document.head.appendChild(style);
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}
