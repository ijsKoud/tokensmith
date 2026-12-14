package nl.klrnbk.tokensmith.api.controller

import nl.klrnbk.tokensmith.api.facade.AppFacade
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/apps")
class AppController(private val facade: AppFacade) {
    @GetMapping
    fun list(@AuthenticationPrincipal user: Jwt) = facade.list(user)

    @GetMapping("/{slug}/history")
    fun history(@AuthenticationPrincipal user: Jwt, @PathVariable slug: String) = facade.history(user, slug)
}
