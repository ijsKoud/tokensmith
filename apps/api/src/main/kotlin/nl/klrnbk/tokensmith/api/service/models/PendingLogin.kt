package nl.klrnbk.tokensmith.api.service.models

import nl.klrnbk.tokensmith.providers.clients.models.Provider
import org.springframework.security.oauth2.jwt.Jwt

data class PendingLogin(val user: Jwt, val app: String, val provider: Provider, val verifier: String, val scopes: String)
