package nl.klrnbk.tokensmith.api.controller

import nl.klrnbk.tokensmith.api.facade.TokenFacade
import nl.klrnbk.tokensmith.api.models.ClaimTokensRequest
import nl.klrnbk.tokensmith.api.models.TokenScopesRequest
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class TokenController(private val facade: TokenFacade) {
    @PostMapping("/v1/apps/{slug}/tokens/m2m")
    fun machineToken(
        @AuthenticationPrincipal user: Jwt,
        @PathVariable slug: String,
        @RequestBody(required = false) request: TokenScopesRequest?,
    ) = facade.machineToken(user, slug, request)

    @PostMapping("/v1/apps/{slug}/tokens/user")
    fun startUserToken(
        @AuthenticationPrincipal user: Jwt,
        @PathVariable slug: String,
        @RequestBody(required = false) request: TokenScopesRequest?,
    ) = facade.startUserToken(user, slug, request)

    /** Authentik sends the browser here. Unauthenticated: only the state says which login this is. */
    @GetMapping("/v1/callback")
    fun callback(@RequestParam state: String, @RequestParam(required = false) code: String?) = facade.callback(state, code)

    @PostMapping("/v1/tokens/claim")
    fun claim(@AuthenticationPrincipal user: Jwt, @RequestBody claim: ClaimTokensRequest) = facade.claim(user, claim.code)
}
