package com.example.workspace.data

import android.content.Context
import androidx.room.Room
import com.example.workspace.core.database.WorkspaceDatabase
import com.example.workspace.core.security.SecureSecretStore
import com.example.workspace.data.ai.GeminiClient

class AppContainer(context: Context) {
    private val database = Room.databaseBuilder(
        context = context.applicationContext,
        klass = WorkspaceDatabase::class.java,
        name = "workspace.db",
    )
        .addMigrations(
            WorkspaceDatabase.MIGRATION_1_2,
            WorkspaceDatabase.MIGRATION_2_3,
            WorkspaceDatabase.MIGRATION_3_4,
            WorkspaceDatabase.MIGRATION_4_5,
        )
        .build()

    val workspaceRepository = WorkspaceRepository(database)
    val settingsRepository = SettingsRepository.from(context.applicationContext)
    val backupRepository = BackupRepository(database)
    private val secureSecretStore = SecureSecretStore(context.applicationContext)

    val aiRepository = AiRepository(
        aiDao = database.aiDao(),
        workspaceRepository = workspaceRepository,
        settingsRepository = settingsRepository,
        secureSecretStore = secureSecretStore,
        geminiClient = GeminiClient(),
    )
}
