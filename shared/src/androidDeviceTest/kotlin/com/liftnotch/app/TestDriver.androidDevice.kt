package com.liftnotch.app

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.liftnotch.app.db.LiftnotchDatabase

actual fun createTestDriver(): SqlDriver =
    AndroidSqliteDriver(
        schema = LiftnotchDatabase.Schema,
        context = InstrumentationRegistry.getInstrumentation().targetContext,
        name = null, // in memory
        callback = object : AndroidSqliteDriver.Callback(LiftnotchDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.setForeignKeyConstraintsEnabled(true)
            }
        },
    )
