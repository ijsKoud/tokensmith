package nl.klrnbk.tokensmith.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import nl.klrnbk.tokensmith.providers.datasource.models.TokenType

/** One issued token in an application's history. The token itself is never kept. */
data class HistoryEntryResponse(
    @field:Schema(description = "Who asked for it", example = "daan")
    val username: String,
    @field:Schema(description = "Application slug", example = "argo-cd")
    val app: String,
    @field:Schema(description = "Machine token or your own user token", example = "M2M")
    val type: TokenType,
    @field:Schema(description = "Space separated", example = "openid profile")
    val scopes: String,
    @field:Schema(example = "2026-12-15T09:30:00Z")
    val createdAt: Instant,
)
