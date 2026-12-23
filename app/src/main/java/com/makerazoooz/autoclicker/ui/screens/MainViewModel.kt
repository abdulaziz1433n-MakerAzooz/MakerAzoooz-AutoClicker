package com.makerazoooz.autoclicker.ui.screens

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.makerazoooz.autoclicker.data.model.AppSettings
import com.makerazoooz.autoclicker.data.model.OverlayUiState
import com.makerazoooz.autoclicker.data.model.ScriptStep
import com.makerazoooz.autoclicker.data.model.ScriptStepType
import com.makerazoooz.autoclicker.data.model.ThemeMode
import com.makerazoooz.autoclicker.data.model.TimerConfig
import com.makerazoooz.autoclicker.data.model.TimerState
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.data.script.ScriptSerializer
import com.makerazoooz.autoclicker.overlay.OverlayController
import com.makerazoooz.autoclicker.permissions.PermissionHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val notificationGranted: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context get() = getApplication<Application>().applicationContext
    private val repository = OverlayController.getRepository(appContext)

    val overlayState: StateFlow<OverlayUiState> = OverlayController.overlayState
    val circleStyle: StateFlow<WidgetStyle> = OverlayController.circleStyle
    val squareStyle: StateFlow<WidgetStyle> = OverlayController.squareStyle
    val timerConfig: StateFlow<TimerConfig> = OverlayController.timerConfig
    val timerState: StateFlow<TimerState> = OverlayController.timerState
    val settings: StateFlow<AppSettings> = OverlayController.settings

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _scripts = MutableStateFlow(repository.loadScripts())
    val scripts: StateFlow<List<ScriptStep>> = _scripts.asStateFlow()

    private val _runningScriptStepId = MutableStateFlow<String?>(null)
    val runningScriptStepId: StateFlow<String?> = _runningScriptStepId.asStateFlow()

    private val _scriptLog = MutableStateFlow<List<String>>(emptyList())
    val scriptLog: StateFlow<List<String>> = _scriptLog.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var scriptRunnerJob: Job? = null

    init {
        viewModelScope.launch {
            overlayState.collect { state ->
                state.errorMessage?.let { msg ->
                    _snackbarEvents.tryEmit(msg)
                    OverlayController.clearMessages()
                }
                state.lastBannerMessage?.let { msg ->
                    _snackbarEvents.tryEmit(msg)
                    OverlayController.clearMessages()
                }
            }
        }
    }

    fun refreshPermissions() {
        _permissions.value = readPermissions()
    }

    private fun readPermissions(): PermissionStatus {
        return PermissionStatus(
            overlayGranted = PermissionHelper.hasOverlayPermission(appContext),
            notificationGranted = PermissionHelper.hasNotificationPermission(appContext),
        )
    }

    fun openOverlayPermissionSettings() {
        val opened = PermissionHelper.openOverlayPermissionSettings(appContext)
        if (!opened) {
            _snackbarEvents.tryEmit("تعذّر فتح إعدادات الصلاحيات على هذا الجهاز.")
        }
    }

    fun toggleCircleOverlay(enabled: Boolean) {
        refreshPermissions()
        val ok = OverlayController.setCircleVisible(appContext, enabled)
        if (ok) {
            _snackbarEvents.tryEmit(if (enabled) "تم إظهار الدائرة العائمة" else "تم إخفاء الدائرة العائمة")
        }
    }

    fun toggleSquareOverlay(enabled: Boolean) {
        refreshPermissions()
        val ok = OverlayController.setSquareVisible(appContext, enabled)
        if (ok) {
            _snackbarEvents.tryEmit(if (enabled) "تم إظهار المربع العائم" else "تم إخفاء المربع العائم")
        }
    }

    fun toggleBothOverlays(enabled: Boolean) {
        refreshPermissions()
        val ok = OverlayController.setBothVisible(appContext, enabled)
        if (ok) {
            _snackbarEvents.tryEmit(if (enabled) "تم إظهار جميع الأدوات العائمة" else "تم إخفاء جميع الأدوات العائمة")
        }
    }

    fun toggleMiniControlPanel() {
        if (!overlayState.value.anyWidgetVisible) {
            _snackbarEvents.tryEmit("أظهر الدائرة أو المربع العائم أولاً لفتح لوحة التحكم.")
            return
        }
        OverlayController.toggleControlPanel()
    }

    // Timer
    fun updateTimerConfig(config: TimerConfig) {
        OverlayController.updateTimerConfig(config)
    }

    fun toggleTimerStartPause() {
        OverlayController.toggleTimerStartPause()
    }

    fun resetTimer() {
        OverlayController.resetTimer()
    }

    // Customize
    fun updateWidgetStyle(style: WidgetStyle) {
        OverlayController.updateWidgetStyle(style)
    }

    fun resetWidgetStyle(type: WidgetType) {
        OverlayController.resetWidgetStyle(type)
        _snackbarEvents.tryEmit("تمت استعادة الإعدادات الافتراضية للأداة")
    }

    fun previewPulse(type: WidgetType) {
        OverlayController.triggerVisualHighlight(type, durationMs = 800L)
    }

    // Settings
    fun updateThemeMode(mode: ThemeMode) {
        OverlayController.updateSettings(settings.value.copy(themeMode = mode))
    }

    fun updateSettings(newSettings: AppSettings) {
        OverlayController.updateSettings(newSettings)
    }

    fun resetPositions() {
        OverlayController.resetWidgetPositions(appContext)
        _snackbarEvents.tryEmit("تمت إعادة مواضع الأدوات إلى الوضع الافتراضي")
    }

    fun resetAllSettings() {
        stopScriptPreview()
        OverlayController.resetAll(appContext)
        val defaults = ScriptSerializer.defaultSteps()
        _scripts.value = defaults
        repository.saveScripts(defaults)
        _scriptLog.value = emptyList()
        _snackbarEvents.tryEmit("تمت إعادة ضبط جميع إعدادات التطبيق")
    }

    // Scripts CRUD + Organize
    fun addScriptStep(title: String, type: ScriptStepType, durationMs: Long, note: String) {
        val cleanTitle = title.trim().ifBlank { type.labelAr }
        val step = ScriptStep(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            type = type,
            durationMs = durationMs.coerceIn(0L, 86_400_000L),
            note = note.trim(),
            enabled = true,
        )
        persistScripts(_scripts.value + step)
        _snackbarEvents.tryEmit("تمت إضافة الأمر: $cleanTitle")
    }

    fun updateScriptStep(updated: ScriptStep) {
        val list = _scripts.value.map { if (it.id == updated.id) updated else it }
        persistScripts(list)
        _snackbarEvents.tryEmit("تم حفظ تعديلات الأمر")
    }

    fun deleteScriptStep(stepId: String) {
        if (_runningScriptStepId.value == stepId) {
            stopScriptPreview()
        }
        persistScripts(_scripts.value.filterNot { it.id == stepId })
        _snackbarEvents.tryEmit("تم حذف الأمر")
    }

    fun duplicateScriptStep(step: ScriptStep) {
        val idx = _scripts.value.indexOfFirst { it.id == step.id }
        val copy = step.copy(
            id = UUID.randomUUID().toString(),
            title = "${step.title} (نسخة)",
        )
        val mutable = _scripts.value.toMutableList()
        if (idx >= 0) mutable.add(idx + 1, copy) else mutable.add(copy)
        persistScripts(mutable)
        _snackbarEvents.tryEmit("تم نسخ الأمر")
    }

    fun toggleScriptStepEnabled(stepId: String, enabled: Boolean) {
        val list = _scripts.value.map {
            if (it.id == stepId) it.copy(enabled = enabled) else it
        }
        persistScripts(list)
    }

    fun moveScriptStep(index: Int, moveUp: Boolean) {
        val list = _scripts.value.toMutableList()
        val target = if (moveUp) index - 1 else index + 1
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        persistScripts(list)
    }

    fun restoreDefaultScripts() {
        stopScriptPreview()
        persistScripts(ScriptSerializer.defaultSteps())
        _snackbarEvents.tryEmit("تمت استعادة قالب الأوامر الافتراضي")
    }

    fun exportScriptsJson(): String = ScriptSerializer.toJson(_scripts.value)

    fun copyScriptsJsonToClipboard() {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MakerAzoooz Script", exportScriptsJson()))
        _snackbarEvents.tryEmit("تم نسخ الأوامر بصيغة JSON")
    }

    fun importScriptsJson(rawJson: String): Boolean {
        val result = ScriptSerializer.fromJson(rawJson)
        return result.fold(
            onSuccess = { loaded ->
                if (loaded.isEmpty()) {
                    _snackbarEvents.tryEmit("لا توجد أوامر صالحة داخل النص المُدخل")
                    false
                } else {
                    stopScriptPreview()
                    persistScripts(loaded)
                    _snackbarEvents.tryEmit("تم استيراد ${loaded.size} أوامر بنجاح")
                    true
                }
            },
            onFailure = { ex ->
                _snackbarEvents.tryEmit("فشل الاستيراد: ${ex.localizedMessage ?: "تنسيق JSON غير صالح"}")
                false
            },
        )
    }

    /**
     * Strictly in-app / visual-only preview runner.
     * Highlights the overlay markers, starts the app timer, and appends log lines.
     * Never sends touches or clicks to other apps.
     */
    fun runScriptPreview() {
        val enabledSteps = _scripts.value.filter { it.enabled }
        if (enabledSteps.isEmpty()) {
            _snackbarEvents.tryEmit("لا توجد أوامر مفعّلة لتشغيل المعاينة")
            return
        }

        scriptRunnerJob?.cancel()
        _scriptLog.value = listOf("بدأ تشغيل المعاينة المرئية (${enabledSteps.size} خطوات)")
        scriptRunnerJob = viewModelScope.launch {
            enabledSteps.forEachIndexed { idx, step ->
                _runningScriptStepId.value = step.id
                OverlayController.setActiveScriptLabel(step.title)
                appendLog("${idx + 1}. ${step.title} (${step.type.labelAr})")

                when (step.type) {
                    ScriptStepType.HIGHLIGHT_CIRCLE -> {
                        OverlayController.triggerVisualHighlight(WidgetType.CIRCLE, step.durationMs.coerceIn(300L, 3500L))
                    }
                    ScriptStepType.HIGHLIGHT_SQUARE -> {
                        OverlayController.triggerVisualHighlight(WidgetType.SQUARE, step.durationMs.coerceIn(300L, 3500L))
                    }
                    ScriptStepType.PULSE_BOTH -> {
                        OverlayController.triggerPulseBoth(step.durationMs.coerceIn(400L, 3500L))
                    }
                    ScriptStepType.START_TIMER -> {
                        OverlayController.startTimer()
                    }
                    ScriptStepType.NOTE -> {
                        if (step.note.isNotBlank()) appendLog("   ↳ ${step.note}")
                    }
                    ScriptStepType.DELAY -> Unit
                }

                delay(step.durationMs.coerceIn(250L, 10_000L))
            }

            appendLog("اكتملت المعاينة المرئية بنجاح ✓")
            _runningScriptStepId.value = null
            OverlayController.setActiveScriptLabel(null)
            _snackbarEvents.tryEmit("اكتملت معاينة السكربت")
        }
    }

    fun stopScriptPreview() {
        scriptRunnerJob?.cancel()
        scriptRunnerJob = null
        if (_runningScriptStepId.value != null) {
            appendLog("تم إيقاف المعاينة يدويًا")
        }
        _runningScriptStepId.value = null
        OverlayController.setActiveScriptLabel(null)
    }

    private fun appendLog(entry: String) {
        _scriptLog.value = (_scriptLog.value + entry).takeLast(12)
    }

    private fun persistScripts(steps: List<ScriptStep>) {
        _scripts.value = steps
        repository.saveScripts(steps)
    }

    override fun onCleared() {
        scriptRunnerJob?.cancel()
        super.onCleared()
    }
}
