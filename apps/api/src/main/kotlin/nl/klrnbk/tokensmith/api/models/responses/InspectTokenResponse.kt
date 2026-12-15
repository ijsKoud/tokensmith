package nl.klrnbk.tokensmith.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema
import nl.klrnbk.tokensmith.api.models.inspection.TokenChecks

/** Contents of a token, shown whether or not the checks pass. */
data class InspectTokenResponse(
    @field:Schema(example = "{\"alg\": \"RS256\", \"kid\": \"k1\"}")
    val header: Map<String, Any?>,
    @field:Schema(example = "{\"iss\": \"https://auth.example.com/application/o/argo-cd/\", \"sub\": \"abc123\", \"exp\": 1797325200}")
    val claims: Map<String, Any?>,
    val checks: TokenChecks,
)
