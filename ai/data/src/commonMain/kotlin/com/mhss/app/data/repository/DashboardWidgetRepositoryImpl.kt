package com.mhss.app.data.repository

import com.mhss.app.database.dao.DashboardWidgetDao
import com.mhss.app.database.entity.DashboardWidgetEntity
import com.mhss.app.database.helpers.DatabaseTransactionProvider
import com.mhss.app.domain.MAX_DASHBOARD_WIDGETS
import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.model.DashboardWidgetKind
import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.domain.repository.DashboardWidgetRepository
import com.mhss.app.visualization.Visualization
import com.mhss.app.visualization.VisualizationCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Single
class DashboardWidgetRepositoryImpl(
    private val dao: DashboardWidgetDao,
    private val transactions: DatabaseTransactionProvider,
    @Named("defaultDispatcher") private val defaultDispatcher: CoroutineDispatcher
) : DashboardWidgetRepository {

    override fun observeWidgets(): Flow<List<DashboardWidget>> = dao.observeWidgets()
        .map { entities -> entities.mapNotNull { it.toDashboardWidget() } }
        .flowOn(defaultDispatcher)

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun addCustomWidget(visualization: Visualization) {
        val definition = withContext(defaultDispatcher) { VisualizationCodec.encode(visualization) }
        transactions.runInTransaction {
            check(dao.countByKind(DashboardWidgetKind.Custom.key) < MAX_DASHBOARD_WIDGETS) {
                "Dashboard widget limit reached"
            }
            dao.insert(
                DashboardWidgetEntity(
                    id = Uuid.generateV7().toString(),
                    kind = DashboardWidgetKind.Custom.key,
                    definition = definition,
                    position = dao.getLastPosition() + 1,
                    size = DashboardWidgetKind.Custom.defaultSize.name
                )
            )
        }
    }

    override suspend fun setVisible(id: String, visible: Boolean) = dao.setVisible(id, visible)

    override suspend fun setSize(id: String, size: DashboardWidgetSize) = dao.setSize(id, size.name)

    override suspend fun updateOrder(orderedIds: List<String>) = transactions.runInTransaction {
        orderedIds.forEachIndexed { position, id -> dao.setPosition(id, position) }
    }

    override suspend fun deleteCustomWidget(id: String) = dao.deleteByKind(id, DashboardWidgetKind.Custom.key)

    private fun DashboardWidgetEntity.toDashboardWidget(): DashboardWidget? {
        val widgetKind = DashboardWidgetKind.entries.firstOrNull { it.key == kind } ?: return null
        return DashboardWidget(
            id = id,
            kind = widgetKind,
            visualization = definition?.let(::decodeOrNull),
            visible = visible,
            size = DashboardWidgetSize.entries.firstOrNull { it.name == size } ?: widgetKind.defaultSize
        )
    }

    private fun decodeOrNull(definition: String): Visualization? = try {
        VisualizationCodec.decode(definition)
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        null
    }
}
