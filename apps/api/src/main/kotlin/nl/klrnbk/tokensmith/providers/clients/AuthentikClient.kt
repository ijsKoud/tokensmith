package nl.klrnbk.tokensmith.providers.clients

import nl.klrnbk.tokensmith.config.TokensmithProperties
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikApplication
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikGroupPage
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikOpenIdConfiguration
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikProvider
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikProviderPage
import nl.klrnbk.tokensmith.providers.clients.models.responses.AuthentikTokenResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException

@Component
class AuthentikClient(private val properties: TokensmithProperties, builder: RestClient.Builder) {
    val url = properties.authentikUrl.trimEnd('/')
    private val public = builder.clone().baseUrl(url).build()
    private val api = builder.clone().baseUrl("$url/api/v3")
        .defaultHeader("Authorization", "Bearer ${properties.apiToken}").build()

    fun groupNames(prefix: String): List<String> = generateSequence(fetchGroups(prefix, 1)) { page ->
        page.pagination.next.takeIf { it > 0 }?.let { fetchGroups(prefix, it) }
    }.flatMap { it.results }.map { it.name }.filter { it.startsWith(prefix) }.toList()

    private fun fetchGroups(search: String, page: Int) = api.get()
        .uri("/core/groups/?search={search}&page={page}&page_size=100&include_users=false", search, page)
        .retrieve().body<AuthentikGroupPage>()!!

    fun application(slug: String): AuthentikApplication? = try {
        api.get().uri("/core/applications/{slug}/", slug).retrieve().body<AuthentikApplication>()
    } catch (_: HttpClientErrorException.NotFound) {
        null
    }

    /** Null when the application's provider is not an OAuth2 one. */
    fun provider(id: Int): AuthentikProvider? = try {
        api.get().uri("/providers/oauth2/{id}/", id).retrieve().body<AuthentikProvider>()
    } catch (_: HttpClientErrorException.NotFound) {
        null
    }

    fun applicationSlugByClientId(clientId: String): String? = api.get()
        .uri("/providers/oauth2/?client_id={id}", clientId)
        .retrieve().body<AuthentikProviderPage>()!!.results.singleOrNull()?.applicationSlug

    fun scopes(slug: String): List<String> = public.get()
        .uri("/application/o/{slug}/.well-known/openid-configuration", slug)
        .retrieve().body<AuthentikOpenIdConfiguration>()!!.scopes

    fun jwks(slug: String): String = public.get().uri("/application/o/{slug}/jwks/", slug).retrieve().body<String>()!!

    fun token(form: Map<String, String?>): AuthentikTokenResponse = try {
        public.post().uri("/application/o/token/")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(LinkedMultiValueMap<String, String>().apply { form.forEach { (k, v) -> if (v != null) add(k, v) } })
            .retrieve().body<AuthentikTokenResponse>()!!
    } catch (e: RestClientResponseException) {
        throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Authentik refused: ${e.responseBodyAsString.take(500)}")
    }
}
