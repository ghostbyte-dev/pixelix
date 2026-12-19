package com.daniebeler.pfpixelix.domain.repository.serializers

import androidx.datastore.core.okio.OkioSerializer
import com.daniebeler.pfpixelix.domain.model.FediseaCacheData
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

object FediseaCacheSerializer : OkioSerializer<FediseaCacheData> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: FediseaCacheData
        get() = FediseaCacheData()

    override suspend fun readFrom(source: BufferedSource): FediseaCacheData {
        return try {
            val string = source.readUtf8()
            if (string.isBlank()) {
                defaultValue
            } else {
                json.decodeFromString(FediseaCacheData.serializer(), string)
            }
        } catch (e: SerializationException) {
            e.printStackTrace()
            defaultValue
        } catch (e: Throwable) {
            e.printStackTrace()
            defaultValue
        }
    }

    override suspend fun writeTo(t: FediseaCacheData, sink: BufferedSink) {
        sink.write(
            json.encodeToString(FediseaCacheData.serializer(), t).encodeToByteArray(),
        )
    }
}
