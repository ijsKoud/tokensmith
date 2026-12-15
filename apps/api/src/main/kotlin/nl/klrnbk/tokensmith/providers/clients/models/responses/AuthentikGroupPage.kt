package nl.klrnbk.tokensmith.providers.clients.models.responses

import nl.klrnbk.tokensmith.providers.clients.models.nested.AuthentikGroup
import nl.klrnbk.tokensmith.providers.clients.models.nested.AuthentikPagination

/** One page of `GET /core/groups/`. */
data class AuthentikGroupPage(val pagination: AuthentikPagination, val results: List<AuthentikGroup>)
