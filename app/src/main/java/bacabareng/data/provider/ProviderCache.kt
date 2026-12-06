package bacabareng.data.provider

import bacabareng.core.common.cache.TtlDiskCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Instant

/** A cached response body with the instant it was fetched (for [ProviderResult.Success.fetchedAt]). */
data class CachedEntry(val body: String, val fetchedAt: Instant)

@Serializable
private data class CachedBody(val fetchedAtEpochMillis: Long, val body: String)

/**
 * Raw-body disk cache for provider responses, backed by [TtlDiskCache]. Entries expire [ttl]
 * after they were written; a corrupt entry is dropped and reported as a miss, never a crash.
 * Only successful GET bodies are stored — errors are never cached.
 */
class ProviderCache(
    directory: File,
    indexFile: File,
    ttl: Duration,
    scope: CoroutineScope,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val cache = TtlDiskCache(directory, indexFile, ttl, scope, now = now)

    suspend fun get(key: String): CachedEntry? {
        val file = cache.get(key) ?: return null
        return try {
            val envelope = withContext(ioDispatcher) { file.readText() }
                .let { json.decodeFromString<CachedBody>(it) }
            CachedEntry(envelope.body, Instant.fromEpochMilliseconds(envelope.fetchedAtEpochMillis))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            cache.remove(key)
            null
        }
    }

    suspend fun put(key: String, body: String, fetchedAt: Instant) {
        val envelope = json.encodeToString(CachedBody(fetchedAt.toEpochMilliseconds(), body))
        cache.put(key) { it.write(envelope.toByteArray()) }
    }

    suspend fun clear(): Int = cache.clear()
}
