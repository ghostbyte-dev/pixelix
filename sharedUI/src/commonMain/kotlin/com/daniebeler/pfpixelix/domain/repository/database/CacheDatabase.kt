package com.daniebeler.pfpixelix.domain.repository.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.daniebeler.pfpixelix.utils.KmpContext
import com.daniebeler.pfpixelix.utils.io
import kotlinx.coroutines.Dispatchers

/**
 * Holds re-fetchable data only: on a schema change just bump [Database.version], the old content
 * is dropped instead of migrated.
 */
@Database(
    entities = [CachedSoftware::class, CachedServer::class],
    version = 1,
    exportSchema = false
)
@ConstructedBy(CacheDatabaseConstructor::class)
abstract class CacheDatabase : RoomDatabase() {
    abstract fun fediseaDao(): FediseaDao
}

// Room generates the actual implementations.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object CacheDatabaseConstructor : RoomDatabaseConstructor<CacheDatabase> {
    override fun initialize(): CacheDatabase
}

internal const val CACHE_DATABASE_NAME = "cache.db"

/** Database builder with the platform specific file location and SQLite driver. */
internal expect fun cacheDatabaseBuilder(context: KmpContext): RoomDatabase.Builder<CacheDatabase>

fun createCacheDatabase(context: KmpContext): CacheDatabase =
    cacheDatabaseBuilder(context)
        .setQueryCoroutineContext(Dispatchers.io)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
