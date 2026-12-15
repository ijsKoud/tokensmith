package nl.klrnbk.tokensmith.api.models.inspection

/** The three checks on an inspected token. */
data class TokenChecks(val signature: TokenCheck, val expiry: TokenCheck, val issuer: TokenCheck)
