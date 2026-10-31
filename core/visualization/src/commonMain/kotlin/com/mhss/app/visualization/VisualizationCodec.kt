package com.mhss.app.visualization

import kotlinx.serialization.json.Json

object VisualizationCodec {
    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = false
    }

    fun decode(content: String): Visualization {
        require(content.length <= MAX_JSON_LENGTH) { "Visualization is too large" }
        return json.decodeFromString<Visualization>(content.withoutCodeFence())
            .also { it.validate() }
    }

    fun encode(visualization: Visualization): String {
        visualization.validate()
        return json.encodeToString(visualization).also {
            require(it.length <= MAX_JSON_LENGTH) { "Visualization is too large" }
        }
    }

    private fun String.withoutCodeFence() = trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
}
