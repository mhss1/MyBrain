package com.mhss.app.data.tools

import ai.koog.agents.core.tools.Tool
import ai.koog.agents.core.tools.ToolBase
import ai.koog.serialization.typeToken
import com.mhss.app.domain.visualizationCatalogInstructions
import com.mhss.app.visualization.VISUALIZATION_CATALOG_TOOL_NAME
import com.mhss.app.visualization.VISUALIZE_TOOL_NAME
import com.mhss.app.visualization.Visualization
import com.mhss.app.visualization.VisualizationCodec
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Factory

@Factory
class VisualizationToolSet {
    private val getCatalogTool = object : Tool<GetVisualizationCatalogArgs, VisualizationCatalogResult>(
        argsType = typeToken<GetVisualizationCatalogArgs>(),
        resultType = typeToken<VisualizationCatalogResult>(),
        name = VISUALIZATION_CATALOG_TOOL_NAME,
        description = "Get the component catalog and JSON format required by $VISUALIZE_TOOL_NAME. Call once per conversation before the first $VISUALIZE_TOOL_NAME call."
    ) {
        override suspend fun execute(args: GetVisualizationCatalogArgs): VisualizationCatalogResult =
            VisualizationCatalogResult(visualizationCatalogInstructions)
    }

    private val visualizeTool = object : Tool<VisualizeArgs, VisualizeResult>(
        argsType = typeToken<VisualizeArgs>(),
        resultType = typeToken<VisualizeResult>(),
        name = VISUALIZE_TOOL_NAME,
        description = "Render a native interactive widget in chat. Pass definition as a JSON string following the catalog from $VISUALIZATION_CATALOG_TOOL_NAME."
    ) {
        override suspend fun execute(args: VisualizeArgs): VisualizeResult {
            val visualization = decodeDefinition(args.definition)
            return VisualizeResult(VisualizationCodec.encode(visualization))
        }
    }

    val tools: List<ToolBase<*, *>> = listOf(getCatalogTool, visualizeTool)

    private fun decodeDefinition(definition: String): Visualization = try {
        VisualizationCodec.decode(definition)
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        throw IllegalArgumentException(
            "Invalid visualization: ${exception.message}. Follow the catalog from $VISUALIZATION_CATALOG_TOOL_NAME and retry."
        )
    }
}

@Serializable
class GetVisualizationCatalogArgs

@Serializable
data class VisualizationCatalogResult(val catalog: String)

@Serializable
data class VisualizeArgs(val definition: String)

@Serializable
data class VisualizeResult(val definition: String)
