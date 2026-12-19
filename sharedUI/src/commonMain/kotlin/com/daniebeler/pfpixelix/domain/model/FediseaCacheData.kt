package com.daniebeler.pfpixelix.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CacheEntry<T>(
    val data: T,
    val timestamp: Long,
)

@Serializable
data class FediseaCacheData(
    val softwareCache: Map<String, CacheEntry<FediseaSoftware>> = emptyMap(),
    val serverCache: Map<String, CacheEntry<FediseaInstance>> = emptyMap(),
)
