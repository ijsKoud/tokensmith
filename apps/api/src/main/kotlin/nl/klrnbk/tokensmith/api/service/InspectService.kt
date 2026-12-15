package nl.klrnbk.tokensmith.api.service

import com.nimbusds.jose.crypto.factories.DefaultJWSVerifierFactory
import com.nimbusds.jose.jwk.AsymmetricJWK
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jwt.SignedJWT
import java.text.ParseException
import java.time.Instant
import nl.klrnbk.tokensmith.api.models.inspection.CheckStatus
import nl.klrnbk.tokensmith.api.models.inspection.TokenCheck
import nl.klrnbk.tokensmith.api.models.inspection.TokenChecks
import nl.klrnbk.tokensmith.api.models.responses.InspectTokenResponse
import nl.klrnbk.tokensmith.providers.clients.AuthentikClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

private val SLUG = Regex("[A-Za-z0-9_-]+")

@Service
class InspectService(private val authentik: AuthentikClient) {
    /** Shows every well-formed signed token, valid or not. */
    fun inspect(token: String): InspectTokenResponse {
        val jwt: SignedJWT
        val claims: Map<String, Any?>
        try {
            jwt = SignedJWT.parse(token.trim().removePrefix("Bearer ").trim())
            claims = jwt.payload.toJSONObject() ?: throw ParseException("payload is not JSON", 0)
        } catch (_: ParseException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Not a signed JWT")
        }

        // Keys only ever come from our own Authentik, never from a URL the token names.
        val slug = (claims["iss"] as? String)?.let { slugOf(it, claims["aud"]) }
        return InspectTokenResponse(jwt.header.toJSONObject(), claims, TokenChecks(signature(jwt, slug), expiry(claims["exp"]), issuer(slug)))
    }

    private fun issuer(slug: String?) = if (slug != null) {
        TokenCheck(CheckStatus.PASS, "Issued by application $slug")
    } else {
        TokenCheck(CheckStatus.FAIL, "Not an application of ${authentik.url}")
    }

    private fun expiry(claim: Any?): TokenCheck {
        val expiry = (claim as? Number)?.let { Instant.ofEpochSecond(it.toLong()) }
        return when {
            expiry == null -> TokenCheck(CheckStatus.FAIL, "No exp claim")
            expiry < Instant.now() -> TokenCheck(CheckStatus.FAIL, "Expired at $expiry")
            else -> TokenCheck(CheckStatus.PASS, "Valid until $expiry")
        }
    }

    private fun slugOf(issuer: String, audience: Any?): String? {
        if (issuer == "${authentik.url}/") { // global issuer mode: the audience names the provider
            val clientId = audience as? String ?: (audience as? List<*>)?.firstOrNull() as? String
            return clientId?.let(authentik::applicationSlugByClientId)
        }
        val slug = issuer.removePrefix("${authentik.url}/application/o/").removeSuffix("/")
        return slug.takeIf { issuer == "${authentik.url}/application/o/$it/" && SLUG.matches(it) }
    }

    private fun signature(jwt: SignedJWT, slug: String?): TokenCheck {
        if (jwt.header.algorithm.name.startsWith("HS")) {
            return TokenCheck(CheckStatus.SKIPPED, "Signed with the client secret, the provider has no signing key")
        }
        if (slug == null) return TokenCheck(CheckStatus.SKIPPED, "Unknown issuer, so no keys to check against")
        return runCatching {
            val jwk = JWKSet.parse(authentik.jwks(slug)).getKeyByKeyId(jwt.header.keyID) as AsymmetricJWK
            jwt.verify(DefaultJWSVerifierFactory().createJWSVerifier(jwt.header, jwk.toPublicKey()))
        }.fold(
            { if (it) TokenCheck(CheckStatus.PASS, "Signature matches") else TokenCheck(CheckStatus.FAIL, "Signature does not match") },
            { TokenCheck(CheckStatus.FAIL, "No usable key for kid ${jwt.header.keyID}") },
        )
    }
}
