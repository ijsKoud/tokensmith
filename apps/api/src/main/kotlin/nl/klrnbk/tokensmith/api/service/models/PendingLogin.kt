package nl.klrnbk.tokensmith.api.service.models

import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikProvider
import org.springframework.security.oauth2.jwt.Jwt

/** A login that was started and has not come back from Authentik yet, keyed by the OAuth2 state. */
data class PendingLogin(val user: Jwt, val app: String, val provider: AuthentikProvider, val verifier: String, val scopes: String)
