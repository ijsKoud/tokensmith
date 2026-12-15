package nl.klrnbk.tokensmith

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.HttpServer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.util.UriComponentsBuilder
import java.net.InetSocketAddress
import java.util.Date
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

private val key = RSAKeyGenerator(2048).keyID("k1").generate()

private val authentik = HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
    createContext("/") { exchange ->
        val path = exchange.requestURI.path
        val form = exchange.requestBody.readBytes().decodeToString()
        val body = when {
            path == "/api/v3/core/groups/" ->
                """{"pagination":{"next":0},"results":[{"name":"tokensmith-admins"},{"name":"tokensmith-shop"},{"name":"tokensmith-vault"}]}"""
            path.startsWith("/api/v3/core/applications/") -> path.trimEnd('/').substringAfterLast('/').let {
                """{"slug":"$it","name":"$it","provider":1}"""
            }
            path == "/api/v3/providers/oauth2/1/" -> """{"client_id":"cid","client_secret":"s3cret","client_type":"confidential"}"""
            path.endsWith("openid-configuration") -> """{"scopes_supported":["openid","profile","offline_access"]}"""
            path.endsWith("/jwks/") -> JWKSet(key.toPublicJWK()).toString()
            path == "/application/o/token/" -> """{"access_token":"at","id_token":"it","expires_in":300,"scope":"openid profile"}"""
                .also { check("client_secret=s3cret" in form && "offline_access" !in form) }
            else -> "{}"
        }.toByteArray()
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
    }
    start()
}

private val url = "http://localhost:${authentik.address.port}"

@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:tokensmith",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:1/unused",
        "spring.security.oauth2.resourceserver.jwt.audiences=tokensmith",
        "tokensmith.api-token=test",
        "tokensmith.public-url=http://api.test",
        "tokensmith.frontend-url=http://web.test/callback",
    ],
)
@AutoConfigureMockMvc
class TokensmithTest {
    @Autowired
    lateinit var mvc: MockMvc

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun authentikUrl(registry: DynamicPropertyRegistry) = registry.add("tokensmith.authentik-url") { url }
    }

    private fun user(sub: String, vararg groups: String) =
        jwt().jwt { it.subject(sub).claim("preferred_username", sub).claim("groups", groups.toList()) }

    private val developer = user("dev", "tokensmith-shop")

    @Test
    fun `members see their apps and admins see every opted-in app`() {
        mvc.get("/v1/apps") { with(developer) }.andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].slug") { value("shop") }
        }
        mvc.get("/v1/apps") { with(user("boss", "tokensmith-admins")) }.andExpect { jsonPath("$.length()") { value(2) } }
    }

    @Test
    fun `no token for an app outside your groups or not opted in`() {
        mvc.post("/v1/apps/vault/tokens/m2m") { with(developer) }.andExpect { status { isNotFound() } }
        mvc.post("/v1/apps/other/tokens/m2m") { with(user("boss", "tokensmith-admins")) }.andExpect { status { isNotFound() } }
        mvc.post("/v1/apps/admins/tokens/m2m") { with(user("boss", "tokensmith-admins")) }.andExpect { status { isNotFound() } }
        mvc.get("/v1/apps/vault/history") { with(developer) }.andExpect { status { isNotFound() } }
        mvc.get("/v1/apps").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `machine token is returned and recorded without the token`() {
        mvc.post("/v1/apps/shop/tokens/m2m") { with(developer) }.andExpect { jsonPath("$.accessToken") { value("at") } }
        val history = mvc.get("/v1/apps/shop/history") { with(developer) }.andReturn().response.contentAsString
        assertContains(history, "\"type\":\"M2M\"")
        assertEquals(false, "\"at\"" in history)
    }

    @Test
    fun `user token reaches only the user who started the login, once`() {
        fun login(): String {
            val started = mvc.post("/v1/apps/shop/tokens/user") { with(developer) }.andReturn().response.contentAsString
            val authorize = UriComponentsBuilder.fromUriString(started.substringAfter(":\"").substringBefore('"')).build()
            assertEquals("S256", authorize.queryParams.getFirst("code_challenge_method"))
            val state = authorize.queryParams.getFirst("state")!!
            val location = mvc.get("/v1/callback?code=abc&state=$state").andReturn().response.getHeader("Location")!!
            mvc.get("/v1/callback?code=abc&state=$state").andExpect { status { isBadRequest() } }
            return location.substringAfter("code=")
        }
        fun claim(code: String, sub: String) = mvc.post("/v1/tokens/claim") {
            with(user(sub, "tokensmith-shop"))
            contentType = MediaType.APPLICATION_JSON
            content = """{"code":"$code"}"""
        }
        claim(login(), "someone-else").andExpect { status { isNotFound() } }
        val code = login()
        claim(code, "dev").andExpect { jsonPath("$.idToken") { value("it") } }
        claim(code, "dev").andExpect { status { isNotFound() } }
    }

    @Test
    fun `inspect shows the token and reports each check`() {
        fun token(expiresIn: Long, issuer: String = "$url/application/o/shop/") =
            SignedJWT(
                JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").build(),
                JWTClaimsSet.Builder().issuer(issuer).expirationTime(Date(System.currentTimeMillis() + expiresIn)).build(),
            ).apply { sign(RSASSASigner(key)) }.serialize()

        fun inspect(token: String, signature: String, expiry: String, issuer: String) =
            mvc.post("/v1/inspect") {
                with(developer)
                contentType = MediaType.APPLICATION_JSON
                content = """{"token":"$token"}"""
            }.andExpect {
                jsonPath("$.checks.signature.result") { value(signature) }
                jsonPath("$.checks.expiry.result") { value(expiry) }
                jsonPath("$.checks.issuer.result") { value(issuer) }
            }

        inspect(token(60_000), "PASS", "PASS", "PASS")
        inspect(token(-60_000), "PASS", "FAIL", "PASS")
        val parts = token(60_000).split('.')
        inspect("${parts[0]}.${parts[1]}.${parts[2].reversed()}", "FAIL", "PASS", "PASS")
        inspect(token(60_000, "https://evil.example/application/o/shop/"), "SKIPPED", "PASS", "FAIL")
    }

    @Test
    fun `swagger describes responses and error examples`() {
        val docs = mvc.get("/v3/api-docs").andReturn().response.contentAsString
        for (detail in listOf("No such application", "Unknown or expired code", "Not a signed JWT", "Unknown or expired login")) {
            assertContains(docs, detail)
        }
        for (response in listOf("ApplicationResponse", "HistoryEntryResponse", "TokenResponse", "UserLoginResponse", "InspectTokenResponse")) {
            assertContains(docs, "#/components/schemas/$response")
        }
    }
}
