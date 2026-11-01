package com.mhss.app.data.gemininano

import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.prompt.message.Message
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Feature
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ModelPreference
import com.google.mlkit.genai.prompt.ModelReleaseStage
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.google.mlkit.genai.prompt.generationConfig
import com.google.mlkit.genai.prompt.modelConfig
import com.google.mlkit.genai.schema.tools.FunctionDeclaration
import com.mhss.app.data.nano.GeminiNanoChatClient
import com.mhss.app.domain.gemininano.GeminiNanoMode
import com.mhss.app.domain.gemininano.GeminiNanoService
import com.mhss.app.domain.gemininano.GeminiNanoStatus
import com.mhss.app.domain.model.AiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import java.io.Closeable

@Single(binds = [GeminiNanoService::class, GeminiNanoChatClient::class])
class GeminiNanoServiceImpl(
    @Named("applicationScope") private val applicationScope: CoroutineScope
) : GeminiNanoService, GeminiNanoChatClient, Closeable {

    private val _status = MutableStateFlow<GeminiNanoStatus>(GeminiNanoStatus.Checking)
    override val status: StateFlow<GeminiNanoStatus> = _status.asStateFlow()

    private var model: GenerativeModel? = null
    private var currentMode: GeminiNanoMode? = null
    private var currentReleaseStage: Int? = null
    private var downloadJob: Job? = null
    private var detectedReleaseStage: Int = ModelReleaseStage.PREVIEW
    private var downloadingMode: GeminiNanoMode? = null
    private var downloadingReleaseStage: Int? = null
    private var cachedTools: Pair<List<ToolDescriptor>, List<FunctionDeclaration>>? = null
    private var cachedFeatures: Pair<GenerativeModel, List<Int>>? = null

    override suspend fun refreshStatus(mode: GeminiNanoMode) {
        if (downloadJob?.isActive == true && downloadingMode == mode) return
        if (downloadJob?.isActive == true) {
            downloadJob?.cancel()
            downloadingMode = null
            downloadingReleaseStage = null
        }
        _status.value = GeminiNanoStatus.Checking
        cachedFeatures = null
        var releaseStage = ModelReleaseStage.PREVIEW
        var status = checkAvailability(mode, releaseStage)

        if (status is GeminiNanoStatus.Unsupported || status is GeminiNanoStatus.Error) {
            // try stable release if preview is not available
            val stableStatus = checkAvailability(mode, ModelReleaseStage.STABLE)
            if (stableStatus !is GeminiNanoStatus.Unsupported && stableStatus !is GeminiNanoStatus.Error) {
                status = stableStatus
                releaseStage = ModelReleaseStage.STABLE
            }
        }

        detectedReleaseStage = releaseStage
        _status.value = status
    }

    private suspend fun checkAvailability(
        mode: GeminiNanoMode,
        releaseStage: Int
    ): GeminiNanoStatus {
        return runCatching {
            val model = getOrInitModel(mode, releaseStage)
            val status = model.checkStatus()
            when (status) {
                FeatureStatus.AVAILABLE -> {
                    getReadyStatus(model)
                }
                FeatureStatus.DOWNLOADABLE -> GeminiNanoStatus.Downloadable()
                FeatureStatus.DOWNLOADING -> {
                    startDownload(mode, releaseStage)
                    GeminiNanoStatus.Downloadable(isDownloading = true)
                }
                FeatureStatus.UNAVAILABLE -> GeminiNanoStatus.Unsupported()
                else -> GeminiNanoStatus.Unsupported()
            }
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            GeminiNanoStatus.Unsupported(e.message)
        }
    }

    private suspend fun getReadyStatus(model: GenerativeModel): GeminiNanoStatus.Ready {
        val modelName = try {
            model.getBaseModelName().takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }
        return GeminiNanoStatus.Ready(modelName, Feature.FUNCTION_CALLING in getAvailableFeatures(model))
    }

    override suspend fun supportsTools(mode: GeminiNanoMode): Boolean {
        return Feature.FUNCTION_CALLING in getAvailableFeatures(getOrInitModel(mode, detectedReleaseStage))
    }

    private suspend fun getAvailableFeatures(model: GenerativeModel): List<Int> {
        val cached = cachedFeatures
        if (cached != null && cached.first === model) return cached.second
        val features = try {
            model.getAvailableFeatures()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            return emptyList()
        }
        cachedFeatures = model to features
        return features
    }

    override fun download(mode: GeminiNanoMode) {
        startDownload(mode, detectedReleaseStage)
    }

    override suspend fun sendMessage(
        messages: List<AiMessage>,
        systemMessage: String,
        mode: GeminiNanoMode,
        tools: List<ToolDescriptor>
    ): Message.Assistant {
        val model = getOrInitModel(mode, detectedReleaseStage)
        val features = getAvailableFeatures(model)
        val supportsTools = Feature.FUNCTION_CALLING in features
        val supportsSystemPrompt = Feature.SYSTEM_PROMPT in features
        val supportsThinking = Feature.THINKING_MODE in features
        val declarations = if (supportsTools) getToolDeclarations(tools) else emptyList()
        val contents = messages.toNanoContents(
            supportsTools = supportsTools,
            instructionsPrefix = systemMessage.takeUnless { supportsSystemPrompt }
        )
        val request = GenerateContentRequest.Builder(contents).apply {
            temperature =  0.65f
            topK = 20
            enableThinking = supportsThinking
            if (supportsSystemPrompt) systemInstruction = SystemInstruction(systemMessage)
            if (declarations.isNotEmpty()) setTools(declarations)
        }.build()

        val response = model.generateContent(request)
        return response.candidates.firstOrNull().toKoogMessage()
    }

    private fun getToolDeclarations(tools: List<ToolDescriptor>): List<FunctionDeclaration> {
        val cached = cachedTools
        if (cached != null && cached.first == tools) return cached.second
        return tools.map { it.toFunctionDeclaration() }.also { cachedTools = tools to it }
    }

    override fun sendPrompt(
        prompt: String,
        mode: GeminiNanoMode
    ): Flow<String> = flow {
        val model = getOrInitModel(mode, detectedReleaseStage)
        val request = generateContentRequest(TextPart(prompt)) {
            temperature = 0.65f
            topK = 20
        }
        model.generateContentStream(request).collect { response ->
            response.candidates.firstOrNull()?.text?.let { chunk ->
                emit(chunk)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun startDownload(mode: GeminiNanoMode, releaseStage: Int) {
        if (downloadJob?.isActive == true && downloadingMode == mode && downloadingReleaseStage == releaseStage) return
        downloadJob?.cancel()
        downloadingMode = mode
        downloadingReleaseStage = releaseStage
        downloadJob = applicationScope.launch {
            _status.value = GeminiNanoStatus.Downloadable(isDownloading = true)
            var totalBytes = 0L
            val downloadingModel = getOrInitModel(mode, releaseStage)
            downloadingModel.download()
                .catch { e ->
                    _status.value = GeminiNanoStatus.Error(e.message ?: "Download failed")
                    downloadingMode = null
                    downloadingReleaseStage = null
                }
                .collect { downloadStatus ->
                    when (downloadStatus) {
                        is DownloadStatus.DownloadStarted -> {
                            totalBytes = downloadStatus.bytesToDownload
                            _status.value = GeminiNanoStatus.Downloadable(
                                progress = 0.01f,
                                isDownloading = true
                            )
                        }
                        is DownloadStatus.DownloadProgress -> {
                            val progress = if (totalBytes > 0) {
                                downloadStatus.totalBytesDownloaded.toFloat() / totalBytes
                            } else {
                                0f
                            }
                            _status.value = GeminiNanoStatus.Downloadable(
                                progress = progress.coerceIn(0f, 1f),
                                isDownloading = true
                            )
                        }
                        is DownloadStatus.DownloadFailed -> {
                            _status.value = GeminiNanoStatus.Error(
                                downloadStatus.e.message ?: "Download failed"
                            )
                            downloadingMode = null
                            downloadingReleaseStage = null
                        }
                        is DownloadStatus.DownloadCompleted -> {
                            _status.value = getReadyStatus(downloadingModel)
                            downloadingMode = null
                            downloadingReleaseStage = null
                        }
                    }
                }
        }
    }

    private fun getOrInitModel(
        mode: GeminiNanoMode,
        releaseStage: Int
    ): GenerativeModel {
        if (model != null && currentMode == mode && currentReleaseStage == releaseStage) return model!!
        model?.close()
        cachedFeatures = null
        currentMode = mode
        currentReleaseStage = releaseStage
        return Generation.getClient(
            generationConfig {
                modelConfig = modelConfig {
                    this.releaseStage = releaseStage
                    this.preference = mode.toModelPreference()
                }
            }
        ).also {
            model = it
        }
    }

    override suspend fun warmup(mode: GeminiNanoMode) {
        if (_status.value == GeminiNanoStatus.Checking) {
            refreshStatus(mode)
        }
        runCatching { getOrInitModel(mode, detectedReleaseStage).warmup() }
    }

    override fun close() {
        downloadJob?.cancel()
        downloadingMode = null
        downloadingReleaseStage = null
        model?.close()
        model = null
        cachedFeatures = null
    }
}

private fun GeminiNanoMode.toModelPreference(): Int {
    return when (this) {
        GeminiNanoMode.Fast -> ModelPreference.FAST
        GeminiNanoMode.Full -> ModelPreference.FULL
    }
}
