package com.example.data

import android.content.Context
import com.example.data.ai.AiAssistantClient
import com.example.data.ai.AiCredentialStore
import com.example.data.apps.AppRepository
import com.example.data.backup.LauncherBackupManager
import com.example.data.db.LauncherDatabase
import com.example.data.icons.IconPackManager
import com.example.data.prefs.LauncherSettingsDataStore
import com.example.data.repository.LauncherRepository
import com.example.util.IconCache
import com.example.util.WidgetHostManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database = LauncherDatabase.getInstance(appContext)
    val settingsStore = LauncherSettingsDataStore(appContext)
    val aiCredentialStore = AiCredentialStore(appContext)
    val aiAssistantClient = AiAssistantClient(appContext, aiCredentialStore)
    val iconPackManager = IconPackManager(appContext)
    val iconCache = IconCache(appContext, iconPackManager)
    val widgetHostManager = WidgetHostManager(appContext)
    val appRepository = AppRepository(appContext, iconCache, applicationScope)
    val backupManager = LauncherBackupManager(
        context = appContext,
        dao = database.launcherDao(),
        settingsStore = settingsStore,
        widgetHostManager = widgetHostManager
    )
    val launcherRepository = LauncherRepository(
        dao = database.launcherDao(),
        settingsStore = settingsStore,
        appRepository = appRepository,
        widgetHostManager = widgetHostManager,
        iconPackManager = iconPackManager,
        iconCache = iconCache,
        backupManager = backupManager,
        aiCredentialStore = aiCredentialStore,
        aiAssistantClient = aiAssistantClient
    )
}
