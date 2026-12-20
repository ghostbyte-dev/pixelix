package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.model.Credentials
import com.daniebeler.pfpixelix.domain.model.SessionStorage
import com.daniebeler.pfpixelix.domain.service.capabilities.Capabilities
import com.daniebeler.pfpixelix.domain.service.pixelfed.PixelfedAuthService
import com.daniebeler.pfpixelix.domain.service.vernissage.VernissageAuthService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.Url
import kotlinx.coroutines.flow.Flow

interface AuthService {
    companion object {
        const val clientName = "pixelix"
        const val grantType = "authorization_code"
        val domainRegex: Regex =
            "^((\\*)|((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)|((\\*\\.)?([a-zA-Z0-9-]+\\.){0,5}[a-zA-Z0-9-][a-zA-Z0-9-]+\\.[a-zA-Z]{2,63}?))\$".toRegex()
    }

    val activeUser: Flow<String?>
    val activeUserName: Flow<String?>

    suspend fun auth(host: String)

    suspend fun openSessionIfExist(key: String? = null)

    fun isValidHost(host: String): Boolean = domainRegex.matches(host)

    suspend fun deleteSession(keyParam: String? = null)

    suspend fun getAvailableSessions(): SessionStorage

    suspend fun updateSessionAvatar(accountId: String, avatarUrl: String)

    fun getCurrentSession(): Credentials?
    fun getCurrentCapabilities(): Capabilities

    fun getServerUrl(host: String): Url {
        require(isValidHost(host)) { "The host is invalid '$host'" }
        return Url("https://$host/")
    }
}

@Inject
@SingleIn(AppScope::class)
class AuthServiceDelegate(
    private val session: Session,
    private val pixelfed: PixelfedAuthService,
    private val vernissage: VernissageAuthService
) : AuthService {

    private val current: AuthService
        get() = when (session.backendType.value) {
            BackendType.VERNISSAGE -> vernissage
            else -> pixelfed
        }
    override val activeUser: Flow<String?> = current.activeUser
    override val activeUserName: Flow<String?> = current.activeUserName

    override suspend fun auth(host: String) = current.auth(host)

    override suspend fun openSessionIfExist(key: String?) = current.openSessionIfExist(key)

    override suspend fun deleteSession(keyParam: String?) = current.deleteSession(keyParam)

    override suspend fun getAvailableSessions(): SessionStorage = current.getAvailableSessions()

    override suspend fun updateSessionAvatar(accountId: String, avatarUrl: String) =
        current.updateSessionAvatar(accountId, avatarUrl)

    override fun getCurrentSession(): Credentials? = current.getCurrentSession()
    override fun getCurrentCapabilities(): Capabilities = current.getCurrentCapabilities()
}