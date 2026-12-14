package nl.klrnbk.tokensmith.providers.clients.models.responses

import com.fasterxml.jackson.annotation.JsonAlias

/** Answer of Authentik's token endpoint. */
data class AuthentikTokenResponse(
    @JsonAlias("access_token") val accessToken: String,
    @JsonAlias("id_token") val idToken: String? = null,
    @JsonAlias("expires_in") val expiresIn: Long? = null,
    val scope: String? = null,
)
