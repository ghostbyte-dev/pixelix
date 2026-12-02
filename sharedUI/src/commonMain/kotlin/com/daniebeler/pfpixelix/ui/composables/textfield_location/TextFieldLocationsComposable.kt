package com.daniebeler.pfpixelix.ui.composables.textfield_location

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.daniebeler.pfpixelix.domain.model.Place
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposableDialog
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.city
import pixelix.app.generated.resources.country
import pixelix.app.generated.resources.globe
import pixelix.app.generated.resources.loading_cities
import pixelix.app.generated.resources.loading_countries
import pixelix.app.generated.resources.location

@Composable
fun TextFieldLocationsComposable(
    submit: (location: Place) -> Unit,
    initialValue: Place?,
    viewModel: TextFieldLocationsViewModel = metroViewModel(key = "textFieldLocationsViewModel")
) {

    LaunchedEffect(viewModel.locationsSuggestions.location) {
        viewModel.locationsSuggestions.location?.let { location ->
            submit(location)
        }
    }

    LaunchedEffect(initialValue) {
        initialValue?.let {
            viewModel.initializePlace(initialValue)
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var expanded by remember { mutableStateOf(false) }

    if (viewModel.capabilities.value.newPost.showCountryDropdown) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            TextField(
                value = viewModel.countriesState.country?.name ?: viewModel.countryText,
                onValueChange = { text ->
                    viewModel.changeCountryText(text)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                    .onFocusChanged { if (it.isFocused) expanded = true },
                label = { Text(stringResource(Res.string.country)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                leadingIcon = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.globe),
                        contentDescription = null
                    )
                },
                colors = TextFieldDefaults.colors(
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = MaterialTheme.shapes.medium,
                readOnly = false
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                if (viewModel.countriesState.isLoading) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.loading_countries)) },
                        onClick = {},
                        enabled = false
                    )
                } else if (viewModel.countriesState.error.isNotEmpty()) {
                    DropdownMenuItem(
                        text = { Text("Error: ${viewModel.countriesState.error}") },
                        onClick = {},
                        enabled = false
                    )
                } else {
                    viewModel.countriesState.filteredCountries.forEach { country ->
                        DropdownMenuItem(
                            text = { Text(country.name) },
                            onClick = {
                                viewModel.selectCountry(country)
                                expanded = false
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }
        }
    }


    ExposedDropdownMenuBox(
        expanded = viewModel.locationsDropdownOpen,
        onExpandedChange = { viewModel.locationsDropdownOpen = it }
    ) {
        val suggestion = viewModel.locationsSuggestions.location
        TextField(
            value = if (suggestion?.name != null) {
                if (viewModel.capabilities.value.newPost.showCountryDropdown) {
                    suggestion.name
                } else {
                    suggestion.name + ", " + suggestion.country?.name
                }
            } else {
                viewModel.locationText
            },
            onValueChange = { text ->
                viewModel.changeLocationText(text)
                viewModel.locationsDropdownOpen = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true),
            label = { Text(stringResource(Res.string.city)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = viewModel.locationsDropdownOpen)
            },
            leadingIcon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.location),
                    contentDescription = null
                )
            },
            colors = TextFieldDefaults.colors(
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.medium,
            readOnly = false
        )

        ExposedDropdownMenu(
            expanded = viewModel.locationsDropdownOpen,
            onDismissRequest = { viewModel.locationsDropdownOpen = false }
        ) {
            if (viewModel.locationsSuggestions.isLoading) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.loading_cities)) },
                    onClick = {},
                    enabled = false
                )
            } else if (viewModel.locationsSuggestions.error.isNotEmpty()) {
                DropdownMenuItem(
                    text = { Text("Error: ${viewModel.countriesState.error}") },
                    onClick = {},
                    enabled = false
                )
            } else {
                viewModel.locationsSuggestions.locations.forEach { location ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                (location.name ?: "undefined") + ", " + location.country?.name
                            )
                        },
                        onClick = {
                            submit(location)
                            viewModel.clickLocation(location)
                            viewModel.locationsDropdownOpen = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }
    }
    ErrorComposableDialog(viewModel.countriesState.error, {
        viewModel.countriesState =
            CountriesState()
    })
    ErrorComposableDialog(viewModel.locationsSuggestions.error, {
        viewModel.locationsSuggestions =
            LocationsState()
    })
}