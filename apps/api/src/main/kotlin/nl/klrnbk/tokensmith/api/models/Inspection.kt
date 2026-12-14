package nl.klrnbk.tokensmith.api.models

data class Inspection(val header: Map<String, Any?>, val claims: Map<String, Any?>, val checks: Checks)
