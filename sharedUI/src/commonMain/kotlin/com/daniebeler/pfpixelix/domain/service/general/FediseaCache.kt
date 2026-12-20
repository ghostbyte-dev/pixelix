package com.daniebeler.pfpixelix.domain.service.general

import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.FediseaInstance
import com.daniebeler.pfpixelix.domain.model.FediseaSoftware
import com.daniebeler.pfpixelix.domain.repository.database.CachedServer
import com.daniebeler.pfpixelix.domain.repository.database.CachedSoftware
import com.daniebeler.pfpixelix.domain.repository.database.FediseaDao
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@Inject
@SingleIn(AppScope::class)
class FediseaCache(
    private val dao: FediseaDao,
) {
    suspend fun getSoftware(slug: String): FediseaSoftware? = ignoreErrors {
        dao.getSoftware(slug.lowercase(), minCachedAt())?.software
    }

    suspend fun saveSoftware(slug: String, software: FediseaSoftware) {
        ignoreErrors {
            dao.deleteExpiredSoftware(minCachedAt())
            dao.saveSoftware(CachedSoftware(slug.lowercase(), now(), software))
        }
    }

    suspend fun getServer(domain: String): FediseaInstance? = ignoreErrors {
        dao.getServer(domain.lowercase(), minCachedAt())?.server
    }

    suspend fun saveServer(domain: String, instance: FediseaInstance) {
        ignoreErrors {
            dao.deleteExpiredServers(minCachedAt())
            dao.saveServer(CachedServer(domain.lowercase(), now(), instance))
        }
    }

    suspend fun clearCache() {
        ignoreErrors {
            dao.clearSoftware()
            dao.clearServers()
        }
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private fun minCachedAt(): Long = now() - CACHE_TTL.inWholeMilliseconds

    /** A broken cache must never prevent the data from being loaded from the network. */
    private suspend fun <T> ignoreErrors(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.e("Fedisea cache error", e)
        null
    }

    private companion object {
        val CACHE_TTL = 48.hours
    }
}
