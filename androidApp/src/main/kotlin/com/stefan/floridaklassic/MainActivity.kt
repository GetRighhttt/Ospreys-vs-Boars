package com.stefan.floridaklassic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.stefan.floridaclassic.AndroidGame

/**
 * Starts the Android app and displays the shared Compose screen.
 *
 * Android calls [onCreate] when it creates the activity. [setContent] hosts
 * [AndroidGame], and edge-to-edge drawing lets the arena handle safe drawing insets.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val systemBars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            AndroidGame { useDarkIcons ->
                systemBars.isAppearanceLightStatusBars = useDarkIcons
                systemBars.isAppearanceLightNavigationBars = useDarkIcons
            }
        }
    }
}
