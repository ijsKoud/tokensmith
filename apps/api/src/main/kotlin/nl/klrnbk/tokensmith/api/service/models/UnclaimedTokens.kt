package nl.klrnbk.tokensmith.api.service.models

import nl.klrnbk.tokensmith.api.models.responses.TokenResponse
import org.springframework.security.oauth2.jwt.Jwt

/** Tokens of a finished login, waiting for the user who started it to claim them. */
data class UnclaimedTokens(val user: Jwt, val app: String, val tokens: TokenResponse, val scopes: String)
