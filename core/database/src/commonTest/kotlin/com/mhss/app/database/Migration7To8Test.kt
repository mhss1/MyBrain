package com.mhss.app.database

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.mhss.app.database.migrations.MIGRATION_7_8
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Migration7To8Test : PlatformTest() {
    private val databaseName = "migration-7-to-8-test.db"
    private lateinit var helper: MigrationTestHelper

    @BeforeTest
    fun prepareDatabase() {
        deleteTestDatabase(databaseName)
        helper = createMigrationTestHelper(databaseName)
    }

    @AfterTest
    fun cleanUpDatabase() {
        deleteTestDatabase(databaseName)
    }

    @Test
    fun `migration 7 to 8 validates schema and seeds four widgets with integer kinds`() = runTest {
        helper.createDatabase(7).close()

        helper.runMigrationsAndValidate(8, listOf(MIGRATION_7_8)).use { connection ->
            val widgets = connection.readRows(
                "SELECT id, kind, definition, position, visible, size, typeof(kind) " +
                    "FROM dashboard_widgets ORDER BY position, id"
            )

            assertEquals(
                listOf(
                    listOf("Calendar", "0", null, "0", "1", "Wide", "integer"),
                    listOf("Tasks", "1", null, "1", "1", "Wide", "integer"),
                    listOf("Mood", "2", null, "2", "1", "Compact", "integer"),
                    listOf("Summary", "3", null, "3", "1", "Compact", "integer")
                ),
                widgets
            )
        }
    }

    @Test
    fun `migration 7 to 8 preserves existing data and sync sequence`() = runTest {
        val before = helper.createDatabase(7).use { connection ->
            connection.execSQL(
                "INSERT INTO notes (title, content, created_date, updated_date, pinned, folder_id, id, sync_seq) " +
                    "VALUES ('Note', 'Full note content', 100, 200, 1, NULL, 'note-1', 12)"
            )
            connection.execSQL(
                "INSERT INTO tasks (title, description, is_completed, priority, created_date, updated_date, " +
                    "sub_tasks, dueDate, recurring, frequency, frequency_amount, alarmId, id, sync_seq) " +
                    "VALUES ('Due task', 'Description', 0, 2, 100, 200, '[]', 500, 1, 2, 3, 42, 'task-1', 14), " +
                    "('Completed task', '', 1, 0, 300, 400, '[]', NULL, 0, 2, 1, NULL, 'task-2', 15)"
            )
            connection.execSQL("INSERT INTO sync_state (id, last_seq) VALUES (1, 200)")

            listOf("notes", "tasks", "sync_state").associateWith { table ->
                connection.readRows("SELECT * FROM `$table` ORDER BY id")
            }
        }

        helper.runMigrationsAndValidate(8, listOf(MIGRATION_7_8)).use { connection ->
            before.forEach { (table, rows) ->
                assertEquals(
                    rows,
                    connection.readRows("SELECT * FROM `$table` ORDER BY id"),
                    "Data changed in $table"
                )
            }
        }
    }

    private suspend fun SQLiteConnection.readRows(query: String): List<List<String?>> =
        prepare(query).use { statement ->
            buildList {
                while (statement.step()) {
                    add(
                        List(statement.getColumnCount()) { column ->
                            if (statement.isNull(column)) null else statement.getText(column)
                        }
                    )
                }
            }
        }
}
