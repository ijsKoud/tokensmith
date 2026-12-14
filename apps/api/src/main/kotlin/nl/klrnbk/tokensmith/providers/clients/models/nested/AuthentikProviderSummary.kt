package nl.klrnbk.tokensmith.providers.clients.models.nested

import com.fasterxml.jackson.annotation.JsonAlias

/** Which application a provider belongs to, for tokens of a global issuer that only name the client id. */
data class AuthentikProviderSummary(@JsonAlias("assigned_application_slug") val applicationSlug: String?)
