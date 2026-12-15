package nl.klrnbk.tokensmith.api.service

import nl.klrnbk.tokensmith.providers.clients.AuthentikClient
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikApplication
import org.springframework.http.HttpStatus
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

private const val GROUP_PREFIX = "tokensmith-"
private const val ADMIN_GROUP = "${GROUP_PREFIX}admins"

/** A group `tokensmith-<slug>` opts an application in and lets its members use it. */
@Service
class AccessService(private val authentik: AuthentikClient) {
    fun applications(user: Jwt): List<AuthentikApplication> {
        val mine = user.getClaimAsStringList("groups").orEmpty().toSet()
        return authentik.groupNames(GROUP_PREFIX)
            .filter { it != ADMIN_GROUP && (ADMIN_GROUP in mine || it in mine) }
            .mapNotNull { authentik.application(it.removePrefix(GROUP_PREFIX)) }
    }

    /** 404 for both "does not exist" and "not yours", so slugs cannot be probed. */
    fun require(user: Jwt, slug: String): AuthentikApplication {
        val mine = user.getClaimAsStringList("groups").orEmpty()
        val group = GROUP_PREFIX + slug
        val allowed = group != ADMIN_GROUP && (ADMIN_GROUP in mine || group in mine) &&
            group in authentik.groupNames(group)
        return (if (allowed) authentik.application(slug) else null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No such application")
    }
}
