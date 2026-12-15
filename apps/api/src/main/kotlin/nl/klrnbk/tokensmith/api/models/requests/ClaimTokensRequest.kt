package nl.klrnbk.tokensmith.api.models.requests

import io.swagger.v3.oas.annotations.media.Schema

/** Trades the code from the login redirect for the tokens. */
data class ClaimTokensRequest(
    @field:Schema(description = "The ?code= the front-end received; single use, one minute", example = "q1w2e3r4t5y6u7i8o9p0")
    val code: String,
)
