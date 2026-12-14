package nl.klrnbk.tokensmith.providers.clients.models

import com.fasterxml.jackson.annotation.JsonAlias

data class ProviderRef(@JsonAlias("assigned_application_slug") val applicationSlug: String?)
