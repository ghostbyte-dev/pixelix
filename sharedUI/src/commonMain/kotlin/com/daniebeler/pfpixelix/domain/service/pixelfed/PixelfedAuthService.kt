package com.daniebeler.pfpixelix.domain.service.pixelfed

import androidx.datastore.core.DataStore
import co.touchlab.kermit.Logger
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.model.SessionStorage
import com.daniebeler.pfpixelix.domain.repository.pixelfed.PixelfedAuthApi.Companion.createPixelfedAuthApi
import com.daniebeler.pfpixelix.domain.service.capabilities.Capabilities
import com.daniebeler.pfpixelix.domain.service.general.AuthService
import com.daniebeler.pfpixelix.domain.service.general.AuthService.Companion.clientName
import com.daniebeler.pfpixelix.domain.service.general.AuthService.Companion.grantType
import com.daniebeler.pfpixelix.domain.service.general.BackendType
import com.daniebeler.pfpixelix.domain.service.general.PushSubscriptionService
import com.daniebeler.pfpixelix.domain.service.general.Session
import com.daniebeler.pfpixelix.domain.service.platform.Platform
import com.daniebeler.pfpixelix.domain.service.platform.PreparedAuthData
import com.daniebeler.pfpixelix.domain.service.platform.redirectUrl
import com.daniebeler.pfpixelix.domain.service.search.SavedSearchesService
import com.daniebeler.pfpixelix.ui.events.SystemUrlHandler
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds

@Inject
@SingleIn(AppScope::class)
class PixelfedAuthService(
    private val urlHandler: SystemUrlHandler,
    private val session: Session,
    private val sessionStorage: DataStore<SessionStorage>,
    private val savedSearchesService: SavedSearchesService,
    private val json: Json,
    private val platform: Platform,
    private val pushSubscriptionService: PushSubscriptionService
) : AuthService {
    override val activeUser: Flow<String?> = session.credentials.map { it?.accountId }
    override val activeUserName: Flow<String?> = session.credentials.map { it?.acct }

    override suspend fun auth(host: String) {
        val serverUrl = getServerUrl(host)
        val api = createPixelfedAuthApi(serverUrl, json)
        val preparedAuthData = platform.consumePreparedAuthData()
        val client = try {
             preparedAuthData ?: api.getAuthData(
                clientName,
                platform.redirectUrl
            ).let { return@let PreparedAuthData(it.clientId, it.clientSecret) }
        } catch (e: Exception) {
            error("Failed to register App")
        }
        val clientId = client.clientId
        val clientSecret = requireNotNull(client.clientSecret) { "OAuth registration returned no client_secret" }

        val authUrl = URLBuilder("${serverUrl}oauth/authorize").apply {
            parameters.apply {
                append("response_type", "code")
                append("redirect_uri", platform.redirectUrl)
                append("client_id", clientId)
            }
        }.build()

        urlHandler.isAuthInProgress = true
        if (preparedAuthData == null) platform.openUrl(authUrl.toString())
        val redirectString = urlHandler.redirects.first()
        platform.dismissBrowser()

        if (redirectString == "CANCELLED") {
            error("User canceled the authentication flow.")
        }
        val redirect = Url(redirectString)
        val code = redirect.parameters["code"] ?: error("Redirect doesn't have a code")

        val token = api.getToken(
            clientId,
            clientSecret,
            code,
            platform.redirectUrl,
            grantType
        )

        val accountDto = api.verify("Bearer ${token.accessToken}")
        val account = accountDto.toDomain()
        val newCred = Credentials(
            accountId = requireNotNull(account.id),
            username = requireNotNull(account.username),
            acct = requireNotNull(account.acct),
            displayName = account.displayname ?: account.username,
            avatar = account.avatar ?: "",
            serverUrl = serverUrl.toString(),
            token = token.accessToken,
            refreshToken = token.refreshToken,
            clientId = clientId,
            clientSecret = clientSecret,
            createdAt = token.createdAt,
            backendType = BackendType.PIXELFED
        )
        updateSession(newCred)
    }

    private suspend fun updateSession(newCred: Credentials) {
        val targetKey = newCred.key()
        sessionStorage.updateData { data ->
            data.copy(
                sessions = data.sessions + (targetKey to newCred),
                activeKey = targetKey
            )
        }
        session.setCredentials(newCred)
    }

    override suspend fun openSessionIfExist(key: String?) {
        var resolvedCredentials: Credentials? = null
        sessionStorage.updateData { data ->
            val cred = if (key == null) {
                data.getActiveSession()
            } else {
                data.sessions[key]
            }
            resolvedCredentials = cred
            if (cred != null) {
                data.copy(activeKey = cred.key())
            } else {
                data
            }
        }
        session.setCredentials(resolvedCredentials)
    }

    override suspend fun deleteSession(keyParam: String?) {
        var removedCred: Credentials? = null
        var remainingSessions: Map<String, Credentials> = emptyMap()
        sessionStorage.updateData { data ->
            val key = keyParam ?: data.activeKey
            removedCred = key?.let { data.sessions[it] }
            val newSessions = data.sessions.filter { it.key != key }
            remainingSessions = newSessions
            val newId = if (data.activeKey == key) {
                newSessions.values.firstOrNull()?.key()
            } else {
                data.activeKey
            }
            data.copy(sessions = newSessions, activeKey = newId)
        }
        removedCred?.takeIf { it.backendType == BackendType.VERNISSAGE }?.let { cred ->
            platform.unregisterPushNotifications(cred.key())
            withContext(NonCancellable) {
                withTimeoutOrNull(4.seconds) {
                    runCatching {
                        pushSubscriptionService.unsubscribe(cred)
                    }.onFailure { e ->
                        Logger.w(tag = "PixelixPush", throwable = e) {
                            "Failed to unsubscribe push notifications on server for ${cred.key()}"
                        }
                    }
                }
            }
        }
        if (keyParam == null) {
            savedSearchesService.clearSavedSearches()
            openSessionIfExist()
        }
    }

    override suspend fun getAvailableSessions(): SessionStorage {
        return sessionStorage.data.first()
    }

    override suspend fun updateSessionAvatar(accountId: String, avatarUrl: String) {
        sessionStorage.updateData { data ->
            val updatedSessions = data.sessions.mapValues { (_, credentials) ->
                if (credentials.accountId == accountId) {
                    credentials.copy(avatar = avatarUrl)
                } else {
                    credentials
                }
            }

            data.copy(sessions = updatedSessions)
        }
        openSessionIfExist()
    }

    override fun getCurrentSession(): Credentials? {
        return session.credentials.value
    }

    override fun getCurrentCapabilities(): Capabilities {
        return session.capabilities.value
    }
}
