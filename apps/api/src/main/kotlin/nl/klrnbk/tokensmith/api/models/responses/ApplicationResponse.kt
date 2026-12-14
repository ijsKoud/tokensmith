package nl.klrnbk.tokensmith.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** An application you may get tokens for. */
data class ApplicationResponse(
    @field:Schema(description = "Authentik application slug, used in the other routes", example = "argo-cd")
    val slug: String,
    @field:Schema(example = "Argo CD")
    val name: String,
)
