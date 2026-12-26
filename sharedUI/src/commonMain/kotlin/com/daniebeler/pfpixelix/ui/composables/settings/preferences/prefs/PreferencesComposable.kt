package com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.domain.service.platform.PlatformFeatures
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.AutoplayVideoPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.CaptionTemplate
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.ClearCachePref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.ContributePref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.CustomizeAppIconPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.DefaultHomeTab
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.DefaultLicensePref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.DefaultVisibilityPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.DeleteAccountPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.DoubleTapToLike
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.HideAltTextButtonPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.HideMetadataPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.HideSensitiveContentPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.LogoutPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.MoreSettingsPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.NotificationSettingsPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.RepostSettingsPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.ShowNewPostButtonPref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.SwipeBetweenTimelines
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.TextSizePref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.ThemePref
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.prefs.UseInAppBrowserPref
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.app_customization
import pixelix.app.generated.resources.close
import pixelix.app.generated.resources.content_settings
import pixelix.app.generated.resources.new_post_settings
import pixelix.app.generated.resources.other
import pixelix.app.generated.resources.settings
import pixelix.app.generated.resources.version_code
import pixelix.app.generated.resources.version_commit_hash
import pixelix.app.generated.resources.version_name

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesComposable(
    navController: AppNavigator,
    drawerState: DrawerState,
    closePreferencesDrawer: () -> Unit,
    viewModel: PreferencesViewModel = metroViewModel(key = "preferences-viewmodel-key")
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(scrollBehavior = scrollBehavior, title = {
                Text(
                    text = stringResource(Res.string.settings),
                    style = MaterialTheme.typography.headlineSmall
                )
            }, navigationIcon = {
                IconButton(onClick = {
                    closePreferencesDrawer()
                }) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.close), contentDescription = ""
                    )
                }
            })
        }) { paddingValues ->
        Column(
            Modifier.padding(paddingValues).padding(horizontal = 18.dp).fillMaxSize()
                .verticalScroll(state = rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.content_settings),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            HideSensitiveContentPref()

            HideAltTextButtonPref()

            if (viewModel.capabilities.value.post.showCameraMetadata) {
                HideMetadataPref()
            }

            AutoplayVideoPref()

            if (viewModel.capabilities.value.profile.showRepostSettings) {
                RepostSettingsPref { viewModel.openRepostSettings() }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.app_customization),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))


            if (PlatformFeatures.customAppIcon) {
                val icon = viewModel.appIcon.collectAsState()
                CustomizeAppIconPref(navController, closePreferencesDrawer, icon.value)
            }

            val showNotificationSettings = PlatformFeatures.supportsPushNotifications &&
                viewModel.capabilities.value.general.supportsPushNotifications
            if (showNotificationSettings) {
                NotificationSettingsPref(navController, closePreferencesDrawer)
            }

            ThemePref(isFirst = !PlatformFeatures.customAppIcon && !showNotificationSettings)
            TextSizePref()
            DefaultHomeTab()

            if (PlatformFeatures.inAppBrowser) {
                UseInAppBrowserPref()
            }

            DoubleTapToLike()

            SwipeBetweenTimelines()

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(Res.string.new_post_settings),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            ShowNewPostButtonPref()
            CaptionTemplate(viewModel.suggestionsManager)
            DefaultVisibilityPref(viewModel.capabilities.value)
            if (viewModel.capabilities.value.newPost.supportLicenses) {
                DefaultLicensePref()
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.other).replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            ClearCachePref(drawerState)

            ContributePref { url -> viewModel.openUrl(url) }

            MoreSettingsPref { viewModel.openMoreSettingsPage() }

            LogoutPref { viewModel.logout() }

            DeleteAccountPref { viewModel.openDeleteAccountPage() }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Pixelix v${stringResource(Res.string.version_name)} " +
                    "(${stringResource(Res.string.version_code)}) · " +
                    stringResource(Res.string.version_commit_hash),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}