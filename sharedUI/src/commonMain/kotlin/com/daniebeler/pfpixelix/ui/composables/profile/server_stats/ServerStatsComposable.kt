package com.daniebeler.pfpixelix.ui.composables.profile.server_stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.FediseaInstance
import com.daniebeler.pfpixelix.domain.model.FediseaSoftware
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.CardButton
import com.daniebeler.pfpixelix.utils.StringFormat
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.active_users
import pixelix.app.generated.resources.chevron_right
import pixelix.app.generated.resources.closed
import pixelix.app.generated.resources.fediverse_logo
import pixelix.app.generated.resources.instance_version
import pixelix.app.generated.resources.instances
import pixelix.app.generated.resources.license_label
import pixelix.app.generated.resources.open
import pixelix.app.generated.resources.registration
import pixelix.app.generated.resources.total_posts
import pixelix.app.generated.resources.total_users

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DomainSoftwareComposable(
    domain: String,
    viewModel: ServerStatsViewModel = metroViewModel(key = "serverstats$domain")
) {
    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    LaunchedEffect(Unit) {
        viewModel.getData(domain)
    }

    if (!viewModel.statsState.isLoading) {
        AsyncImage(
            model = viewModel.statsState.fediSoftware?.iconUrl ?: Res.drawable.fediverse_logo,
            error = painterResource(Res.drawable.fediverse_logo),
            contentDescription = "",
            modifier = Modifier.height(24.dp).clickable { showBottomSheet = true })
    } else {
        LoadingComposable(Modifier.size(24.dp))
    }


    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showBottomSheet = false
            }, sheetState = sheetState
        ) {
            ServerStatsSheet(
                instance = viewModel.statsState.fediServer,
                software = viewModel.statsState.fediSoftware,
                onClick = { viewModel.openUrl(it) })
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
fun ServerStatsSheetPreview() {
    MaterialTheme {
        ServerStatsSheet(
            FediseaInstance(
                title = "pixelix.social",
                domain = "pixelix.social",
                software = "Pixelfed",
                version = "0.12.6",
                thumbnailUrl = "https://pixelix.social/storage/headers/IVMjtLwQxSUYNuaA0JXuyzuP5gEOnqHF85hXWjm9.png",
                sourceUrl = "https://github.com/pixelfed/pixelfed",
                localPosts = 206,
                totalUsers = 130,
                description = "The Pixelfed instance by the developers of Pixelix",
                localComments = 0,
                softwareLogoUrl = "https://assets.fedisea.surf/logos/pixelfed.svg",
                activeUsersMonth = 36,
                activeUsersHalfyear = 86,
                openRegistration = true
            ), FediseaSoftware(
                identifier = "pixelfed",
                name = "Pixelfed",
                website = "https://pixelfed.org",
                sourceCode = "https://github.com/pixelfed/pixelfed",
                description = "Photo Sharing. For Everyone.",
                license = "AGPL",
                joinUrl = "https://pixelfed.org/servers",
                instances = 742,
                activeUsersHalfyear = 431983,
                activeUsersMonth = 91921,
                totalUsers = 1067454,
                localPosts = 46076236,
                localComments = 0,
                iconUrl = "https://assets.fedisea.surf/logos/pixelfed.svg"
            ), onClick = {})
    }
}

@Composable
fun ServerStatsSheet(
    instance: FediseaInstance?, software: FediseaSoftware?, onClick: (url: String) -> Unit
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.verticalScroll(scrollState).fillMaxWidth()
        ) {
            Text(
                text = "Software and server",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(start = 16.dp, bottom = 12.dp)
            )
            software?.let {
                StatsCard(
                    icon = software.iconUrl,
                    showIcon = true,
                    thumbnail = null,
                    name = software.name,
                    identifier = software.identifier,
                    description = software.description,
                    stats = buildList {
                        add(
                            Pair(
                                stringResource(Res.string.instances),
                                StringFormat.groupDigits(software.instances)
                            )
                        )
                        add(
                            Pair(
                                stringResource(Res.string.total_users),
                                StringFormat.groupDigits(software.totalUsers)
                            )
                        )
                        add(
                            Pair(
                                stringResource(Res.string.active_users),
                                StringFormat.groupDigits(software.activeUsersMonth)
                            )
                        )
                        add(
                            Pair(
                                stringResource(Res.string.total_posts),
                                StringFormat.groupDigits(software.localPosts)
                            )
                        )
                        software.license?.let {
                            add(
                                Pair(
                                    stringResource(Res.string.license_label) + ":", software.license
                                )
                            )
                        }
                    },
                    website = software.website,
                    onClick = { onClick(software.website ?: "") })
            }
            instance?.let {
                StatsCard(
                    icon = null,
                    showIcon = false,
                    thumbnail = instance.thumbnailUrl,
                    name = instance.domain,
                    identifier = instance.domain,
                    description = instance.description,
                    stats = listOf(
                        Pair(
                            stringResource(Res.string.total_users),
                            StringFormat.groupDigits(instance.totalUsers)
                        ), Pair(
                            stringResource(Res.string.active_users),
                            StringFormat.groupDigits(instance.activeUsersMonth)
                        ), Pair(
                            stringResource(Res.string.total_posts),
                            StringFormat.groupDigits(instance.localPosts)
                        )
                    ),
                    secondStats = listOf(
                        Pair(
                            stringResource(Res.string.instance_version) + ":", instance.version
                        ), Pair(
                            stringResource(Res.string.registration) + ":",
                            if (instance.openRegistration) {
                                stringResource(Res.string.open)
                            } else {
                                stringResource(Res.string.closed)
                            }
                        )
                    ),
                    website = instance.domain,
                    onClick = { onClick("https://" + instance.domain) })
            }
            Box(Modifier.fillMaxWidth()) {
                Text(
                    buildAnnotatedString {
                        append("Powered by ")
                        val link = LinkAnnotation.Url(
                            "https://fedisea.surf", TextLinkStyles(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        )
                        withLink(link) { append("fedisea.surf") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun StatsCard(
    icon: String?,
    showIcon: Boolean,
    thumbnail: String?,
    name: String?,
    identifier: String,
    description: String?,
    stats: List<Pair<String, String>>,
    secondStats: List<Pair<String, String>>? = null,
    website: String?,
    onClick: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ), modifier = Modifier.fillMaxWidth()
    ) {
        thumbnail?.let {
            AsyncImage(
                model = it,
                contentDescription = "Instance Thumbnail",
                modifier = Modifier.fillMaxWidth()
            )
        }
        Column(
            Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showIcon) {
                    AsyncImage(
                        model = icon ?: Res.drawable.fediverse_logo,
                        error = painterResource(Res.drawable.fediverse_logo),
                        contentDescription = "",
                        modifier = Modifier.height(36.dp)
                    )
                }
                Text(
                    name ?: identifier,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            description?.let {
                Text(
                    it.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(
                Modifier.padding(vertical = 8.dp)
            )

            for (stat in stats) {
                StatCol(stat.first, stat.second)
            }

            secondStats?.let {
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp)
                )
                for (stat in secondStats) {
                    StatCol(stat.first, stat.second)
                }
            }

            Spacer(Modifier.height(12.dp))
            website?.let {
                CardButton(
                    leadingIcon = Res.drawable.open,
                    title = website,
                    desc = "Visit website",
                    trailingContent = Res.drawable.chevron_right,
                    onClick = onClick
                )
            }
        }
    }

}

@Composable
fun StatCol(title: String, value: String) {
    Row {
        Text(
            buildAnnotatedString {
                append("$title ")
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(value)
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}