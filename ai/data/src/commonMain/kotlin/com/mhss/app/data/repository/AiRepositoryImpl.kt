package com.mhss.app.data.repository

import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.annotations.InternalAgentToolsApi
import ai.koog.http.client.ktor.KtorKoogHttpClient
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.LLMClientException
import ai.koog.prompt.executor.clients.anthropic.AnthropicClientSettings
import ai.koog.prompt.executor.clients.anthropic.AnthropicLLMClient
import ai.koog.prompt.executor.clients.google.GoogleLLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIClientSettings
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openrouter.OpenRouterLLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.executor.ollama.client.OllamaClient
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.MessagePart
import ai.koog.prompt.params.LLMParams
import ai.koog.prompt.streaming.StreamFrame
import com.mhss.app.data.EmptyAiClient
import com.mhss.app.data.buildChatPrompt
import com.mhss.app.data.buildChatSystemMessage
import com.mhss.app.data.nano.GeminiNanoChatClient
import com.mhss.app.data.nano.GeminiNanoException
import com.mhss.app.data.nano.toAssistantResult
import com.mhss.app.data.nowMillis
import com.mhss.app.data.toAiMessage
import com.mhss.app.data.toLLModel
import com.mhss.app.data.toNewAssistantMessage
import com.mhss.app.data.tools.BookmarkToolSet
import com.mhss.app.data.tools.CalendarToolSet
import com.mhss.app.data.tools.DiaryToolSet
import com.mhss.app.data.tools.NoteToolSet
import com.mhss.app.data.tools.TaskToolSet
import com.mhss.app.data.tools.VisualizationToolSet
import com.mhss.app.domain.MAX_CONSECUTIVE_TOOL_CALLS
import com.mhss.app.domain.gemininano.GeminiNanoService
import com.mhss.app.domain.gemininano.toGeminiNanoMode
import com.mhss.app.domain.model.AiMessage
import com.mhss.app.domain.model.AiRepositoryException
import com.mhss.app.domain.model.AssistantResult
import com.mhss.app.domain.repository.AiRepository
import com.mhss.app.preferences.PrefsConstants.AI_PROVIDER_KEY
import com.mhss.app.preferences.PrefsConstants.AI_TOOLS_ENABLED_KEY
import com.mhss.app.preferences.domain.model.AiProvider
import com.mhss.app.preferences.domain.model.booleanPreferencesKey
import com.mhss.app.preferences.domain.model.intPreferencesKey
import com.mhss.app.preferences.domain.model.stringPreferencesKey
import com.mhss.app.preferences.domain.model.toAiProvider
import com.mhss.app.preferences.domain.use_case.GetPreferenceUseCase
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import org.koin.core.annotation.Factory
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Factory
class AiRepositoryImpl(
    private val getPreferenceUseCase: GetPreferenceUseCase,
    private val noteToolSet: NoteToolSet,
    private val taskToolSet: TaskToolSet,
    private val calendarToolSet: CalendarToolSet,
    private val diaryToolSet: DiaryToolSet,
    private val bookmarkToolSet: BookmarkToolSet,
    private val visualizationToolSet: VisualizationToolSet,
    private val toolExecutor: AiToolExecutor,
    private val geminiNanoService: GeminiNanoService,
    private val geminiNanoChatClient: GeminiNanoChatClient
) : AiRepository {
    private val toolRegistry = ToolRegistry {
        tools(visualizationToolSet.tools)
        tools(noteToolSet.tools)
        tools(taskToolSet.tools)
        tools(calendarToolSet.tools)
        tools(diaryToolSet.tools)
        tools(bookmarkToolSet.tools)
    }
    private val toolDescriptors = toolRegistry.tools.map { it.descriptor }
    private val configurationMutex = Mutex()
    private var configuredClient: ConfiguredAiClient? = null

    override fun sendPrompt(prompt: String): Flow<String> = flow {
        val configured = ensureAiClientConfigured()
        if (configured.configuration.provider == AiProvider.GeminiNano) {
            try {
                geminiNanoService.sendPrompt(
                    prompt = prompt,
                    mode = configured.configuration.model.toGeminiNanoMode()
                ).collect { chunk ->
                    emit(chunk)
                }
            } catch (e: GeminiNanoException) {
                throw AiRepositoryException(e.toAssistantResult())
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                throw AiRepositoryException(AssistantResult.OtherError(e.message))
            }
            return@flow
        }

        val client = configured.executor ?: throw AiRepositoryException(AssistantResult.OtherError("AI Client not initialized"))
        val model = configured.model ?: throw AiRepositoryException(AssistantResult.OtherError("Model not selected"))

        val llmPrompt = prompt("user_prompt", LLMParams()) {
            user(prompt)
        }

        try {
            client.executeStreaming(prompt = llmPrompt, model = model).collect { frame ->
                if (frame is StreamFrame.TextDelta) emit(frame.text)
            }
        } catch (e: LLMClientException) {
            throw AiRepositoryException(AssistantResult.OtherError(e.message))
        } catch (e: IOException) {
            e.printStackTrace()
            throw AiRepositoryException(AssistantResult.InternetError)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            throw AiRepositoryException(AssistantResult.OtherError(e.message))
        }
    }.flowOn(Dispatchers.IO).batchStream()

    @OptIn(InternalAgentToolsApi::class, ExperimentalUuidApi::class)
    override fun sendMessage(messages: List<AiMessage>): Flow<AiMessage> = flow {
        val configured = ensureAiClientConfigured()
        val selectedProvider = configured.configuration.provider
        val geminiNanoMode = configured.configuration.model.toGeminiNanoMode()
        var currentMessages = messages
        var consecutiveToolCalls = 0

        try {
            val useTools = configured.configuration.toolsEnabled && (
                selectedProvider != AiProvider.GeminiNano ||
                    geminiNanoService.supportsTools(geminiNanoMode)
                )
            val systemMessage = if (selectedProvider == AiProvider.GeminiNano) {
                buildChatSystemMessage(useTools)
            } else {
                configured.systemMessage
            }
            do {
                if (consecutiveToolCalls >= MAX_CONSECUTIVE_TOOL_CALLS) {
                    throw AiRepositoryException(AssistantResult.ToolCallLimitExceeded)
                }

                val tools = if (useTools) toolDescriptors else emptyList()
                val result = if (selectedProvider == AiProvider.GeminiNano) {
                    geminiNanoChatClient.sendMessage(
                        messages = currentMessages,
                        systemMessage = systemMessage,
                        mode = geminiNanoMode,
                        tools = tools
                    )
                } else {
                    val model = configured.model
                        ?: throw AiRepositoryException(AssistantResult.OtherError("Model not selected"))
                    val executor = configured.executor
                        ?: throw AiRepositoryException(AssistantResult.OtherError("AI Client not initialized"))
                    val prompt = currentMessages.buildChatPrompt(systemMessage, provider = selectedProvider)
                    executor.execute(prompt = prompt, model = model, tools = tools)
                }

                val toolCalls = if (useTools) result.parts.filterIsInstance<MessagePart.Tool.Call>() else emptyList()
                val assistantMessage = result.toNewAssistantMessage()
                    .takeIf { it.content.isNotBlank() }

                if (assistantMessage != null) {
                    emit(assistantMessage)
                    currentMessages = currentMessages + assistantMessage
                }
                if (toolCalls.isEmpty()) break

                consecutiveToolCalls++

                val toolReasoning = toolExecutor.extractToolReasoning(result.parts)
                val batchId = assistantMessage?.uuid ?: Uuid.generateV7().toString()
                val toolCallMessages = toolCalls.map { toolCall ->
                    val toolCallMessageResult = toolExecutor.executeToolCall(toolCall, toolRegistry)
                    toolCallMessageResult.exceptionOrNull()?.let { if (it is CancellationException) throw it }
                    toolCall.toAiMessage(
                        toolCallMessageResult,
                        toolReasoning[toolCall],
                        batchId,
                        selectedProvider.id
                    ).also {
                        emit(it)
                    }
                }

                currentMessages = currentMessages + toolCallMessages

            } while (toolCalls.isNotEmpty())
        } catch (e: AiRepositoryException) {
            throw e
        } catch (e: GeminiNanoException) {
            throw AiRepositoryException(e.toAssistantResult())
        } catch (e: LLMClientException) {
            e.printStackTrace()
            throw AiRepositoryException(AssistantResult.OtherError(e.message))
        } catch (e: IOException) {
            e.printStackTrace()
            throw AiRepositoryException(AssistantResult.InternetError)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            e.printStackTrace()
            throw AiRepositoryException(AssistantResult.OtherError(e.message))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun ensureAiClientConfigured() = configurationMutex.withLock {
        val provider = getPreferenceUseCase(intPreferencesKey(AI_PROVIDER_KEY), AiProvider.None.id)
            .first().toAiProvider()
        val enabled = getPreferenceUseCase(booleanPreferencesKey(AI_TOOLS_ENABLED_KEY), false).first()
        val model = provider.modelPref?.let {
            getPreferenceUseCase(stringPreferencesKey(it), provider.defaultModel.orEmpty()).first()
        }.orEmpty()
        val key = provider.keyPref?.let {
            getPreferenceUseCase(stringPreferencesKey(it), "").first()
        }.orEmpty()
        val url = provider.customUrlPref?.takeIf { provider.supportsCustomUrl }?.let {
            getPreferenceUseCase(stringPreferencesKey(it), "").first()
        }.orEmpty()
        val requested = AiClientConfiguration(provider, enabled, model, key, url)
        configuredClient?.takeIf { it.configuration == requested }?.let { return@withLock it }

        if (provider == AiProvider.GeminiNano) {
            geminiNanoService.warmup(model.toGeminiNanoMode())
        }
        val newModel = model.takeIf {
            it.isNotBlank() && provider != AiProvider.None && provider != AiProvider.GeminiNano
        }?.toLLModel(provider, withTools = enabled)
        val newExecutor = newModel?.let { provider.getExecutor(key, url, it) }

        ConfiguredAiClient(
            configuration = requested,
            model = newModel,
            executor = newExecutor,
            systemMessage = buildChatSystemMessage(enabled)
        ).also { configuredClient = it }
    }

    private data class ConfiguredAiClient(
        val configuration: AiClientConfiguration,
        val model: LLModel?,
        val executor: PromptExecutor?,
        val systemMessage: String,
    )

    private data class AiClientConfiguration(
        val provider: AiProvider,
        val toolsEnabled: Boolean,
        val model: String,
        val key: String,
        val customUrl: String
    )

}

private val koogHttpClientFactory by lazy {
    KtorKoogHttpClient.Factory(baseClient = HttpClient(CIO))
}

private fun AiProvider.getExecutor(key: String, customUrl: String, llModel: LLModel): PromptExecutor {
    val client = when (this) {
        AiProvider.OpenAI -> OpenAILLMClient(
            apiKey = key,
            settings = if (customUrl.isBlank()) OpenAIClientSettings() else OpenAIClientSettings(baseUrl = customUrl),
            httpClientFactory = koogHttpClientFactory
        )
        AiProvider.Gemini -> GoogleLLMClient(
            apiKey = key,
            httpClientFactory = koogHttpClientFactory
        )
        AiProvider.Anthropic -> AnthropicLLMClient(
            apiKey = key,
            settings = AnthropicClientSettings(
                modelVersionsMap = mapOf(llModel to llModel.id)
            ),
            httpClientFactory = koogHttpClientFactory
        )
        AiProvider.OpenRouter -> OpenRouterLLMClient(
            apiKey = key,
            httpClientFactory = koogHttpClientFactory
        )
        AiProvider.Ollama -> if (customUrl.isBlank()) {
            OllamaClient(httpClientFactory = koogHttpClientFactory)
        } else {
            OllamaClient(
                httpClientFactory = koogHttpClientFactory,
                baseUrl = customUrl
            )
        }
        AiProvider.LmStudio -> OpenAILLMClient(
            apiKey = "",
            settings = OpenAIClientSettings(baseUrl = customUrl),
            httpClientFactory = koogHttpClientFactory
        )
        AiProvider.GeminiNano -> EmptyAiClient
        AiProvider.None -> EmptyAiClient
    }
    return MultiLLMPromptExecutor(client)
}

private fun Flow<String>.batchStream(durationMillis: Long = 150L): Flow<String> = flow {
    val accumulated = StringBuilder()
    var lastEmitTime = 0L
    collect { chunk ->
        accumulated.append(chunk)
        val currentTime = nowMillis()
        if (currentTime - lastEmitTime >= durationMillis) {
            emit(accumulated.toString())
            accumulated.clear()
            lastEmitTime = currentTime
        }
    }
    if (accumulated.isNotEmpty()) {
        emit(accumulated.toString())
    }
}
