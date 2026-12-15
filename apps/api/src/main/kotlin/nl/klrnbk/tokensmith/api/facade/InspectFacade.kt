package nl.klrnbk.tokensmith.api.facade

import nl.klrnbk.tokensmith.api.models.responses.InspectTokenResponse
import nl.klrnbk.tokensmith.api.service.InspectService
import org.springframework.stereotype.Service

@Service
class InspectFacade(private val inspector: InspectService) {
    fun inspect(token: String): InspectTokenResponse = inspector.inspect(token)
}
