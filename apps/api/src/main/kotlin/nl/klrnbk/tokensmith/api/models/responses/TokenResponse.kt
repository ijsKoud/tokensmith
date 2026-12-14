package nl.klrnbk.tokensmith.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** A freshly issued token. Shown once, never stored. */
data class TokenResponse(
    @field:Schema(description = "JWT to call the application with", example = "eyJhbGciOiJSUzI1NiIsImtpZCI6ImsxIn0.eyJpc3MiOiIuLi4ifQ.c2lnbmF0dXJl")
    val accessToken: String,
    @field:Schema(description = "JWT describing who it was issued to", example = "eyJhbGciOiJSUzI1NiIsImtpZCI6ImsxIn0.eyJpc3MiOiIuLi4ifQ.c2lnbmF0dXJl")
    val idToken: String? = null,
    @field:Schema(description = "Seconds until the access token expires", example = "300")
    val expiresIn: Long? = null,
    @field:Schema(description = "Granted scopes, space separated", example = "openid profile")
    val scope: String? = null,
)
