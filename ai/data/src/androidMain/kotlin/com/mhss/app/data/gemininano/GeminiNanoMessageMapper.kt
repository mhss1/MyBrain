package com.mhss.app.data.gemininano

import ai.koog.prompt.message.Message
import ai.koog.prompt.message.MessagePart
import ai.koog.prompt.message.ResponseMetaInfo
import com.google.mlkit.genai.common.FunctionArgValue
import com.google.mlkit.genai.common.FunctionCall
import com.google.mlkit.genai.prompt.Candidate
import com.google.mlkit.genai.prompt.Content
import com.google.mlkit.genai.prompt.FunctionCallPart
import com.google.mlkit.genai.prompt.FunctionResponsePart
import com.google.mlkit.genai.prompt.content
import com.mhss.app.data.json
import com.mhss.app.domain.model.AiMessage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock

internal fun List<AiMessage>.toNanoContents(
    supportsTools: Boolean,
    instructionsPrefix: String? = null
): List<Content> = buildList {
    var pendingInstructions = instructionsPrefix
    for (message in this@toNanoContents) {
        when (message) {
            is AiMessage.UserMessage -> {
                val userText = message.content + message.attachmentsText
                add(content(Content.Role.USER) {
                    text(pendingInstructions?.let { "$it\n\n$userText" } ?: userText)
                })
                pendingInstructions = null
            }
            is AiMessage.AssistantMessage -> if (message.content.isNotBlank()) {
                add(content(Content.Role.MODEL) { text(message.content) })
            }
            is AiMessage.ToolCall -> {
                if (!supportsTools) {
                    add(content(Content.Role.MODEL) {
                        text("${message.name}: ${message.resultRawContent}")
                    })
                    continue
                }
                val arguments = try {
                    json.parseToJsonElement(message.rawContent)
                        .jsonObject
                        .toFunctionArguments()
                } catch (e: IllegalArgumentException) {
                    if (!message.isFailed) throw e

                    add(content(Content.Role.MODEL) {
                        text(
                            "Tool: ${message.name}\n" +
                                "Arguments: ${message.rawContent}\n" +
                                "Error: ${message.resultRawContent}"
                        )
                    })
                    continue
                }
                val callId = message.id ?: message.uuid
                val precedingModelContent = lastOrNull()?.takeIf { it.role == Content.Role.MODEL }
                if (precedingModelContent != null) removeAt(lastIndex)
                add(content(Content.Role.MODEL) {
                    precedingModelContent?.parts?.forEach { addPart(it) }
                    addPart(FunctionCallPart(FunctionCall(
                        name = message.name,
                        arguments = arguments,
                        id = callId
                    )))
                })
                add(content(Content.Role.USER) {
                    val response = if (message.isFailed) {
                        mapOf("error" to message.resultRawContent)
                    } else {
                        mapOf("result" to json.parseToJsonElement(message.resultRawContent).toResponseValue())
                    }
                    addPart(FunctionResponsePart(id = callId, name = message.name, response = response))
                })
            }
        }
    }
}

internal fun Candidate?.toKoogMessage(): Message.Assistant = Message.Assistant(
    parts = buildList {
        this@toKoogMessage?.text?.takeIf { it.isNotBlank() }?.let { add(MessagePart.Text(it)) }
        this@toKoogMessage?.functionCalls?.forEach { call ->
            add(MessagePart.Tool.Call(
                id = call.id,
                tool = call.name,
                args = JsonObject(call.arguments.mapValues { it.value.toJsonElement() }).toString()
            ))
        }
    },
    metaInfo = ResponseMetaInfo(timestamp = Clock.System.now())
)

private fun FunctionArgValue?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is FunctionArgValue.StringValue -> JsonPrimitive(value)
    is FunctionArgValue.IntValue -> JsonPrimitive(value)
    is FunctionArgValue.LongValue -> JsonPrimitive(value)
    is FunctionArgValue.DoubleValue -> JsonPrimitive(value)
    is FunctionArgValue.BoolValue -> JsonPrimitive(value)
    is FunctionArgValue.ListValue -> JsonArray(values.map { it.toJsonElement() })
    is FunctionArgValue.MapValue -> JsonObject(map.mapValues { it.value.toJsonElement() })
}

private fun JsonElement.toFunctionArgValue(): FunctionArgValue? = when (this) {
    JsonNull -> null
    is JsonObject -> FunctionArgValue.MapValue(toFunctionArguments())
    is JsonArray -> FunctionArgValue.ListValue(map {
        requireNotNull(it.toFunctionArgValue()) { "Gemini Nano does not support null array arguments" }
    })
    is JsonPrimitive -> when {
        isString -> FunctionArgValue.StringValue(content)
        booleanOrNull != null -> FunctionArgValue.BoolValue(booleanOrNull!!)
        longOrNull != null -> FunctionArgValue.LongValue(longOrNull!!)
        else -> FunctionArgValue.DoubleValue(double)
    }
}

private fun JsonObject.toFunctionArguments(): Map<String, FunctionArgValue> = buildMap {
    for ((name, value) in this@toFunctionArguments) {
        value.toFunctionArgValue()?.let { put(name, it) }
    }
}

private fun JsonElement.toResponseValue(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> mapValues { it.value.toResponseValue() }
    is JsonArray -> map { it.toResponseValue() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        else -> double
    }
}
