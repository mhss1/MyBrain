package com.mhss.app.domain.use_case

import com.mhss.app.domain.MAX_VISUALIZATION_ATTEMPTS
import com.mhss.app.domain.visualizationCorrectionPrompt
import com.mhss.app.domain.visualizationGenerationPrompt
import com.mhss.app.visualization.MAX_JSON_LENGTH
import com.mhss.app.visualization.MAX_TEXT_LENGTH
import com.mhss.app.visualization.Visualization
import com.mhss.app.visualization.VisualizationCodec
import kotlinx.coroutines.CancellationException
import org.koin.core.annotation.Factory

@Factory
class GenerateVisualizationUseCase(private val sendPrompt: SendAiPromptUseCase) {

    suspend operator fun invoke(request: String): Visualization {
        require(request.isNotBlank() && request.length <= MAX_TEXT_LENGTH) { "Invalid visualization request" }
        var prompt = visualizationGenerationPrompt(request)
        var lastError: Exception? = null
        repeat(MAX_VISUALIZATION_ATTEMPTS) {
            val response = collectResponse(prompt)
            try {
                return VisualizationCodec.decode(response)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                lastError = exception
                prompt = visualizationCorrectionPrompt(request, response, exception.message)
            }
        }
        throw checkNotNull(lastError)
    }

    private suspend fun collectResponse(prompt: String): String {
        val response = StringBuilder()
        sendPrompt(prompt).collect { chunk ->
            require(response.length + chunk.length <= MAX_JSON_LENGTH) { "Visualization is too large" }
            response.append(chunk)
        }
        return response.toString()
    }
}
