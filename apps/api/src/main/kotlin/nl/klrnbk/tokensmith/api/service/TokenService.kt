package nl.klrnbk.tokensmith.api.service

import java.security.MessageDigest
import java.util.Base64
import nl.klrnbk.tokensmith.api.models.responses.TokenResponse
import nl.klrnbk.tokensmith.api.service.models.PendingLogin
import nl.klrnbk.tokensmith.config.TokensmithProperties
import nl.klrnbk.tokensmith.providers.clients.AuthentikClient
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikApplication
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikProvider
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikTokenResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriComponentsBuilder

/** The OAuth2 side: what is asked of Authentik to get a token. */
@Service
class TokenService(private val authentik: AuthentikClient, private val properties: TokensmithProperties) {
    fun provider(application: AuthentikApplication): AuthentikProvider =
        application.provider?.let(authentik::provider) ?: bad("This application has no OAuth2 provider")

    // No offline_access: refresh tokens are never handed out.
    fun scopes(slug: String, requested: List<String>?): String =
        (requested ?: authentik.scopes(slug)).filter { it != "offline_access" }.joinToString(" ")

    fun machineToken(provider: AuthentikProvider, scopes: String): TokenResponse {
        if (provider.clientType != "confidential") bad("A public client has no secret, so it has no M2M token")
        val secret = provider.clientSecret
            ?: bad("The tokensmith service account needs change permission on this provider to read its secret")
        return authentik.token(
            mapOf("grant_type" to "client_credentials", "client_id" to provider.clientId, "client_secret" to secret, "scope" to scopes),
        ).toResponse()
    }

    fun authorizationUrl(provider: AuthentikProvider, scopes: String, state: String, verifier: String): String {
        val challenge = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        return UriComponentsBuilder.fromUriString("${authentik.url}/application/o/authorize/")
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
    }

    fun exchange(login: PendingLogin, code: String): TokenResponse = authentik.token(
        mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to properties.redirectUri,
            "client_id" to login.provider.clientId,
            "client_secret" to login.provider.clientSecret.takeIf { login.provider.clientType == "confidential" },
            "code_verifier" to login.verifier,
        ),
    ).toResponse()

    private fun AuthentikTokenResponse.toResponse() = TokenResponse(accessToken, idToken, expiresIn, scope)

    private fun bad(message: String): Nothing = throw ResponseStatusException(HttpStatus.BAD_REQUEST, message)
}
