package nl.klrnbk.tokensmith.api.models.inspection

import io.swagger.v3.oas.annotations.media.Schema

/** Outcome of one check on an inspected token. */
data class TokenCheck(
    val result: CheckStatus,
    @field:Schema(description = "Why, in words", example = "Signature matches")
    val detail: String,
)
