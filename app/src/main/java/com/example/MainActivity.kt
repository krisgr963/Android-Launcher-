package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.AppContainer
import com.example.model.PendingWidgetSelection
import com.example.model.WidgetPlacement
import com.example.ui.LauncherScreen
import com.example.ui.theme.SlateLauncherTheme
import com.example.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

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
            val isDark = uiState.settings.darkMode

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

            SlateLauncherTheme(darkTheme = isDark) {
                LauncherScreen(
                    uiState = uiState,
                    icons = icons,
                    widgetHostManager = appContainer.widgetHostManager,
                    onRequestPlaceWidget = ::beginWidgetPlacement,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appContainer.widgetHostManager.startListening()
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
                // If configure activity cannot be launched, still complete safely or cancel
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
        private const val REQUEST_CONFIGURE_APPWIDGET = 10042
        private const val KEY_PENDING_WIDGET_ID = "pending_widget_id"
        private const val KEY_PENDING_PROVIDER = "pending_widget_provider"
        private const val KEY_PENDING_PAGE_ID = "pending_widget_page_id"
        private const val KEY_PENDING_CELL = "pending_widget_cell"
        private const val KEY_PENDING_SPAN_X = "pending_widget_span_x"
        private const val KEY_PENDING_SPAN_Y = "pending_widget_span_y"
    }
}
