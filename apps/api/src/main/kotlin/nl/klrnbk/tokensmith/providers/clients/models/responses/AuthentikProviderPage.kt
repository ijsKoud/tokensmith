package nl.klrnbk.tokensmith.providers.clients.models.responses

import nl.klrnbk.tokensmith.providers.clients.models.nested.AuthentikProviderSummary

/** `GET /providers/oauth2/?client_id=`. */
data class AuthentikProviderPage(val results: List<AuthentikProviderSummary>)
