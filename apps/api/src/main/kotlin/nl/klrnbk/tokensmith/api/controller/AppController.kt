package nl.klrnbk.tokensmith.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import nl.klrnbk.tokensmith.api.controller.docs.AppNotFoundResponse
import nl.klrnbk.tokensmith.api.controller.docs.InternalErrorResponse
import nl.klrnbk.tokensmith.api.controller.docs.UnauthorizedResponse
import nl.klrnbk.tokensmith.api.facade.AppFacade
import nl.klrnbk.tokensmith.api.models.responses.ApplicationResponse
import nl.klrnbk.tokensmith.api.models.responses.HistoryEntryResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/apps")
@Tag(name = "Applications")
@UnauthorizedResponse
@InternalErrorResponse
class AppController(private val facade: AppFacade) {
    @GetMapping
    @Operation(summary = "The applications you may get tokens for")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    fun list(@AuthenticationPrincipal user: Jwt): List<ApplicationResponse> = facade.list(user)

    @GetMapping("/{slug}/history")
    @Operation(summary = "Who got tokens for an application", description = "Newest first, at most 200, kept 90 days.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @AppNotFoundResponse
    fun history(
        @AuthenticationPrincipal user: Jwt,
        @Parameter(description = "Application slug", example = "argo-cd") @PathVariable slug: String,
    ): List<HistoryEntryResponse> = facade.history(user, slug)
}
