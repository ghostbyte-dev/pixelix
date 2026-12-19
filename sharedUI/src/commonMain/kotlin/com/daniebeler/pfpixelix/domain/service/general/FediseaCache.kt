package com.daniebeler.pfpixelix.domain.service.general

import androidx.datastore.core.DataStore
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.CacheEntry
import com.daniebeler.pfpixelix.domain.model.FediseaCacheData
import com.daniebeler.pfpixelix.domain.model.FediseaInstance
import com.daniebeler.pfpixelix.domain.model.FediseaSoftware
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlin.time.Clock

@Inject
@SingleIn(AppScope::class)
class FediseaCache(
    private val dataStore: DataStore<FediseaCacheData>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var memoryCache = FediseaCacheData()

    init {
        dataStore.data.onEach { memoryCache = it }.launchIn(scope)
    }

    suspend fun getSoftware(slug: String): FediseaSoftware? {
        val key = slug.lowercase()
        val entry = getCacheData().softwareCache[key] ?: return null
        return if (isEntryValid(entry)) entry.data else null
    }

    suspend fun saveSoftware(slug: String, software: FediseaSoftware) {
        val now = Clock.System.now().toEpochMilliseconds()
        val key = slug.lowercase()
        updateCache { current ->
            current.copy(
                softwareCache = current.softwareCache + (key to CacheEntry(software, now)),
            )
        }
    }

    suspend fun getServer(domain: String): FediseaInstance? {
        val key = domain.lowercase()
        val entry = getCacheData().serverCache[key] ?: return null
        return if (isEntryValid(entry)) entry.data else null
    }

    suspend fun saveServer(domain: String, instance: FediseaInstance) {
        val now = Clock.System.now().toEpochMilliseconds()
        val key = domain.lowercase()
        updateCache { current ->
            current.copy(
                serverCache = current.serverCache + (key to CacheEntry(instance, now)),
            )
        }
    }

    suspend fun clearCache() {
        try {
            dataStore.updateData { FediseaCacheData() }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private suspend fun getCacheData(): FediseaCacheData {
        return runCatching { dataStore.data.first() }.getOrDefault(memoryCache)
    }

    private fun <T> isEntryValid(entry: CacheEntry<T>): Boolean {
        val now = Clock.System.now().toEpochMilliseconds()
        val age = now - entry.timestamp
        return age in 0L..CACHE_TTL_MS
    }

    private suspend fun updateCache(transform: (FediseaCacheData) -> FediseaCacheData) {
        try {
            dataStore.updateData { current ->
                val updated = transform(current)
                pruneExpired(updated)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private fun pruneExpired(data: FediseaCacheData): FediseaCacheData {
        val now = Clock.System.now().toEpochMilliseconds()
        val cutoff = now - CACHE_TTL_MS
        return data.copy(
            softwareCache = data.softwareCache.filterValues { it.timestamp >= cutoff },
            serverCache = data.serverCache.filterValues { it.timestamp >= cutoff },
        )
    }

    companion object {
        const val CACHE_TTL_MS = 48 * 60 * 60 * 1000L // 48 hours in milliseconds
    }
}
