package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.AppContainer
import com.example.model.PendingWidgetSelection
import com.example.model.WidgetPlacement
import com.example.ui.LauncherScreen
import com.example.ui.theme.SlateLauncherTheme
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.viewmodel.LauncherViewModel
import android.Manifest
import com.example.util.BiometricHelper
import com.example.util.ContactsSearchHelper
import com.example.util.CustomWallpaperHelper
import com.example.util.DeviceStatusHelper
import com.example.util.LauncherIntents
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(
            repository = appContainer.launcherRepository,
            appRepository = appContainer.appRepository
        )
    }

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetProvider: ComponentName? = null
    private var pendingPlacement: WidgetPlacement? = null

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val placement = pendingPlacement
        if (result.resultCode == Activity.RESULT_OK &&
            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            placement != null
        ) {
            proceedToConfigureOrInsert(widgetId, placement)
        } else {
            cancelPendingWidget()
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@registerForActivityResult
        viewModel.exportBackup(uri) { ok ->
            val msgRes = if (ok) R.string.backup_export_success else R.string.backup_export_failed
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@registerForActivityResult
        viewModel.importBackup(uri) { ok ->
            val msgRes = if (ok) R.string.backup_import_success else R.string.backup_import_failed
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateContactsPermissionStatus(granted)
    }

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri ?: return@registerForActivityResult
        lifecycleScope.launch {
            val savedPath = CustomWallpaperHelper.saveFromUri(this@MainActivity, uri)
            if (savedPath != null) {
                viewModel.saveCustomWallpaper(savedPath)
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.wallpaper_custom_saved),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.wallpaper_custom_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restorePendingWidgetState(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val icons by viewModel.icons.collectAsStateWithLifecycle()
            val isDark = resolveIsDarkTheme(uiState.settings.themeMode)

            LaunchedEffect(isDark) {
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }

            SlateLauncherTheme(
                themeMode = uiState.settings.themeMode,
                accentStyle = uiState.settings.accentStyle,
                blurEnabled = uiState.settings.blurEnabled,
                glassOpacity = uiState.settings.glassOpacity,
                iconShape = uiState.settings.iconShape,
                fontScale = uiState.settings.fontScale,
                badgeStyle = uiState.settings.badgeStyle,
                notificationCounts = uiState.notificationCounts
            ) {
                LauncherScreen(
                    uiState = uiState,
                    icons = icons,
                    widgetHostManager = appContainer.widgetHostManager,
                    onRequestPlaceWidget = ::beginWidgetPlacement,
                    onRequestBiometricUnlock = ::promptHiddenAppsUnlock,
                    onExportBackup = {
                        exportBackupLauncher.launch(DEFAULT_BACKUP_FILENAME)
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onOpenNotificationSettings = {
                        LauncherIntents.openNotificationListenerSettings(this)
                    },
                    onRequestContactsPermission = {
                        if (ContactsSearchHelper.hasReadContactsPermission(this)) {
                            viewModel.updateContactsPermissionStatus(true)
                        } else {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    onPickCustomWallpaper = {
                        pickWallpaperLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearCustomWallpaper = {
                        lifecycleScope.launch {
                            CustomWallpaperHelper.clear(this@MainActivity)
                            viewModel.clearCustomWallpaper()
                        }
                    },
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appContainer.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateNotificationAccessStatus(
            LauncherIntents.isNotificationListenerEnabled(this)
        )
        viewModel.updateContactsPermissionStatus(
            ContactsSearchHelper.hasReadContactsPermission(this)
        )
        lifecycleScope.launch {
            viewModel.updateDeviceStatus(DeviceStatusHelper.read(this@MainActivity))
        }
    }

    override fun onStop() {
        appContainer.widgetHostManager.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        appContainer.widgetHostManager.clearHostViews()
        appContainer.widgetHostManager.clearPreviewCache()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            outState.putInt(KEY_PENDING_WIDGET_ID, pendingWidgetId)
            pendingWidgetProvider?.let {
                outState.putParcelable(KEY_PENDING_PROVIDER, it)
            }
            pendingPlacement?.let { p ->
                outState.putLong(KEY_PENDING_PAGE_ID, p.pageId)
                outState.putInt(KEY_PENDING_CELL, p.cellIndex)
                outState.putInt(KEY_PENDING_SPAN_X, p.spanX)
                outState.putInt(KEY_PENDING_SPAN_Y, p.spanY)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult compatibility")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_APPWIDGET) {
            val returnedId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            val placement = pendingPlacement
            if (resultCode == Activity.RESULT_OK &&
                returnedId != AppWidgetManager.INVALID_APPWIDGET_ID &&
                placement != null
            ) {
                viewModel.insertBoundWidget(returnedId, placement)
                clearPendingWidgetState()
            } else {
                cancelPendingWidget()
            }
        }
    }

    private fun promptHiddenAppsUnlock(onResult: (Boolean) -> Unit) {
        BiometricHelper.authenticate(
            activity = this,
            title = getString(R.string.hidden_apps_unlock_title),
            subtitle = getString(R.string.hidden_apps_unlock_subtitle),
            onSuccess = { onResult(true) },
            onUnavailable = {
                Toast.makeText(
                    this,
                    getString(R.string.biometric_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
                // Allow access when no device lock/biometric is enrolled
                onResult(true)
            },
            onError = { message ->
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                onResult(false)
            }
        )
    }

    private fun beginWidgetPlacement(selection: PendingWidgetSelection) {
        val provider = ComponentName(selection.providerPackage, selection.providerClass)
        lifecycleScope.launch {
            val placement = viewModel.findWidgetPlacement(
                spanX = selection.spanX,
                spanY = selection.spanY,
                preferredPageId = selection.preferredPageId,
                preferredCellIndex = selection.preferredCellIndex
            )
            val widgetId = appContainer.widgetHostManager.allocateAppWidgetId()
            pendingWidgetId = widgetId
            pendingWidgetProvider = provider
            pendingPlacement = placement

            val bound = appContainer.widgetHostManager.bindAppWidgetIdIfAllowed(widgetId, provider)
            if (bound) {
                proceedToConfigureOrInsert(widgetId, placement)
            } else {
                val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                }
                runCatching {
                    bindWidgetLauncher.launch(bindIntent)
                }.onFailure {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.widget_bind_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                    cancelPendingWidget()
                }
            }
        }
    }

    private fun proceedToConfigureOrInsert(widgetId: Int, placement: WidgetPlacement) {
        val info = appContainer.widgetHostManager.getAppWidgetInfo(widgetId)
        if (info?.configure != null) {
            runCatching {
                appContainer.widgetHostManager.appWidgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    widgetId,
                    0,
                    REQUEST_CONFIGURE_APPWIDGET,
                    null
                )
            }.onFailure {
                Toast.makeText(
                    this,
                    getString(R.string.widget_bind_failed),
                    Toast.LENGTH_SHORT
                ).show()
                cancelPendingWidget()
            }
        } else {
            viewModel.insertBoundWidget(widgetId, placement)
            clearPendingWidgetState()
        }
    }

    private fun cancelPendingWidget() {
        val id = pendingWidgetId
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appContainer.widgetHostManager.deleteAppWidgetId(id)
        }
        clearPendingWidgetState()
    }

    private fun clearPendingWidgetState() {
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
        pendingPlacement = null
    }

    @Suppress("DEPRECATION")
    private fun restorePendingWidgetState(savedInstanceState: Bundle?) {
        savedInstanceState ?: return
        val savedId = savedInstanceState.getInt(KEY_PENDING_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            pendingWidgetId = savedId
            pendingWidgetProvider = savedInstanceState.getParcelable(KEY_PENDING_PROVIDER)
            val pageId = savedInstanceState.getLong(KEY_PENDING_PAGE_ID, -1L)
            if (pageId >= 0L) {
                pendingPlacement = WidgetPlacement(
                    pageId = pageId,
                    cellIndex = savedInstanceState.getInt(KEY_PENDING_CELL, 0),
                    spanX = savedInstanceState.getInt(KEY_PENDING_SPAN_X, 1),
                    spanY = savedInstanceState.getInt(KEY_PENDING_SPAN_Y, 1)
                )
            }
        }
    }

    companion object {
        private const val DEFAULT_BACKUP_FILENAME = "slate-launcher-backup.json"
        private const val REQUEST_CONFIGURE_APPWIDGET = 10042
        private const val KEY_PENDING_WIDGET_ID = "pending_widget_id"
        private const val KEY_PENDING_PROVIDER = "pending_widget_provider"
        private const val KEY_PENDING_PAGE_ID = "pending_widget_page_id"
        private const val KEY_PENDING_CELL = "pending_widget_cell"
        private const val KEY_PENDING_SPAN_X = "pending_widget_span_x"
        private const val KEY_PENDING_SPAN_Y = "pending_widget_span_y"
    }
}
