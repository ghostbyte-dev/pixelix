package com.daniebeler.pfpixelix.ui.composables.post_editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.dialogs.compose.PickerResultLauncher
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.files
import pixelix.app.generated.resources.photo
import pixelix.app.generated.resources.select_from_files
import pixelix.app.generated.resources.select_from_gallery
import pixelix.app.generated.resources.select_images_description

@Composable
fun EmptyImageTab(
    galleryLauncher: PickerResultLauncher,
    filesLauncher: PickerResultLauncher
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxHeight().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(Res.string.select_images_description), textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))

            val buttonSize = ButtonDefaults.MediumContainerHeight
            Button(
                contentPadding = ButtonDefaults.contentPaddingFor(buttonSize, hasStartIcon = true),
                onClick = {
                    galleryLauncher.launch()
                },
            ) {

                Icon(
                    vectorResource(Res.drawable.photo),
                    contentDescription = "",
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonSize)),
                )
                Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(buttonSize)))
                Text(
                    stringResource(Res.string.select_from_gallery),
                    style = ButtonDefaults.textStyleFor(buttonSize)
                )
            }
            Spacer(Modifier.height(12.dp))

            val smallerButtonSize = ButtonDefaults.ExtraSmallContainerHeight
            Button(
                contentPadding = ButtonDefaults.contentPaddingFor(
                    smallerButtonSize,
                    hasStartIcon = true
                ),
                onClick = {
                    filesLauncher.launch()
                },
            ) {
                Icon(
                    vectorResource(Res.drawable.files),
                    contentDescription = "",
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(smallerButtonSize)),
                )
                Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(smallerButtonSize)))
                Text(
                    stringResource(Res.string.select_from_files),
                    style = ButtonDefaults.textStyleFor(smallerButtonSize)
                )
            }
        }
    }
}
