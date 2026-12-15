package nl.klrnbk.tokensmith.providers.clients.models.responses

import com.fasterxml.jackson.annotation.JsonAlias

/** The application's public discovery document; [scopes] are all it offers. */
data class AuthentikOpenIdConfiguration(@JsonAlias("scopes_supported") val scopes: List<String>)
