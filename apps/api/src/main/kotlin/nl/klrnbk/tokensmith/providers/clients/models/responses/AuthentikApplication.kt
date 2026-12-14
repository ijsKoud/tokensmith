package nl.klrnbk.tokensmith.providers.clients.models.responses

/** `GET /core/applications/{slug}/`. [provider] is the id of its provider, absent for link-only applications. */
data class AuthentikApplication(val slug: String, val name: String, val provider: Int?)
