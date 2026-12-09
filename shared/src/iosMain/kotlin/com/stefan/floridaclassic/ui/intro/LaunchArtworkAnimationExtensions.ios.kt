package com.stefan.floridaclassic.ui.intro

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/**
 * Reads the iOS Reduce Motion setting so the opening can skip the artwork animation.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal actual fun reduceOpeningMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
