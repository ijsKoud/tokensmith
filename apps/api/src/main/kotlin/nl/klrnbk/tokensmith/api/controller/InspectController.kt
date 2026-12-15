package nl.klrnbk.tokensmith.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import nl.klrnbk.tokensmith.api.controller.docs.InternalErrorResponse
import nl.klrnbk.tokensmith.api.controller.docs.NotAJwtResponse
import nl.klrnbk.tokensmith.api.controller.docs.UnauthorizedResponse
import nl.klrnbk.tokensmith.api.facade.InspectFacade
import nl.klrnbk.tokensmith.api.models.requests.InspectTokenRequest
import nl.klrnbk.tokensmith.api.models.responses.InspectTokenResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Inspect")
@UnauthorizedResponse
@InternalErrorResponse
class InspectController(private val facade: InspectFacade) {
    @PostMapping("/v1/inspect")
    @Operation(summary = "Look into a token", description = "Shows header and claims, and checks signature, expiry and issuer.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @NotAJwtResponse
    fun inspect(@RequestBody request: InspectTokenRequest): InspectTokenResponse = facade.inspect(request.token)
}
