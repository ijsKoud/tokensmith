package nl.klrnbk.tokensmith.api.models

import com.fasterxml.jackson.annotation.JsonAlias

/** Read from Authentik's snake_case, returned to the front-end in camelCase. */
data class Tokens(
    @JsonAlias("access_token") val accessToken: String,
    @JsonAlias("id_token") val idToken: String? = null,
    @JsonAlias("expires_in") val expiresIn: Long? = null,
    val scope: String? = null,
)
