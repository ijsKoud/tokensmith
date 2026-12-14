package nl.klrnbk.tokensmith

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

/** [scopes] left out means every scope the application offers. */
data class TokenRequest(val scopes: List<String>? = null)
data class LoginStart(val authorizationUrl: String)
data class Claim(val code: String)

private data class Login(val user: Jwt, val app: String, val provider: Provider, val verifier: String, val scopes: String)
private data class Issued(val user: Jwt, val app: String, val tokens: Tokens, val scopes: String)

private val random = SecureRandom()
private val base64 = Base64.getUrlEncoder().withoutPadding()
private fun secret() = base64.encodeToString(ByteArray(32).also(random::nextBytes))

/**
 * Single-use values that expire.
 * shortcut: held in memory, so run one replica and a restart drops pending logins; move to Postgres for more.
 */
private class OneTime<T : Any>(private val ttl: Duration) {
    private val values = ConcurrentHashMap<String, Pair<Instant, T>>()

    fun put(value: T): String {
        val now = Instant.now()
        values.values.removeIf { it.first < now }
        return secret().also { values[it] = now + ttl to value }
    }

    fun take(key: String): T? = values.remove(key)?.takeIf { it.first > Instant.now() }?.second
}

@RestController
class TokenController(
    private val access: Access,
    private val authentik: Authentik,
    private val history: History,
    private val properties: TokensmithProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val logins = OneTime<Login>(Duration.ofMinutes(10))
    private val issued = OneTime<Issued>(Duration.ofMinutes(1))

    @PostMapping("/v1/apps/{slug}/tokens/m2m")
    fun machineToken(
        @AuthenticationPrincipal user: Jwt,
        @PathVariable slug: String,
        @RequestBody(required = false) request: TokenRequest?,
    ): Tokens {
        val provider = provider(access.require(user, slug))
        if (provider.clientType != "confidential") bad("A public client has no secret, so it has no M2M token")
        val scopes = scopes(slug, request)
        val tokens = authentik.token(
            mapOf(
                "grant_type" to "client_credentials",
                "client_id" to provider.clientId,
                "client_secret" to secretOf(provider),
                "scope" to scopes,
            ),
        )
        history.record(user, slug, TokenType.M2M, tokens.scope ?: scopes)
        return tokens
    }

    @PostMapping("/v1/apps/{slug}/tokens/user")
    fun startUserToken(
        @AuthenticationPrincipal user: Jwt,
        @PathVariable slug: String,
        @RequestBody(required = false) request: TokenRequest?,
    ): LoginStart {
        val provider = provider(access.require(user, slug))
        val scopes = scopes(slug, request)
        val verifier = secret()
        val state = logins.put(Login(user, slug, provider, verifier, scopes))
        val challenge = base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val url = UriComponentsBuilder.fromUriString("${authentik.url}/application/o/authorize/")
            .queryParam("response_type", "code")
            .queryParam("client_id", "{clientId}")
            .queryParam("redirect_uri", "{redirectUri}")
            .queryParam("scope", "{scope}")
            .queryParam("state", state)
            .queryParam("code_challenge", challenge)
            .queryParam("code_challenge_method", "S256")
            .encode()
            .buildAndExpand(provider.clientId, properties.redirectUri, scopes)
            .toUriString()
        return LoginStart(url)
    }

    /** Authentik sends the browser here. Unauthenticated: only the state says which login this is. */
    @GetMapping("/v1/callback")
    fun callback(@RequestParam state: String, @RequestParam(required = false) code: String?): ResponseEntity<Void> {
        val login = logins.take(state) ?: bad("Unknown or expired login")
        if (code == null) return toFrontend("error", "login_denied")
        val tokens = try {
            authentik.token(
                mapOf(
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "redirect_uri" to properties.redirectUri,
                    "client_id" to login.provider.clientId,
                    "client_secret" to login.provider.clientSecret.takeIf { login.provider.clientType == "confidential" },
                    "code_verifier" to login.verifier,
                ),
            )
        } catch (e: ResponseStatusException) {
            log.warn("code exchange failed for app={}: {}", login.app, e.reason)
            return toFrontend("error", "exchange_failed")
        }
        return toFrontend("code", issued.put(Issued(login.user, login.app, tokens, login.scopes)))
    }

    /**
     * Only the user who started the login gets the tokens. A link forwarded to someone else
     * puts the code in their browser, where their own session cannot claim it.
     */
    @PostMapping("/v1/tokens/claim")
    fun claim(@AuthenticationPrincipal user: Jwt, @RequestBody claim: Claim): Tokens {
        val result = issued.take(claim.code)?.takeIf { it.user.subject == user.subject }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown or expired code")
        history.record(user, result.app, TokenType.USER, result.tokens.scope ?: result.scopes)
        return result.tokens
    }

    private fun toFrontend(name: String, value: String): ResponseEntity<Void> = ResponseEntity.status(HttpStatus.FOUND)
        .location(URI.create(UriComponentsBuilder.fromUriString(properties.frontendUrl).queryParam(name, value).toUriString()))
        .build()

    private fun provider(application: Application): Provider =
        application.provider?.let(authentik::provider) ?: bad("This application has no OAuth2 provider")

    private fun secretOf(provider: Provider) = provider.clientSecret
        ?: bad("The tokensmith service account needs change permission on this provider to read its secret")

    // No offline_access: refresh tokens are never handed out.
    private fun scopes(slug: String, request: TokenRequest?): String =
        (request?.scopes ?: authentik.scopes(slug)).filter { it != "offline_access" }.joinToString(" ")

    private fun bad(message: String): Nothing = throw ResponseStatusException(HttpStatus.BAD_REQUEST, message)
}
