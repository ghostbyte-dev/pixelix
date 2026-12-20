package com.daniebeler.pfpixelix.domain.repository.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.daniebeler.pfpixelix.utils.KmpContext
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.resolve

internal actual fun cacheDatabaseBuilder(context: KmpContext): RoomDatabase.Builder<CacheDatabase> =
    Room.databaseBuilder<CacheDatabase>(FileKit.filesDir.resolve(CACHE_DATABASE_NAME).path)
        .setDriver(BundledSQLiteDriver())
