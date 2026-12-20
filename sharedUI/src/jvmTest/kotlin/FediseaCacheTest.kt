import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.daniebeler.pfpixelix.domain.model.FediseaInstance
import com.daniebeler.pfpixelix.domain.model.FediseaSoftware
import com.daniebeler.pfpixelix.domain.repository.database.CacheDatabase
import com.daniebeler.pfpixelix.domain.repository.database.CachedSoftware
import com.daniebeler.pfpixelix.domain.service.general.FediseaCache
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FediseaCacheTest {
    private val database = Room.inMemoryDatabaseBuilder<CacheDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val cache = FediseaCache(database.fediseaDao())

    private val software = FediseaSoftware(identifier = "pixelfed", name = "Pixelfed", totalUsers = 5)
    private val server = FediseaInstance(
        domain = "pixelfed.social",
        software = "pixelfed",
        version = "1.0",
        openRegistration = true,
        localComments = 3
    )

    @AfterTest
    fun tearDown() = database.close()

    @Test
    fun returnsSavedEntriesIgnoringCase() = runBlocking {
        cache.saveSoftware("Pixelfed", software)
        cache.saveServer("Pixelfed.Social", server)

        assertEquals(software, cache.getSoftware("pixelfed"))
        assertEquals(server, cache.getServer("pixelfed.social"))
    }

    @Test
    fun ignoresExpiredEntries() = runBlocking {
        database.fediseaDao().saveSoftware(CachedSoftware("pixelfed", cachedAt = 0, software))

        assertNull(cache.getSoftware("pixelfed"))
    }

    @Test
    fun clearCacheRemovesEverything() = runBlocking {
        cache.saveSoftware("pixelfed", software)
        cache.saveServer("pixelfed.social", server)

        cache.clearCache()

        assertNull(cache.getSoftware("pixelfed"))
        assertNull(cache.getServer("pixelfed.social"))
    }
}
