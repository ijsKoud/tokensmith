package nl.klrnbk.tokensmith.providers.clients.models.nested

/** Paging block of Authentik's list endpoints; [next] is 0 on the last page. */
data class AuthentikPagination(val next: Int = 0)
