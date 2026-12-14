package nl.klrnbk.tokensmith.providers.clients.models

import com.fasterxml.jackson.annotation.JsonAlias

data class Provider(
    @JsonAlias("client_id") val clientId: String,
    // Only present when the service account may change this provider.
    @JsonAlias("client_secret") val clientSecret: String? = null,
    @JsonAlias("client_type") val clientType: String = "confidential",
)
