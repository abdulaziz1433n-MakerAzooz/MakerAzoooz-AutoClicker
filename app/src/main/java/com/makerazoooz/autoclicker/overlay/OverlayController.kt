package com.makerazoooz.autoclicker.overlay

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.makerazoooz.autoclicker.data.model.AppSettings
import com.makerazoooz.autoclicker.data.model.OverlayUiState
import com.makerazoooz.autoclicker.data.model.TimerConfig
import com.makerazoooz.autoclicker.data.model.TimerState
import com.makerazoooz.autoclicker.data.model.WidgetPosition
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.data.preferences.AppPreferencesRepository
import com.makerazoooz.autoclicker.permissions.PermissionHelper
import com.makerazoooz.autoclicker.timer.PrecisionTimerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Process-wide coordinator between Compose UI, persistence, the shared timer engine,
 * and [FloatingOverlayService]. Guarantees a single source of truth without duplicate timers.
 */
object OverlayController {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var repository: AppPreferencesRepository? = null

    private val _overlayState = MutableStateFlow(OverlayUiState())
    val overlayState: StateFlow<OverlayUiState> = _overlayState.asStateFlow()

    private val _circleStyle = MutableStateFlow(WidgetStyle.defaultCircle)
    val circleStyle: StateFlow<WidgetStyle> = _circleStyle.asStateFlow()

    private val _squareStyle = MutableStateFlow(WidgetStyle.defaultSquare)
    val squareStyle: StateFlow<WidgetStyle> = _squareStyle.asStateFlow()

    private val _timerConfig = MutableStateFlow(TimerConfig())
    val timerConfig: StateFlow<TimerConfig> = _timerConfig.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val timerEngine = PrecisionTimerEngine(
        scope = appScope,
        onCycleFinished = {
            _overlayState.update { it.copy(lastBannerMessage = "انتهت دورة المؤقت المخصص") }
        },
    )

    val timerState: StateFlow<TimerState> = timerEngine.state

    fun init(context: Context) {
        if (repository != null) return
        val repo = AppPreferencesRepository(context.applicationContext)
        repository = repo

        val circle = repo.loadWidgetStyle(WidgetType.CIRCLE)
        val square = repo.loadWidgetStyle(WidgetType.SQUARE)
        val timer = repo.loadTimerConfig()
        val loadedSettings = repo.loadSettings()
        val circlePos = repo.loadWidgetPosition(WidgetType.CIRCLE)
        val squarePos = repo.loadWidgetPosition(WidgetType.SQUARE)

        _circleStyle.value = circle
        _squareStyle.value = square
        _timerConfig.value = timer
        _settings.value = loadedSettings
        _overlayState.update {
            it.copy(
                circlePosition = circlePos,
                squarePosition = squarePos,
            )
        }
        timerEngine.updateConfig(timer, loadedSettings.powerSavingUpdates)
    }

    fun getRepository(context: Context): AppPreferencesRepository {
        init(context)
        return repository!!
    }

    fun updateWidgetStyle(style: WidgetStyle) {
        if (style.type == WidgetType.CIRCLE) {
            _circleStyle.value = style
        } else {
            _squareStyle.value = style
        }
        repository?.saveWidgetStyle(style)
    }

    fun resetWidgetStyle(type: WidgetType) {
        val defaults = if (type == WidgetType.CIRCLE) {
            WidgetStyle.defaultCircle
        } else {
            WidgetStyle.defaultSquare
        }
        updateWidgetStyle(defaults)
    }

    fun updateWidgetPosition(type: WidgetType, position: WidgetPosition, persist: Boolean = true) {
        _overlayState.update { state ->
            when (type) {
                WidgetType.CIRCLE -> state.copy(circlePosition = position)
                WidgetType.SQUARE -> state.copy(squarePosition = position)
            }
        }
        if (persist) {
            repository?.saveWidgetPosition(type, position)
        }
    }

    fun resetWidgetPositions(context: Context) {
        val repo = getRepository(context)
        repo.resetPositions()
        val defaultCircle = repo.loadWidgetPosition(WidgetType.CIRCLE)
        val defaultSquare = repo.loadWidgetPosition(WidgetType.SQUARE)
        _overlayState.update {
            it.copy(
                circlePosition = defaultCircle,
                squarePosition = defaultSquare,
            )
        }
    }

    fun updateTimerConfig(config: TimerConfig) {
        _timerConfig.value = config
        repository?.saveTimerConfig(config)
        timerEngine.updateConfig(config, _settings.value.powerSavingUpdates)
    }

