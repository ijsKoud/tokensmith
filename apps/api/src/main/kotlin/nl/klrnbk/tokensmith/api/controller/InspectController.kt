package nl.klrnbk.tokensmith.api.controller

import nl.klrnbk.tokensmith.api.facade.InspectFacade
import nl.klrnbk.tokensmith.api.models.InspectTokenRequest
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class InspectController(private val facade: InspectFacade) {
    @PostMapping("/v1/inspect")
    fun inspect(@RequestBody request: InspectTokenRequest) = facade.inspect(request.token)
}
