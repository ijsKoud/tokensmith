package nl.klrnbk.tokensmith.api.models

import java.time.Instant
import nl.klrnbk.tokensmith.providers.datasource.models.TokenType

data class HistoryEntry(val username: String, val app: String, val type: TokenType, val scopes: String, val createdAt: Instant)
