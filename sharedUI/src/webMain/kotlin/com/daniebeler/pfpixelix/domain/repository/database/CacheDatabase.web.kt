@file:OptIn(ExperimentalWasmJsInterop::class)

package com.daniebeler.pfpixelix.domain.repository.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.daniebeler.pfpixelix.utils.KmpContext
import org.w3c.dom.Worker

internal actual fun cacheDatabaseBuilder(context: KmpContext): RoomDatabase.Builder<CacheDatabase> =
    Room.databaseBuilder<CacheDatabase>(CACHE_DATABASE_NAME)
        .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))

// Webpack bundles webApp/src/commonMain/resources/sqlite-worker.js through this exact expression.
private fun createSqliteWorker(): Worker =
    js("""new Worker(new URL("./sqlite-worker.js", import.meta.url))""")
