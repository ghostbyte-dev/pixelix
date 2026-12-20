package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.FediseaInstance
import com.daniebeler.pfpixelix.domain.model.FediseaServersResponse
import com.daniebeler.pfpixelix.domain.model.FediseaSoftware
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedApi
import com.daniebeler.pfpixelix.domain.service.utils.Resource
import com.daniebeler.pfpixelix.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@Inject
@SingleIn(AppScope::class)
class FediseaService(
    private val api: PixelfedApi,
    private val cache: FediseaCache
) {

    fun getSoftwareFromFedisea(slug: String): Flow<Resource<FediseaSoftware>> = loadResource {
        cache.getSoftware(slug) ?: api.getSoftwareFromFedisea(slug).also {
            cache.saveSoftware(slug, it)
        }
    }

    fun getServerFromFedisea(slug: String): Flow<Resource<FediseaInstance>> = loadResource {
        cache.getServer(slug) ?: api.getServerFromFedisea(domain = slug).also {
            cache.saveServer(slug, it)
        }
    }

    fun getOpenServers(
        search: String,
        backendType: BackendType,
        limit: Int
    ): Flow<Resource<FediseaServersResponse>> = loadResource {
        val softwareName = if (backendType == BackendType.PIXELFED) "pixelfed" else "Vernissage"
        api.getOpenServers(search, software = softwareName, size = limit)
    }
}
