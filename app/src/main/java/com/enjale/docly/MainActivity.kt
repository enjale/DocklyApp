package com.enjale.docly

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enjale.docly.settings.AppPreferences
import com.enjale.docly.ui.DocklyApp
import com.enjale.docly.ui.design.AppearanceMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparentBar = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = transparentBar, navigationBarStyle = transparentBar)
        val preferences = AppPreferences(applicationContext)
        val decor = window.decorView
        var firstThemeReady = false
        // Keep the platform starting window until the persisted appearance has been applied.
        decor.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!firstThemeReady) return false
                decor.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        setContent {
            val savedAppearance by preferences.appearance.collectAsStateWithLifecycle(initialValue = null)
            val appearance = savedAppearance ?: return@setContent
            DocklyApp(appearance, preferences::setAppearance)
            SideEffect {
                val light = appearance == AppearanceMode.Light
                WindowCompat.getInsetsController(window, decor).apply {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
                firstThemeReady = true
            }
        }
    }
}
