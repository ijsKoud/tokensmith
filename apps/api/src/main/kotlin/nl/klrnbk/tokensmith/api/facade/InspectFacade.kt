package nl.klrnbk.tokensmith.api.facade

import nl.klrnbk.tokensmith.api.models.Inspection
import nl.klrnbk.tokensmith.api.service.InspectService
import org.springframework.stereotype.Service

@Service
class InspectFacade(private val inspector: InspectService) {
    fun inspect(token: String): Inspection = inspector.inspect(token)
}