    fun toggleTimerStartPause() = timerEngine.toggleStartPause()
    fun startTimer() = timerEngine.start()
    fun pauseTimer() = timerEngine.pause()
    fun resetTimer() = timerEngine.reset()

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        repository?.saveSettings(newSettings)
        timerEngine.setPowerSaving(newSettings.powerSavingUpdates)
    }

    fun setControlPanelVisible(visible: Boolean) {
        _overlayState.update { it.copy(isControlPanelVisible = visible) }
    }

    fun toggleControlPanel() {
        _overlayState.update { it.copy(isControlPanelVisible = !it.isControlPanelVisible) }
    }

    fun setCircleVisible(context: Context, visible: Boolean): Boolean {
        return updateVisibility(
            context = context,
            circleVisible = visible,
            squareVisible = _overlayState.value.isSquareVisible,
        )
    }

    fun setSquareVisible(context: Context, visible: Boolean): Boolean {
        return updateVisibility(
            context = context,
            circleVisible = _overlayState.value.isCircleVisible,
            squareVisible = visible,
        )
    }

    fun setBothVisible(context: Context, visible: Boolean): Boolean {
        return updateVisibility(
            context = context,
            circleVisible = visible,
            squareVisible = visible,
        )
    }

    private fun updateVisibility(
        context: Context,
        circleVisible: Boolean,
        squareVisible: Boolean,
    ): Boolean {
        init(context)
        val wantsAny = circleVisible || squareVisible
        if (wantsAny && !PermissionHelper.hasOverlayPermission(context)) {
            _overlayState.update {
                it.copy(
                    errorMessage = "يرجى منح صلاحية الظهور فوق التطبيقات أولاً لعرض الأدوات العائمة.",
                )
            }
            return false
        }

        val wasAnyVisible = _overlayState.value.anyWidgetVisible
        val shouldOpenPanel = wantsAny && !wasAnyVisible && _settings.value.autoOpenPanelOnStart

        _overlayState.update {
            it.copy(
                isCircleVisible = circleVisible,
                isSquareVisible = squareVisible,
                isControlPanelVisible = if (!wantsAny) false else (it.isControlPanelVisible || shouldOpenPanel),
                errorMessage = null,
            )
        }

        if (wantsAny) {
            return startOverlayServiceSafe(context)
        } else {
            stopOverlayServiceSafe(context)
            return true
        }
    }

    fun hideAllInternal() {
        _overlayState.update {
            it.copy(
                isCircleVisible = false,
                isSquareVisible = false,
                isControlPanelVisible = false,
                isServiceRunning = false,
                activeHighlightTarget = null,
                activeScriptLabel = null,
            )
        }
    }

    fun markServiceRunning(running: Boolean) {
        _overlayState.update { it.copy(isServiceRunning = running) }
    }

    fun reportError(message: String?) {
        _overlayState.update { it.copy(errorMessage = message) }
    }

    fun clearMessages() {
        _overlayState.update { it.copy(errorMessage = null, lastBannerMessage = null) }
    }

    fun setActiveScriptLabel(label: String?) {
        _overlayState.update { it.copy(activeScriptLabel = label) }
    }

    fun triggerVisualHighlight(target: WidgetType?, durationMs: Long = 900L) {
        appScope.launch {
            _overlayState.update { it.copy(activeHighlightTarget = target) }
            if (target != null) {
                delay(durationMs.coerceIn(250L, 4000L))
                _overlayState.update { state ->
                    if (state.activeHighlightTarget == target) state.copy(activeHighlightTarget = null) else state
                }
            }
        }
    }

    fun triggerPulseBoth(durationMs: Long = 1000L) {
        appScope.launch {
            _overlayState.update { it.copy(activeHighlightTarget = WidgetType.CIRCLE) }
            delay(durationMs / 2)
            _overlayState.update { it.copy(activeHighlightTarget = WidgetType.SQUARE) }
            delay(durationMs / 2)
            _overlayState.update { it.copy(activeHighlightTarget = null) }
        }
    }

    fun resetAll(context: Context) {
        stopOverlayServiceSafe(context)
        hideAllInternal()
        timerEngine.reset()
        val repo = getRepository(context)
        repo.resetAll()
        _circleStyle.value = WidgetStyle.defaultCircle
        _squareStyle.value = WidgetStyle.defaultSquare
        _timerConfig.value = TimerConfig()
        _settings.value = AppSettings()
        timerEngine.updateConfig(TimerConfig(), true)
        _overlayState.update {
            it.copy(
                circlePosition = repo.loadWidgetPosition(WidgetType.CIRCLE),
                squarePosition = repo.loadWidgetPosition(WidgetType.SQUARE),
                errorMessage = null,
            )
        }
    }

    private fun startOverlayServiceSafe(context: Context): Boolean {
        val intent = Intent(context, FloatingOverlayService::class.java).apply {
            action = FloatingOverlayService.ACTION_SYNC
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (ex: Exception) {
            _overlayState.update {
                it.copy(
                    isCircleVisible = false,
                    isSquareVisible = false,
                    isControlPanelVisible = false,
                    isServiceRunning = false,
                    errorMessage = "تعذّر تشغيل خدمة الأدوات العائمة: ${ex.localizedMessage ?: "خطأ غير متوقع"}",
                )
            }
            false
        }
    }

    fun stopOverlayServiceSafe(context: Context) {
        try {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
        } catch (_: Exception) {
            // Safe ignore if service is already stopped
        }
        _overlayState.update { it.copy(isServiceRunning = false) }
    }
}
