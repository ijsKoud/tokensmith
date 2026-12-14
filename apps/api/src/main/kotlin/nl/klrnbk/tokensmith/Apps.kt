package nl.klrnbk.tokensmith

import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

const val GROUP_PREFIX = "tokensmith-"
const val ADMIN_GROUP = "${GROUP_PREFIX}admins"

/** A group `tokensmith-<slug>` opts an application in and lets its members use it. */
@Component
class Access(private val authentik: Authentik) {
    fun applications(user: Jwt): List<Application> {
        val mine = user.getClaimAsStringList("groups").orEmpty().toSet()
        return authentik.groupNames(GROUP_PREFIX)
            .filter { it != ADMIN_GROUP && (ADMIN_GROUP in mine || it in mine) }
            .mapNotNull { authentik.application(it.removePrefix(GROUP_PREFIX)) }
    }

    /** 404 for both "does not exist" and "not yours", so slugs cannot be probed. */
    fun require(user: Jwt, slug: String): Application {
        val mine = user.getClaimAsStringList("groups").orEmpty()
        val group = GROUP_PREFIX + slug
        val allowed = group != ADMIN_GROUP && (ADMIN_GROUP in mine || group in mine) &&
            group in authentik.groupNames(group)
        return (if (allowed) authentik.application(slug) else null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No such application")
    }
}

data class AppView(val slug: String, val name: String)

@RestController
@RequestMapping("/v1/apps")
class AppController(private val access: Access, private val history: History) {
    @GetMapping
    fun list(@AuthenticationPrincipal user: Jwt) = access.applications(user).map { AppView(it.slug, it.name) }

    @GetMapping("/{slug}/history")
    fun history(@AuthenticationPrincipal user: Jwt, @PathVariable slug: String): List<HistoryEntry> {
        access.require(user, slug)
        return history.latest(slug)
    }
}
