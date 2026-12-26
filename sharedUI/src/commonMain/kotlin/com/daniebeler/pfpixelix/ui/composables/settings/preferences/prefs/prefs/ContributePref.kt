package com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.daniebeler.pfpixelix.ui.composables.contribute.ContributeBottomSheet
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.basic.SettingPref
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.chevron_right
import pixelix.app.generated.resources.coffee
import pixelix.app.generated.resources.support_headline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributePref(openUrl: (url: String) -> Unit) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var showBottomSheet by remember { mutableStateOf(false) }

    SettingPref(
        icon = Res.drawable.coffee,
        title = stringResource(Res.string.support_headline),
        trailingContent = {
            Icon(
                imageVector = vectorResource(Res.drawable.chevron_right), contentDescription = null
            )
        },
        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 5),
        onClick = { showBottomSheet = true }
    )

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState
        ) {
            ContributeBottomSheet(openUrl)
        }
    }
}
