package com.garagevault.app

import android.content.Context
import androidx.room.Room
import com.garagevault.app.data.backup.BackupManager
import com.garagevault.app.data.db.AppDatabase
import com.garagevault.app.data.files.FileStore
import com.garagevault.app.data.prefs.SettingsRepository
import com.garagevault.app.data.repo.VaultRepository

class AppGraph(context: Context) {
    val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "garage_vault.db"
    ).build()

    val fileStore = FileStore(context.applicationContext)
    val repository = VaultRepository(database, fileStore)
    val settingsRepository = SettingsRepository(context.applicationContext)
    val backupManager = BackupManager(context.applicationContext, database)
}
