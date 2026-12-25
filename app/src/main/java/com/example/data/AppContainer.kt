package com.example.data

import android.content.Context
import com.example.data.apps.AppRepository
import com.example.data.db.LauncherDatabase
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
    val iconCache = IconCache(appContext)
    val widgetHostManager = WidgetHostManager(appContext)
    val appRepository = AppRepository(appContext, iconCache, applicationScope)
    val launcherRepository = LauncherRepository(
        dao = database.launcherDao(),
        settingsStore = settingsStore,
        appRepository = appRepository,
        widgetHostManager = widgetHostManager
    )
}
