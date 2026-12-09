package com.stefan.floridaklassic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    private var resumed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val systemBars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            AndroidGame(resumed = resumed) { useDarkIcons ->
                systemBars.isAppearanceLightStatusBars = useDarkIcons
                systemBars.isAppearanceLightNavigationBars = useDarkIcons
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }
}
