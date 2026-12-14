package nl.klrnbk.tokensmith

import com.nimbusds.jose.crypto.factories.DefaultJWSVerifierFactory
import com.nimbusds.jose.jwk.AsymmetricJWK
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jwt.SignedJWT
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.text.ParseException
import java.time.Instant

data class InspectRequest(val token: String)

enum class Result { PASS, FAIL, SKIPPED }

data class Check(val result: Result, val detail: String)
data class Checks(val signature: Check, val expiry: Check, val issuer: Check)
data class Inspection(val header: Map<String, Any?>, val claims: Map<String, Any?>, val checks: Checks)

private val SLUG = Regex("[A-Za-z0-9_-]+")

@RestController
class InspectController(private val authentik: Authentik) {
    /** Shows every well-formed signed token, valid or not. */
    @PostMapping("/v1/inspect")
    fun inspect(@RequestBody request: InspectRequest): Inspection {
        val jwt: SignedJWT
        val claims: Map<String, Any?>
        try {
            jwt = SignedJWT.parse(request.token.trim().removePrefix("Bearer ").trim())
            claims = jwt.payload.toJSONObject() ?: throw ParseException("payload is not JSON", 0)
        } catch (_: ParseException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Not a signed JWT")
        }

        val issuer = claims["iss"] as? String
        // Keys only ever come from our own Authentik, never from a URL the token names.
        val slug = issuer?.let { slugOf(it, claims["aud"]) }
        val issuerCheck = if (slug != null) {
            Check(Result.PASS, "Issued by application $slug")
        } else {
            Check(Result.FAIL, "Not an application of ${authentik.url}")
        }
        val expiry = (claims["exp"] as? Number)?.let { Instant.ofEpochSecond(it.toLong()) }
        val expiryCheck = when {
            expiry == null -> Check(Result.FAIL, "No exp claim")
            expiry < Instant.now() -> Check(Result.FAIL, "Expired at $expiry")
            else -> Check(Result.PASS, "Valid until $expiry")
        }
        return Inspection(jwt.header.toJSONObject(), claims, Checks(signature(jwt, slug), expiryCheck, issuerCheck))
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
            return Check(Result.SKIPPED, "Signed with the client secret, the provider has no signing key")
        }
        if (slug == null) return Check(Result.SKIPPED, "Unknown issuer, so no keys to check against")
        return runCatching {
            val jwk = JWKSet.parse(authentik.jwks(slug)).getKeyByKeyId(jwt.header.keyID) as AsymmetricJWK
            jwt.verify(DefaultJWSVerifierFactory().createJWSVerifier(jwt.header, jwk.toPublicKey()))
        }.fold(
            { if (it) Check(Result.PASS, "Signature matches") else Check(Result.FAIL, "Signature does not match") },
            { Check(Result.FAIL, "No usable key for kid ${jwt.header.keyID}") },
        )
    }
}
