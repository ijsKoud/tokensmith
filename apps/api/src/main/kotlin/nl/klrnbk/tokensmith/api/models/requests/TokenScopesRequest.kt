package nl.klrnbk.tokensmith.api.models.requests

import io.swagger.v3.oas.annotations.media.Schema

/** Optional body when asking for a token. */
data class TokenScopesRequest(
    @field:Schema(description = "Left out means every scope the application offers", example = "[\"openid\", \"profile\"]")
    val scopes: List<String>? = null,
)
