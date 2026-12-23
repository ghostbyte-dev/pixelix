package com.daniebeler.pfpixelix.domain.service.general

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.ServerPlatform
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import pixelix.app.generated.resources.Res

/** Knows which platform a server runs on, based on the list bundled with the app. */
@Inject
@SingleIn(AppScope::class)
class ServerPlatformService(
    private val json: Json
) {
    private val platformsState = MutableStateFlow<Map<String, ServerPlatform>>(emptyMap())

    /** Platforms by lowercase server domain, empty until [load] is done. */
    val platforms: StateFlow<Map<String, ServerPlatform>> = platformsState.asStateFlow()

    suspend fun load() {
        try {
            platformsState.value = withContext(Dispatchers.Default) {
                parseServerPlatforms(json, Res.readBytes("files/servers.json").decodeToString())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e("Could not load the server list", e)
        }
    }
}

/** Expects the domains grouped by platform key, platforms unknown to the app are skipped. */
internal fun parseServerPlatforms(json: Json, content: String): Map<String, ServerPlatform> {
    val domainsByPlatform = json.decodeFromString<Map<String, List<String>>>(content)
    return buildMap {
        ServerPlatform.entries.forEach { platform ->
            domainsByPlatform[platform.key]?.forEach { domain -> put(domain.lowercase(), platform) }
        }
    }
}
