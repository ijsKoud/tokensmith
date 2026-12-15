package nl.klrnbk.tokensmith.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("tokensmith")
data class TokensmithProperties(
    val authentikUrl: String,
    val apiToken: String,
    val publicUrl: String,
    val frontendUrl: String,
) {
    val redirectUri get() = "${publicUrl.trimEnd('/')}/v1/callback"
}
