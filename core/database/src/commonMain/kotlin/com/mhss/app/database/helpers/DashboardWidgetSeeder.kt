package com.mhss.app.database.helpers

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal fun insertDefaultDashboardWidgets(connection: SQLiteConnection) {
    connection.execSQL(
        """
        INSERT OR IGNORE INTO dashboard_widgets (id, kind, definition, position, visible, size)
        VALUES ('Calendar', 0, NULL, 0, 1, 'Wide'),
               ('Tasks', 1, NULL, 1, 1, 'Wide'),
               ('Mood', 2, NULL, 2, 1, 'Compact'),
               ('Summary', 3, NULL, 3, 1, 'Compact')
        """.trimIndent()
    )
}
