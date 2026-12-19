package com.daniebeler.pfpixelix.domain.repository.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.daniebeler.pfpixelix.utils.KmpContext

internal actual fun cacheDatabaseBuilder(context: KmpContext): RoomDatabase.Builder<CacheDatabase> =
    Room.databaseBuilder<CacheDatabase>(context.applicationContext, CACHE_DATABASE_NAME)
        .setDriver(BundledSQLiteDriver())
