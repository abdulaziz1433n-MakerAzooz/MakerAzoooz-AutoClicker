package com.makerazoooz.autoclicker.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makerazoooz.autoclicker.data.model.ThemeMode
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.permissions.PermissionHelper
import com.makerazoooz.autoclicker.ui.navigation.AppDestination
import com.makerazoooz.autoclicker.ui.screens.customize.CustomizeScreen
import com.makerazoooz.autoclicker.ui.screens.home.HomeScreen
import com.makerazoooz.autoclicker.ui.screens.script.ScriptScreen
import com.makerazoooz.autoclicker.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakerAzooozRoot(viewModel: MainViewModel) {
    val overlayState by viewModel.overlayState.collectAsStateWithLifecycle()
    val circleStyle by viewModel.circleStyle.collectAsStateWithLifecycle()
    val squareStyle by viewModel.squareStyle.collectAsStateWithLifecycle()
    val timerConfig by viewModel.timerConfig.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val runningStepId by viewModel.runningScriptStepId.collectAsStateWithLifecycle()
    val scriptLog by viewModel.scriptLog.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    // Refresh permission statuses whenever the user returns from system Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Official runtime notification permission launcher (Android 13+)
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "تم تفعيل صلاحية الإشعارات بنجاح" else "تم رفض إذن الإشعارات. يمكنك تفعيله لاحقًا من الإعدادات.",
            )
        }
    }

    // Collect ViewModel snackbar messages
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isCurrentlyDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = when (currentDestination) {
                                AppDestination.HOME -> "الرئيسية"
                                AppDestination.SCRIPT -> "محرر الأوامر • Script"
                                AppDestination.CUSTOMIZE -> "التخصيص • Customize"
                                AppDestination.SETTINGS -> "الإعدادات • Settings"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val nextMode = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
                            viewModel.updateThemeMode(nextMode)
                        },
                    ) {
                        Icon(
                            imageVector = if (isCurrentlyDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تبديل الوضع الداكن والفاتح",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
            ) {
                AppDestination.entries.forEach { destination ->
                    val selected = currentDestination == destination
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentDestination = destination },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.labelAr,
                            )
                        },
                        label = {
                            Text(
                                text = destination.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = fadeIn(tween(220)) + slideInHorizontally(tween(240)) { width ->
                        if (forward) width / 8 else -width / 8
                    }
                    val exit = fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { width ->
                        if (forward) -width / 8 else width / 8
                    }
                    enter togetherWith exit
                },
                label = "screenTransition",
            ) { destination ->
                when (destination) {
                    AppDestination.HOME -> HomeScreen(
                        overlayState = overlayState,
                        timerConfig = timerConfig,
                        timerState = timerState,
                        settings = settings,
                        permissions = permissions,
                        savedScriptsCount = scripts.size,
                        enabledScriptsCount = scripts.count { it.enabled },
                        onGrantOverlayPermission = { viewModel.openOverlayPermissionSettings() },
                        onToggleCircle = { enabled ->
                            if (enabled && PermissionHelper.needsNotificationPermissionRequest(context)) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.toggleCircleOverlay(enabled)
                        },
                        onToggleSquare = { enabled ->
                            if (enabled && PermissionHelper.needsNotificationPermissionRequest(context)) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.toggleSquareOverlay(enabled)
                        },
                        onToggleBoth = { enabled ->
                            if (enabled && PermissionHelper.needsNotificationPermissionRequest(context)) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.toggleBothOverlays(enabled)
                        },
                        onToggleMiniPanel = { viewModel.toggleMiniControlPanel() },
                        onToggleLockPositions = {
                            viewModel.updateSettings(
                                settings.copy(lockWidgetPositions = !settings.lockWidgetPositions),
                            )
                        },
                        onUpdateTimerConfig = viewModel::updateTimerConfig,
                        onToggleTimerStartPause = viewModel::toggleTimerStartPause,
                        onResetTimer = viewModel::resetTimer,
                        onNavigateToCustomize = { currentDestination = AppDestination.CUSTOMIZE },
                        onNavigateToScript = { currentDestination = AppDestination.SCRIPT },
                    )

                    AppDestination.SCRIPT -> ScriptScreen(
                        scripts = scripts,
                        runningStepId = runningStepId,
                        scriptLog = scriptLog,
                        onAddStep = viewModel::addScriptStep,
                        onUpdateStep = viewModel::updateScriptStep,
                        onDeleteStep = viewModel::deleteScriptStep,
                        onDuplicateStep = viewModel::duplicateScriptStep,
                        onToggleEnabled = viewModel::toggleScriptStepEnabled,
                        onMoveStep = viewModel::moveScriptStep,
                        onRunPreview = viewModel::runScriptPreview,
                        onStopPreview = viewModel::stopScriptPreview,
                        onRestoreDefaults = viewModel::restoreDefaultScripts,
                        onExportJson = viewModel::exportScriptsJson,
                        onCopyJson = viewModel::copyScriptsJsonToClipboard,
                        onImportJson = viewModel::importScriptsJson,
                    )

                    AppDestination.CUSTOMIZE -> CustomizeScreen(
                        circleStyle = circleStyle,
                        squareStyle = squareStyle,
                        overlayState = overlayState,
                        onUpdateStyle = viewModel::updateWidgetStyle,
                        onResetStyle = viewModel::resetWidgetStyle,
                        onPreviewPulse = viewModel::previewPulse,
                        onToggleOverlay = { type, enabled ->
                            if (type == WidgetType.CIRCLE) {
                                viewModel.toggleCircleOverlay(enabled)
                            } else {
                                viewModel.toggleSquareOverlay(enabled)
                            }
                        },
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        onRequestOverlayPermission = { viewModel.openOverlayPermissionSettings() },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onUpdateSettings = viewModel::updateSettings,
                        onResetPositions = viewModel::resetPositions,
                        onResetAllSettings = viewModel::resetAllSettings,
                    )
                }
            }
        }
    }
}
