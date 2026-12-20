package com.daniebeler.pfpixelix.domain.service.vernissage

import androidx.datastore.core.DataStore
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.model.SessionStorage
import com.daniebeler.pfpixelix.domain.repository.vernissage.VernissageAuthApi.Companion.createVernissageAuthApi
import com.daniebeler.pfpixelix.domain.service.general.Session
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.Url
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

@Inject
@SingleIn(AppScope::class)
class VernissageTokenRefresher(
    private val session: Session,
    private val sessionStorage: DataStore<SessionStorage>,
    private val json: Json
) {
    private val refreshMutex = Mutex()

    suspend fun refreshSessionToken(credentials: Credentials): Credentials {
        val targetKey = credentials.key()
        return refreshMutex.withLock {
            val storedCreds = sessionStorage.data.first().sessions[targetKey] ?: credentials
            if (storedCreds.token != credentials.token) {
                return@withLock storedCreds
            }

            val authApi = createVernissageAuthApi(Url(storedCreds.serverUrl), json)
            val token = authApi.getTokenRefresh(
                clientId = storedCreds.clientId,
                refreshToken = storedCreds.refreshToken,
                grantType = "refresh_token"
            )

            val updatedCred = storedCreds.copy(
                token = token.accessToken,
                refreshToken = token.refreshToken
            )
            sessionStorage.updateData { data ->
                if (!data.sessions.containsKey(targetKey)) {
                    data
                } else {
                    data.copy(sessions = data.sessions + (targetKey to updatedCred))
                }
            }
            if (session.credentials.value?.key() == targetKey) {
                session.setCredentials(updatedCred)
            }
            updatedCred
        }
    }
}
