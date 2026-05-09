package com.duna.gitbrowse.sdk.internal.data.cache

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/**
 * `DataStore<CacheSnapshot>` serializer.  Uses kotlinx.serialization
 * JSON because (a) we already need it for Retrofit, (b) the cache file
 * stays human-readable for debugging, and (c) it's far less ceremony
 * than introducing protoc just for two top-level maps.
 */
internal class CacheSnapshotSerializer(
    private val json: Json = DefaultJson,
) : Serializer<CacheSnapshot> {

    override val defaultValue: CacheSnapshot = CacheSnapshot.EMPTY

    override suspend fun readFrom(input: InputStream): CacheSnapshot {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return defaultValue
        return try {
            json.decodeFromString(CacheSnapshot.serializer(), bytes.decodeToString())
        } catch (e: SerializationException) {
            throw CorruptionException("Cannot read cache snapshot", e)
        }
    }

    override suspend fun writeTo(t: CacheSnapshot, output: OutputStream) {
        val bytes = json.encodeToString(CacheSnapshot.serializer(), t).encodeToByteArray()
        output.write(bytes)
    }

    companion object {
        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
