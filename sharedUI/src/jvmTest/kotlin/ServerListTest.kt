import com.daniebeler.pfpixelix.domain.model.ServerPlatform
import com.daniebeler.pfpixelix.domain.service.general.parseServerPlatforms
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Guards the hand-edited server list that is bundled with the app. */
class ServerListTest {
    private val content = File("src/commonMain/composeResources/files/servers.json").readText()
    private val domainsByPlatform = Json.decodeFromString<Map<String, List<String>>>(content)

    @Test
    fun containsOnlyKnownPlatforms() {
        assertEquals(ServerPlatform.entries.map { it.key }.toSet(), domainsByPlatform.keys)
    }

    @Test
    fun containsEveryDomainOnlyOnce() {
        val domains = domainsByPlatform.values.flatten()
        assertEquals(emptySet(), domains.groupBy { it }.filterValues { it.size > 1 }.keys)
        assertEquals(domains.size, parseServerPlatforms(Json, content).size)
    }

    @Test
    fun containsPlainLowercaseDomains() {
        val domain = Regex("[a-z0-9-]+(\\.[a-z0-9-]+)+")
        assertEquals(emptyList(), domainsByPlatform.values.flatten().filterNot { domain.matches(it) })
    }
}
