package com.daniebeler.pfpixelix.ui.composables.profile

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

@Composable
actual fun DisableDialogWindowEffects() {
    val view = LocalView.current
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.apply {
            setDimAmount(0f)
            setWindowAnimations(-1) // no platform enter/exit animation, ours is the only one

            // The dark scrim is drawn behind the system bars: use light icons and no extra
            // system scrim behind the navigation buttons
            WindowCompat.getInsetsController(this, decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isNavigationBarContrastEnforced = false
            }
        }
    }
}
