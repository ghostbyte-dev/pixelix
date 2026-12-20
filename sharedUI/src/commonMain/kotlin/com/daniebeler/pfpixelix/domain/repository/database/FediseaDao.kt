package com.daniebeler.pfpixelix.domain.repository.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface FediseaDao {
    @Query("SELECT * FROM CachedSoftware WHERE cacheKey = :key AND cachedAt >= :minCachedAt")
    suspend fun getSoftware(key: String, minCachedAt: Long): CachedSoftware?

    @Query("SELECT * FROM CachedServer WHERE cacheKey = :key AND cachedAt >= :minCachedAt")
    suspend fun getServer(key: String, minCachedAt: Long): CachedServer?

    @Upsert
    suspend fun saveSoftware(software: CachedSoftware)

    @Upsert
    suspend fun saveServer(server: CachedServer)

    @Query("DELETE FROM CachedSoftware WHERE cachedAt < :minCachedAt")
    suspend fun deleteExpiredSoftware(minCachedAt: Long)

    @Query("DELETE FROM CachedServer WHERE cachedAt < :minCachedAt")
    suspend fun deleteExpiredServers(minCachedAt: Long)

    @Query("DELETE FROM CachedSoftware")
    suspend fun clearSoftware()

    @Query("DELETE FROM CachedServer")
    suspend fun clearServers()
}
