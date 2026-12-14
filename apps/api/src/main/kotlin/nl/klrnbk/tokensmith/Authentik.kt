package nl.klrnbk.tokensmith

import com.fasterxml.jackson.annotation.JsonAlias
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException

data class Group(val name: String)
data class Pagination(val next: Int = 0)
data class GroupPage(val pagination: Pagination, val results: List<Group>)
data class Application(val slug: String, val name: String, val provider: Int?)

data class Provider(
    @JsonAlias("client_id") val clientId: String,
    // Only present when the service account may change this provider.
    @JsonAlias("client_secret") val clientSecret: String? = null,
    @JsonAlias("client_type") val clientType: String = "confidential",
)

data class ProviderRef(@JsonAlias("assigned_application_slug") val applicationSlug: String?)
data class ProviderPage(val results: List<ProviderRef>)
data class Discovery(@JsonAlias("scopes_supported") val scopes: List<String>)

data class Tokens(
    @JsonAlias("access_token") val accessToken: String,
    @JsonAlias("id_token") val idToken: String? = null,
    @JsonAlias("expires_in") val expiresIn: Long? = null,
    val scope: String? = null,
)

@Component
class Authentik(private val properties: TokensmithProperties, builder: RestClient.Builder) {
    val url = properties.authentikUrl.trimEnd('/')
    private val public = builder.clone().baseUrl(url).build()
    private val api = builder.clone().baseUrl("$url/api/v3")
        .defaultHeader("Authorization", "Bearer ${properties.apiToken}").build()

    fun groupNames(prefix: String): List<String> = generateSequence(fetchGroups(prefix, 1)) { page ->
        page.pagination.next.takeIf { it > 0 }?.let { fetchGroups(prefix, it) }
    }.flatMap { it.results }.map { it.name }.filter { it.startsWith(prefix) }.toList()

    private fun fetchGroups(search: String, page: Int) = api.get()
        .uri("/core/groups/?search={search}&page={page}&page_size=100&include_users=false", search, page)
        .retrieve().body<GroupPage>()!!

    fun application(slug: String): Application? = try {
        api.get().uri("/core/applications/{slug}/", slug).retrieve().body<Application>()
    } catch (_: HttpClientErrorException.NotFound) {
        null
    }

    /** Null when the application's provider is not an OAuth2 one. */
    fun provider(id: Int): Provider? = try {
        api.get().uri("/providers/oauth2/{id}/", id).retrieve().body<Provider>()
    } catch (_: HttpClientErrorException.NotFound) {
        null
    }

    fun applicationSlugByClientId(clientId: String): String? = api.get()
        .uri("/providers/oauth2/?client_id={id}", clientId)
        .retrieve().body<ProviderPage>()!!.results.singleOrNull()?.applicationSlug

    fun scopes(slug: String): List<String> = public.get()
        .uri("/application/o/{slug}/.well-known/openid-configuration", slug)
        .retrieve().body<Discovery>()!!.scopes

    fun jwks(slug: String): String = public.get().uri("/application/o/{slug}/jwks/", slug).retrieve().body<String>()!!

    fun token(form: Map<String, String?>): Tokens = try {
        public.post().uri("/application/o/token/")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(LinkedMultiValueMap<String, String>().apply { form.forEach { (k, v) -> if (v != null) add(k, v) } })
            .retrieve().body<Tokens>()!!
    } catch (e: RestClientResponseException) {
        throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Authentik refused: ${e.responseBodyAsString.take(500)}")
    }
}
