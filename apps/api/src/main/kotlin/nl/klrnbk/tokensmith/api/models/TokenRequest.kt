package nl.klrnbk.tokensmith.api.models

/** [scopes] left out means every scope the application offers. */
data class TokenRequest(val scopes: List<String>? = null)
