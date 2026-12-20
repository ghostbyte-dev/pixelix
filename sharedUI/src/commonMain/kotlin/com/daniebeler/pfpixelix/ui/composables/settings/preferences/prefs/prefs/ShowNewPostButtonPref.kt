package com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.daniebeler.pfpixelix.di.LocalAppComponent
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.basic.SwitchPref
import org.jetbrains.compose.resources.stringResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.add_circle
import pixelix.app.generated.resources.show_new_post_button

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShowNewPostButtonPref() {
    val prefs = LocalAppComponent.current.preferences
    val state = remember { mutableStateOf(prefs.showNewPostButtonInNavBar) }
    LaunchedEffect(state.value) {
        prefs.showNewPostButtonInNavBar = state.value
    }
    SwitchPref(
        icon = Res.drawable.add_circle,
        title = stringResource(Res.string.show_new_post_button),
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 4),
        state = state
    )
}