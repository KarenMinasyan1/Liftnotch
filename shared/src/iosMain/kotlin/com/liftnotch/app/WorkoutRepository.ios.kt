package com.liftnotch.app

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import com.liftnotch.app.db.LiftnotchDatabase

fun createWorkoutRepository(): WorkoutRepository =
    WorkoutRepository(
        NativeSqliteDriver(
            schema = LiftnotchDatabase.Schema,
            name = "liftnotch.db",
            onConfiguration = {
                it.copy(extendedConfig = DatabaseConfiguration.Extended(foreignKeyConstraints = true))
            },
        )
    )
