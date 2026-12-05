package com.mhss.app.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.mhss.app.database.entity.DashboardWidgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DashboardWidgetDao {
    @Query("SELECT * FROM dashboard_widgets ORDER BY position, id")
    fun observeWidgets(): Flow<List<DashboardWidgetEntity>>

    @Query("SELECT COUNT(*) FROM dashboard_widgets WHERE kind = :kind")
    suspend fun countByKind(kind: Int): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM dashboard_widgets")
    suspend fun getLastPosition(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(widget: DashboardWidgetEntity)

    @Query("UPDATE dashboard_widgets SET visible = :visible WHERE id = :id")
    suspend fun setVisible(id: String, visible: Boolean)

    @Query("UPDATE dashboard_widgets SET size = :size WHERE id = :id")
    suspend fun setSize(id: String, size: String)

    @Query("UPDATE dashboard_widgets SET position = :position WHERE id = :id")
    suspend fun setPosition(id: String, position: Int)

    @Query("DELETE FROM dashboard_widgets WHERE id = :id AND kind = :kind")
    suspend fun deleteByKind(id: String, kind: Int)
}
