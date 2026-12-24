package com.liftnotch.app

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.liftnotch.app.db.LiftnotchDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MigrationTest {

    /** The tables exactly as they were in version 1. Don't update them when the schema changes. */
    private val version1 = listOf(
        "CREATE TABLE workout (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL, finished_at INTEGER, body_weight_kg REAL)",
        "CREATE UNIQUE INDEX one_unfinished_workout ON workout (finished_at IS NULL) WHERE finished_at IS NULL",
        "CREATE TABLE exercise (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, is_bodyweight INTEGER NOT NULL)",
        "CREATE TABLE workout_set (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, workout_id INTEGER NOT NULL REFERENCES workout (id) ON DELETE CASCADE, exercise_id INTEGER NOT NULL REFERENCES exercise (id), weight_kg REAL NOT NULL, body_weight_kg REAL, reps INTEGER NOT NULL)",
        "CREATE INDEX workout_set_workout ON workout_set (workout_id)",
        "INSERT INTO workout (started_at, finished_at) VALUES (1000, 2000)",
        "INSERT INTO exercise (name, is_bodyweight) VALUES ('Bench press', 0)",
        "INSERT INTO workout_set (workout_id, exercise_id, weight_kg, reps) VALUES (1, 1, 60.0, 8)",
    )

    @Test
    fun keepsWorkoutsFromVersion1() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        version1.forEach { driver.execute(null, it, 0) }

        LiftnotchDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = LiftnotchDatabase.Schema.version)

        val workout = WorkoutRepository(driver).history().first().single()
        assertEquals(480.0, workout.sets.single().set.volumeKg)
        assertEquals(false, workout.isExported)
    }
}
