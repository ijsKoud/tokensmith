package nl.klrnbk.tokensmith.api.service

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import nl.klrnbk.tokensmith.api.models.HistoryEntry
import nl.klrnbk.tokensmith.providers.datasource.models.TokenType
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service

private fun Instant.utc() = OffsetDateTime.ofInstant(this, ZoneOffset.UTC)

@Service
class HistoryService(private val db: JdbcClient) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Never receives the token itself. */
    fun record(user: Jwt, app: String, type: TokenType, scopes: String) {
        val username: String = user.getClaimAsString("preferred_username") ?: user.subject.orEmpty()
        log.info("token issued: user={} app={} type={} scopes={}", username, app, type, scopes)
        db.sql("INSERT INTO history (username, app, type, scopes, created_at) VALUES (?, ?, ?, ?, ?)")
            .params(username, app, type.name, scopes.take(2000), Instant.now().utc())
            .update()
    }

    fun latest(app: String): List<HistoryEntry> = db
        .sql("SELECT * FROM history WHERE app = ? ORDER BY created_at DESC LIMIT 200")
        .param(app)
        .query { row, _ ->
            HistoryEntry(
                row.getString("username"),
                row.getString("app"),
                TokenType.valueOf(row.getString("type")),
                row.getString("scopes"),
                row.getObject("created_at", OffsetDateTime::class.java).toInstant(),
            )
        }.list()

    @Scheduled(cron = "0 0 3 * * *")
    fun cleanUp() {
        db.sql("DELETE FROM history WHERE created_at < ?").param((Instant.now() - Duration.ofDays(90)).utc()).update()
    }
}
