package com.mhss.app.domain.gemininano

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class GeminiNanoMode(val value: String) {
    Fast("fast"),
    Full("full")
}

fun String.toGeminiNanoMode(): GeminiNanoMode {
    return GeminiNanoMode.entries.firstOrNull { it.value == this } ?: GeminiNanoMode.Full
}

sealed interface GeminiNanoStatus {
    data object Checking : GeminiNanoStatus
    data class Ready(val modelName: String? = null, val supportsTools: Boolean = false) : GeminiNanoStatus
    data class Downloadable(val progress: Float = 0f, val isDownloading: Boolean = false) : GeminiNanoStatus
    data class Unsupported(val reason: String? = null) : GeminiNanoStatus
    data class Error(val message: String) : GeminiNanoStatus
}

interface GeminiNanoService {
    val status: StateFlow<GeminiNanoStatus>

    suspend fun warmup(mode: GeminiNanoMode)

    suspend fun refreshStatus(mode: GeminiNanoMode)

    suspend fun supportsTools(mode: GeminiNanoMode): Boolean

    fun download(mode: GeminiNanoMode)

    fun sendPrompt(
        prompt: String,
        mode: GeminiNanoMode
    ): Flow<String>
}
