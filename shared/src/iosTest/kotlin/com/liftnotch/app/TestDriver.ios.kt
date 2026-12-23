package com.liftnotch.app

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.inMemoryDriver
import co.touchlab.sqliter.DatabaseConfiguration
import com.liftnotch.app.db.LiftnotchDatabase

actual fun createTestDriver(): SqlDriver =
    inMemoryDriver(
        schema = LiftnotchDatabase.Schema,
        extendedConfig = DatabaseConfiguration.Extended(foreignKeyConstraints = true),
    )
