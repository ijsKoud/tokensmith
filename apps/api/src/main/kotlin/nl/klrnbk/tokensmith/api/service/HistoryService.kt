package nl.klrnbk.tokensmith.api.service

import java.time.Duration
import java.time.Instant
import nl.klrnbk.tokensmith.api.models.responses.HistoryEntryResponse
import nl.klrnbk.tokensmith.providers.datasource.models.HistoryModel
import nl.klrnbk.tokensmith.providers.datasource.models.TokenType
import nl.klrnbk.tokensmith.providers.datasource.repositories.HistoryRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service

@Service
class HistoryService(private val repository: HistoryRepository) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Never receives the token itself. */
    fun record(user: Jwt, app: String, type: TokenType, scopes: String) {
        val username: String = user.getClaimAsString("preferred_username") ?: user.subject.orEmpty()
        log.info("token issued: user={} app={} type={} scopes={}", username, app, type, scopes)
        repository.save(HistoryModel(username, app, type, scopes.take(2000)))
    }

    fun latest(app: String): List<HistoryEntryResponse> = repository.findTop200ByAppOrderByCreatedAtDesc(app)
        .map { HistoryEntryResponse(it.username, it.app, it.type, it.scopes, it.createdAt) }

    @Scheduled(cron = "0 0 3 * * *")
    fun cleanUp() {
        repository.deleteByCreatedAtBefore(Instant.now() - Duration.ofDays(90))
    }
}
