package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.domain.model.ServerPlatform
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ServerPlatformServiceTest {

    @Test
    fun mapsDomainsToPlatformsAndSkipsUnknownPlatforms() {
        val content = """{"mastodon": ["Mastodon.Social"], "pixelfed": ["pixelfed.social"], "other": ["other.social"]}"""

        assertEquals(
            mapOf(
                "mastodon.social" to ServerPlatform.MASTODON,
                "pixelfed.social" to ServerPlatform.PIXELFED
            ),
            parseServerPlatforms(Json, content)
        )
    }

    @Test
    fun accountDomainIsTakenFromUrl() {
        assertEquals("pixelfed.social", Account(url = "https://pixelfed.social/daniel").domain)
        assertEquals("pixelfed.social", Account(url = "https://pixelfed.social").domain)
        assertEquals("", Account().domain)
    }
}
