package nl.klrnbk.tokensmith.api.service

import com.nimbusds.jose.crypto.factories.DefaultJWSVerifierFactory
import com.nimbusds.jose.jwk.AsymmetricJWK
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jwt.SignedJWT
import java.text.ParseException
import java.time.Instant
import nl.klrnbk.tokensmith.api.models.Check
import nl.klrnbk.tokensmith.api.models.CheckResult
import nl.klrnbk.tokensmith.api.models.Checks
import nl.klrnbk.tokensmith.api.models.Inspection
import nl.klrnbk.tokensmith.providers.clients.AuthentikClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

private val SLUG = Regex("[A-Za-z0-9_-]+")

@Service
class InspectService(private val authentik: AuthentikClient) {
    /** Shows every well-formed signed token, valid or not. */
    fun inspect(token: String): Inspection {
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
        return Inspection(jwt.header.toJSONObject(), claims, Checks(signature(jwt, slug), expiry(claims["exp"]), issuer(slug)))
    }

    private fun issuer(slug: String?) = if (slug != null) {
        Check(CheckResult.PASS, "Issued by application $slug")
    } else {
        Check(CheckResult.FAIL, "Not an application of ${authentik.url}")
    }

    private fun expiry(claim: Any?): Check {
        val expiry = (claim as? Number)?.let { Instant.ofEpochSecond(it.toLong()) }
        return when {
            expiry == null -> Check(CheckResult.FAIL, "No exp claim")
            expiry < Instant.now() -> Check(CheckResult.FAIL, "Expired at $expiry")
            else -> Check(CheckResult.PASS, "Valid until $expiry")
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

    private fun signature(jwt: SignedJWT, slug: String?): Check {
        if (jwt.header.algorithm.name.startsWith("HS")) {
            return Check(CheckResult.SKIPPED, "Signed with the client secret, the provider has no signing key")
        }
        if (slug == null) return Check(CheckResult.SKIPPED, "Unknown issuer, so no keys to check against")
        return runCatching {
            val jwk = JWKSet.parse(authentik.jwks(slug)).getKeyByKeyId(jwt.header.keyID) as AsymmetricJWK
            jwt.verify(DefaultJWSVerifierFactory().createJWSVerifier(jwt.header, jwk.toPublicKey()))
        }.fold(
            { if (it) Check(CheckResult.PASS, "Signature matches") else Check(CheckResult.FAIL, "Signature does not match") },
            { Check(CheckResult.FAIL, "No usable key for kid ${jwt.header.keyID}") },
        )
    }
}
