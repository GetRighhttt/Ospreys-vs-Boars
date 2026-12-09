package com.stefan.floridaclassic

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.ComposeUIViewController
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchSteering
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.UIUserInterfaceIdiomPhone

/**
 * Exposes the shared [App] as a UIKit view controller for the SwiftUI launcher.
 *
 * ComposeUIViewController hosts Compose content inside iOS. Kotlin exports
 * this top-level function through the FloridaClassicShared framework.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
fun MainViewController() = ComposeUIViewController {
    val steering = when (UIDevice.currentDevice.userInterfaceIdiom) {
        UIUserInterfaceIdiomPhone, UIUserInterfaceIdiomPad -> TouchSteering.Thumbstick
        else -> TouchSteering.Standard
    }
    CompositionLocalProvider(LocalTouchSteering provides steering) {
        App(enableSoundtrack = true, enableSoundEffects = true)
    }
}
