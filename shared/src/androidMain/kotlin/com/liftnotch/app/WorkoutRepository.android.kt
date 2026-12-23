package com.liftnotch.app

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.liftnotch.app.db.LiftnotchDatabase

fun createWorkoutRepository(context: Context): WorkoutRepository =
    WorkoutRepository(
        AndroidSqliteDriver(
            schema = LiftnotchDatabase.Schema,
            context = context,
            name = "liftnotch.db",
            callback = object : AndroidSqliteDriver.Callback(LiftnotchDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    super.onConfigure(db)
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
    )
