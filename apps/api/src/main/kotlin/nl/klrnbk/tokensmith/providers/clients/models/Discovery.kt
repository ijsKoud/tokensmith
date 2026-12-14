package nl.klrnbk.tokensmith.providers.clients.models

import com.fasterxml.jackson.annotation.JsonAlias

data class Discovery(@JsonAlias("scopes_supported") val scopes: List<String>)
