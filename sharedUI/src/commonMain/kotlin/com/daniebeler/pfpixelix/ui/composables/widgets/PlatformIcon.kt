package com.daniebeler.pfpixelix.ui.composables.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.ServerPlatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.lemmy_logo
import pixelix.app.generated.resources.loops_logo
import pixelix.app.generated.resources.mastodon_logo
import pixelix.app.generated.resources.misskey_logo
import pixelix.app.generated.resources.peertube_logo
import pixelix.app.generated.resources.pixelfed_logo
import pixelix.app.generated.resources.vernissage_logo

/** Platforms by lowercase server domain. */
val LocalServerPlatforms = compositionLocalOf<Map<String, ServerPlatform>> { emptyMap() }

/** Logo of the platform the account's server runs on, or nothing if the server is unknown. */
@Composable
fun PlatformIcon(account: Account, modifier: Modifier = Modifier) {
    val domain = remember(account.url) { account.domain.lowercase() }
    val platform = LocalServerPlatforms.current[domain] ?: return

    Image(
        painter = painterResource(platform.logo),
        contentDescription = platform.key,
        modifier = modifier.padding(start = 4.dp).size(14.dp)
    )
}

private val ServerPlatform.logo: DrawableResource
    get() = when (this) {
        ServerPlatform.MASTODON -> Res.drawable.mastodon_logo
        ServerPlatform.PIXELFED -> Res.drawable.pixelfed_logo
        ServerPlatform.VERNISSAGE -> Res.drawable.vernissage_logo
        ServerPlatform.LEMMY -> Res.drawable.lemmy_logo
        ServerPlatform.LOOPS -> Res.drawable.loops_logo
        ServerPlatform.MISSKEY -> Res.drawable.misskey_logo
        ServerPlatform.PEERTUBE -> Res.drawable.peertube_logo
    }
