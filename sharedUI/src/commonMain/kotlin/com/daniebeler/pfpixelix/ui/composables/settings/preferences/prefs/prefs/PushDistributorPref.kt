package com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.daniebeler.pfpixelix.di.LocalAppComponent
import com.daniebeler.pfpixelix.ui.composables.widgets.CardButton
import com.daniebeler.pfpixelix.utils.KmpContext
import com.daniebeler.pfpixelix.utils.registerPushNotificationsForSessions
import kotlinx.coroutines.launch
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.component

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PushDistributorPref() {
    val showAlert = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val appComponent = LocalAppComponent.current
    val prefs = appComponent.preferences
    val distributor by prefs.pushDistributorFlow.collectAsState(prefs.pushDistributor)

    if (showAlert.value) {
        PushDistributorPrefDialog(
            distributor = distributor, {
            prefs.pushDistributor = it
        }, onDismiss = {
            showAlert.value = false

            scope.launch {
                val availableSessions = appComponent.authService.getAvailableSessions()
                registerPushNotificationsForSessions(
                    context = appComponent.context,
                    pushSubscriptionService = appComponent.pushSubscriptionService,
                    sessions = availableSessions.sessions.values,
                    distributorPreference = appComponent.preferences.pushDistributor,
                    setDistributorPreference = { distributor ->
                        appComponent.preferences.pushDistributor = distributor
                    }
                )
            }
        }, context = LocalAppComponent.current.context
        )
    }

    CardButton(
        leadingIcon = Res.drawable.component,
        title = "Select Distributor",
        desc = if (distributor == "com.daniebeler.pfpixelix") {
            "Google fallback"
        } else {
            distributor
        },
        onClick = { showAlert.value = true },
        cardColor = MaterialTheme.colorScheme.surfaceContainer,
        textColor = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
expect fun PushDistributorPrefDialog(
    distributor: String,
    setDistributor: (distributor: String) -> Unit,
    onDismiss: () -> Unit,
    context: KmpContext
)