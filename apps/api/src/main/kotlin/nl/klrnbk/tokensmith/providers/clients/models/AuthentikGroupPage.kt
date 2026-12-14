package nl.klrnbk.tokensmith.providers.clients.models

/** One page of `GET /core/groups/`. */
data class AuthentikGroupPage(val pagination: AuthentikPagination, val results: List<AuthentikGroup>)
