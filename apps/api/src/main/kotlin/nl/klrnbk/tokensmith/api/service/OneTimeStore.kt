package nl.klrnbk.tokensmith.api.service

import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

private val random = SecureRandom()

/** 256 random bits, URL safe. */
fun randomSecret(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))

/**
 * Single-use values that expire.
 * shortcut: held in memory, so run one replica and a restart drops pending logins; move to Postgres for more.
 */
class OneTimeStore<T : Any>(private val ttl: Duration) {
    private val values = ConcurrentHashMap<String, Pair<Instant, T>>()

    fun put(value: T): String {
        val now = Instant.now()
        values.values.removeIf { it.first < now }
        return randomSecret().also { values[it] = now + ttl to value }
    }

    fun take(key: String): T? = values.remove(key)?.takeIf { it.first > Instant.now() }?.second
}
