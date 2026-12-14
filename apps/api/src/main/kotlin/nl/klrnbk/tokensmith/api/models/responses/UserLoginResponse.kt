package nl.klrnbk.tokensmith.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** First step of getting your own user token: a login at Authentik. */
data class UserLoginResponse(
    @field:Schema(
        description = "Send the browser here; valid for 10 minutes",
        example = "https://auth.example.com/application/o/authorize/?response_type=code&client_id=abc&state=xyz",
    )
    val authorizationUrl: String,
)
