package nl.klrnbk.tokensmith.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import nl.klrnbk.tokensmith.api.controller.docs.AppNotFoundResponse
import nl.klrnbk.tokensmith.api.controller.docs.AuthentikRefusedResponse
import nl.klrnbk.tokensmith.api.controller.docs.CodeNotFoundResponse
import nl.klrnbk.tokensmith.api.controller.docs.InternalErrorResponse
import nl.klrnbk.tokensmith.api.controller.docs.LoginExpiredResponse
import nl.klrnbk.tokensmith.api.controller.docs.MachineTokenRejectedResponse
import nl.klrnbk.tokensmith.api.controller.docs.UnauthorizedResponse
import nl.klrnbk.tokensmith.api.controller.docs.UserTokenRejectedResponse
import nl.klrnbk.tokensmith.api.facade.TokenFacade
import nl.klrnbk.tokensmith.api.models.requests.ClaimTokensRequest
import nl.klrnbk.tokensmith.api.models.requests.TokenScopesRequest
import nl.klrnbk.tokensmith.api.models.responses.TokenResponse
import nl.klrnbk.tokensmith.api.models.responses.UserLoginResponse
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Tokens")
@InternalErrorResponse
class TokenController(private val facade: TokenFacade) {
    @PostMapping("/v1/apps/{slug}/tokens/m2m")
    @Operation(summary = "Get a machine-to-machine token", description = "Issued to the application's own service account.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UnauthorizedResponse
    @AppNotFoundResponse
    @MachineTokenRejectedResponse
    @AuthentikRefusedResponse
    fun machineToken(
        @AuthenticationPrincipal user: Jwt,
        @Parameter(description = "Application slug", example = "argo-cd") @PathVariable slug: String,
        @RequestBody(required = false) request: TokenScopesRequest?,
    ): TokenResponse = facade.machineToken(user, slug, request)

    @PostMapping("/v1/apps/{slug}/tokens/user")
    @Operation(summary = "Start getting your own user token", description = "Returns the Authentik login to send the browser to.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UnauthorizedResponse
    @AppNotFoundResponse
    @UserTokenRejectedResponse
    fun startUserToken(
        @AuthenticationPrincipal user: Jwt,
        @Parameter(description = "Application slug", example = "argo-cd") @PathVariable slug: String,
        @RequestBody(required = false) request: TokenScopesRequest?,
    ): UserLoginResponse = facade.startUserToken(user, slug, request)

    /** Authentik sends the browser here. Unauthenticated: only the state says which login this is. */
    @GetMapping("/v1/callback")
    @Operation(summary = "Authentik's redirect after a login", description = "Called by the browser, not by the front-end.")
    @SecurityRequirements
    @ApiResponse(
        responseCode = "302",
        description = "On to the front-end with ?code=, or ?error=login_denied or ?error=exchange_failed",
        headers = [Header(name = "Location", description = "The front-end's callback page")],
        content = [Content()],
    )
    @LoginExpiredResponse
    fun callback(@RequestParam state: String, @RequestParam(required = false) code: String?): ResponseEntity<Void> =
        facade.callback(state, code)

    @PostMapping("/v1/tokens/claim")
    @Operation(summary = "Collect your user token after the login", description = "Works once, for the user who started the login.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UnauthorizedResponse
    @CodeNotFoundResponse
    fun claim(@AuthenticationPrincipal user: Jwt, @RequestBody request: ClaimTokensRequest): TokenResponse =
        facade.claim(user, request.code)
}
