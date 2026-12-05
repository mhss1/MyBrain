package com.mhss.app.data.gemininano

import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.agents.core.tools.ToolParameterType
import com.google.mlkit.genai.schema.tools.FunctionDeclaration
import com.google.mlkit.genai.schema.tools.FunctionSchema
import com.google.mlkit.genai.schema.tools.FunctionType

internal fun ToolDescriptor.toFunctionDeclaration() = FunctionDeclaration(
    name = name,
    description = description,
    parameters = FunctionSchema(
        type = FunctionType.OBJECT,
        properties = (requiredParameters + optionalParameters).associate { parameter ->
            parameter.name to parameter.type.toFunctionSchema(parameter.description)
        },
        required = requiredParameters.map { it.name }
    )
)

private fun ToolParameterType.toFunctionSchema(description: String? = null): FunctionSchema = when (this) {
    ToolParameterType.String -> FunctionSchema(type = FunctionType.STRING, description = description)
    ToolParameterType.Integer -> FunctionSchema(type = FunctionType.INTEGER, description = description)
    ToolParameterType.Float -> FunctionSchema(type = FunctionType.NUMBER, description = description)
    ToolParameterType.Boolean -> FunctionSchema(type = FunctionType.BOOLEAN, description = description)
    ToolParameterType.Null -> FunctionSchema(type = FunctionType.NULL, description = description)
    is ToolParameterType.Enum -> FunctionSchema(
        type = FunctionType.STRING,
        description = description,
        enum = entries.toList()
    )
    is ToolParameterType.List -> FunctionSchema(
        type = FunctionType.ARRAY,
        description = description,
        items = itemsType.toFunctionSchema()
    )
    is ToolParameterType.Object -> FunctionSchema(
        type = FunctionType.OBJECT,
        description = description,
        properties = properties.associate { parameter ->
            parameter.name to parameter.type.toFunctionSchema(parameter.description)
        },
        required = requiredProperties
    )
    is ToolParameterType.AnyOf -> toAnyOfSchema(description)
}

private fun ToolParameterType.AnyOf.toAnyOfSchema(description: String?): FunctionSchema {
    val nonNullTypes = types.filter { it.type != ToolParameterType.Null }
    if (nonNullTypes.size == 1 && nonNullTypes.size < types.size) {
        return nonNullTypes.single().type.toFunctionSchema(description).withNullable()
    }
    return FunctionSchema(
        type = FunctionType.UNSPECIFIED,
        description = description,
        anyOf = types.map { it.type.toFunctionSchema(it.description) }
    )
}

private fun FunctionSchema.withNullable() = FunctionSchema(
    type = type,
    description = description,
    properties = properties,
    required = required,
    enum = enum,
    nullable = true,
    items = items,
    anyOf = anyOf
)
