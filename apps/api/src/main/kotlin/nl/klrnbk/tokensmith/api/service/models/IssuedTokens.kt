package nl.klrnbk.tokensmith.api.service.models

import nl.klrnbk.tokensmith.api.models.Tokens
import org.springframework.security.oauth2.jwt.Jwt

data class IssuedTokens(val user: Jwt, val app: String, val tokens: Tokens, val scopes: String)
