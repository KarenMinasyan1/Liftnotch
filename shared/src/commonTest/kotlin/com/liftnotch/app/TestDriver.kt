package com.liftnotch.app

import app.cash.sqldelight.db.SqlDriver

/** An empty database in memory. Each platform needs its own driver. */
expect fun createTestDriver(): SqlDriver
