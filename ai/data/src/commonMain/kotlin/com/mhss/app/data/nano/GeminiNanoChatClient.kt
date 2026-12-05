package com.mhss.app.data.nano

import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.prompt.message.Message
import com.mhss.app.domain.gemininano.GeminiNanoMode
import com.mhss.app.domain.model.AiMessage

interface GeminiNanoChatClient {
    suspend fun sendMessage(
        messages: List<AiMessage>,
        systemMessage: String,
        mode: GeminiNanoMode,
        tools: List<ToolDescriptor>
    ): Message.Assistant
}
