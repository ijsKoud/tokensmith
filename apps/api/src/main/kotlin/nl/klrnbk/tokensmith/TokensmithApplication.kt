package nl.klrnbk.tokensmith

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@ConfigurationProperties("tokensmith")
data class TokensmithProperties(
    val authentikUrl: String,
    val apiToken: String,
    val publicUrl: String,
    val frontendUrl: String,
) {
    val redirectUri get() = "${publicUrl.trimEnd('/')}/v1/callback"
}

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
class TokensmithApplication

fun main(args: Array<String>) {
    runApplication<TokensmithApplication>(*args)
}
