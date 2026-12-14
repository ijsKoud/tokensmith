package nl.klrnbk.tokensmith.api.facade

import nl.klrnbk.tokensmith.api.models.responses.ApplicationResponse
import nl.klrnbk.tokensmith.api.models.responses.HistoryEntryResponse
import nl.klrnbk.tokensmith.api.service.AccessService
import nl.klrnbk.tokensmith.api.service.HistoryService
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service

@Service
class AppFacade(private val access: AccessService, private val history: HistoryService) {
    fun list(user: Jwt): List<ApplicationResponse> = access.applications(user).map { ApplicationResponse(it.slug, it.name) }

    fun history(user: Jwt, slug: String): List<HistoryEntryResponse> {
        access.require(user, slug)
        return history.latest(slug)
    }
}
