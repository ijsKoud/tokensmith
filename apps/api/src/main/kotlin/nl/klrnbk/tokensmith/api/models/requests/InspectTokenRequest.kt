package nl.klrnbk.tokensmith.api.models.requests

import io.swagger.v3.oas.annotations.media.Schema

/** A token to look into. */
data class InspectTokenRequest(
    @field:Schema(description = "Signed JWT, with or without the Bearer prefix", example = "eyJhbGciOiJSUzI1NiIsImtpZCI6ImsxIn0.eyJpc3MiOiIuLi4ifQ.c2lnbmF0dXJl")
    val token: String,
)
