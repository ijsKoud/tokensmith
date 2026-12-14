package nl.klrnbk.tokensmith.providers.clients.models.responses

import nl.klrnbk.tokensmith.providers.clients.models.other.AuthentikGroup
import nl.klrnbk.tokensmith.providers.clients.models.other.AuthentikPagination

/** One page of `GET /core/groups/`. */
data class AuthentikGroupPage(val pagination: AuthentikPagination, val results: List<AuthentikGroup>)
