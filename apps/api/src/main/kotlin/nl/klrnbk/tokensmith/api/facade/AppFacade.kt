package nl.klrnbk.tokensmith.api.facade

import nl.klrnbk.tokensmith.api.models.AppView
import nl.klrnbk.tokensmith.api.models.HistoryEntry
import nl.klrnbk.tokensmith.api.service.AccessService
import nl.klrnbk.tokensmith.api.service.HistoryService
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service

@Service
class AppFacade(private val access: AccessService, private val history: HistoryService) {
    fun list(user: Jwt): List<AppView> = access.applications(user).map { AppView(it.slug, it.name) }

    fun history(user: Jwt, slug: String): List<HistoryEntry> {
        access.require(user, slug)
        return history.latest(slug)
    }
}
