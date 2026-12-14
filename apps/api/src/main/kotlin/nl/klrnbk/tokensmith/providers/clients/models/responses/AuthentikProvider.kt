package nl.klrnbk.tokensmith.providers.clients.models.responses

import com.fasterxml.jackson.annotation.JsonAlias

/** The OAuth2 settings of an application, needed to ask for its tokens. */
data class AuthentikProvider(
    @JsonAlias("client_id") val clientId: String,
    // Only present when the service account may change this provider.
    @JsonAlias("client_secret") val clientSecret: String? = null,
    @JsonAlias("client_type") val clientType: String = "confidential",
)
