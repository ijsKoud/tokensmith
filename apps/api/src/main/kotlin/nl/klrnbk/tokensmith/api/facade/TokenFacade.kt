package nl.klrnbk.tokensmith.api.facade

import java.net.URI
import java.time.Duration
import nl.klrnbk.tokensmith.api.models.requests.TokenScopesRequest
import nl.klrnbk.tokensmith.api.models.responses.TokenResponse
import nl.klrnbk.tokensmith.api.models.responses.UserLoginResponse
import nl.klrnbk.tokensmith.api.service.AccessService
import nl.klrnbk.tokensmith.api.service.HistoryService
import nl.klrnbk.tokensmith.api.service.TokenService
import nl.klrnbk.tokensmith.api.service.models.PendingLogin
import nl.klrnbk.tokensmith.api.service.models.UnclaimedTokens
import nl.klrnbk.tokensmith.config.TokensmithProperties
import nl.klrnbk.tokensmith.providers.datasource.models.TokenType
import nl.klrnbk.tokensmith.util.OneTimeStore
import nl.klrnbk.tokensmith.util.randomSecret
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriComponentsBuilder

@Service
class TokenFacade(
    private val access: AccessService,
    private val tokens: TokenService,
    private val history: HistoryService,
    private val properties: TokensmithProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val logins = OneTimeStore<PendingLogin>(Duration.ofMinutes(10))
    private val issued = OneTimeStore<UnclaimedTokens>(Duration.ofMinutes(1))

    fun machineToken(user: Jwt, slug: String, request: TokenScopesRequest?): TokenResponse {
        val provider = tokens.provider(access.require(user, slug))
        val scopes = tokens.scopes(slug, request?.scopes)
        val result = tokens.machineToken(provider, scopes)
        history.record(user, slug, TokenType.M2M, result.scope ?: scopes)
        return result
    }

    fun startUserToken(user: Jwt, slug: String, request: TokenScopesRequest?): UserLoginResponse {
        val provider = tokens.provider(access.require(user, slug))
        val scopes = tokens.scopes(slug, request?.scopes)
        val verifier = randomSecret()
        val state = logins.put(PendingLogin(user, slug, provider, verifier, scopes))
        return UserLoginResponse(tokens.authorizationUrl(provider, scopes, state, verifier))
    }

    fun callback(state: String, code: String?): ResponseEntity<Void> {
        val login = logins.take(state) ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown or expired login")
        if (code == null) return toFrontend("error", "login_denied")
        val result = try {
            tokens.exchange(login, code)
        } catch (e: ResponseStatusException) {
            log.warn("code exchange failed for app={}: {}", login.app, e.reason)
            return toFrontend("error", "exchange_failed")
        }
        return toFrontend("code", issued.put(UnclaimedTokens(login.user, login.app, result, login.scopes)))
    }

    /**
     * Only the user who started the login gets the tokens. A link forwarded to someone else
     * puts the code in their browser, where their own session cannot claim it.
     */
    fun claim(user: Jwt, code: String): TokenResponse {
        val result = issued.take(code)?.takeIf { it.user.subject == user.subject }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown or expired code")
        history.record(user, result.app, TokenType.USER, result.tokens.scope ?: result.scopes)
        return result.tokens
    }

    private fun toFrontend(name: String, value: String): ResponseEntity<Void> = ResponseEntity.status(HttpStatus.FOUND)
        .location(URI.create(UriComponentsBuilder.fromUriString(properties.frontendUrl).queryParam(name, value).toUriString()))
        .build()
}
