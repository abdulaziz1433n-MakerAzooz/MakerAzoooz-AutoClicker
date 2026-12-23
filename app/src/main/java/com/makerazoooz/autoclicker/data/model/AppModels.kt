package com.makerazoooz.autoclicker.data.model

import androidx.compose.runtime.Immutable

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي (حسب النظام)"),
    DARK("الوضع الداكن"),
    LIGHT("الوضع الفاتح"),
}

enum class WidgetType(val labelAr: String) {
    CIRCLE("الدائرة العائمة"),
    SQUARE("المربع العائم"),
}

enum class TimerMode(val labelAr: String) {
    COUNTDOWN("عدّ تنازلي"),
    STOPWATCH("ساعة إيقاف"),
}

enum class TimerStatus(val labelAr: String) {
    IDLE("جاهز"),
    RUNNING("قيد التشغيل"),
    PAUSED("متوقف مؤقتًا"),
    FINISHED("اكتمل"),
}

@Immutable
data class WidgetPosition(
    val x: Int = 80,
    val y: Int = 260,
)

@Immutable
data class WidgetStyle(
    val type: WidgetType,
    val sizeDp: Float = 68f,
    val fillColorHex: Long = if (type == WidgetType.CIRCLE) 0xFF0E7490 else 0xFF1D4ED8,
    val borderColorHex: Long = if (type == WidgetType.CIRCLE) 0xFF22D3EE else 0xFF67E8F9,
    val alpha: Float = 0.88f,
    val borderWidthDp: Float = 3f,
    val cornerRadiusDp: Float = if (type == WidgetType.CIRCLE) 100f else 18f,
    val showCrosshair: Boolean = true,
    val showGlow: Boolean = true,
    val showLabel: Boolean = true,
    val labelText: String = if (type == WidgetType.CIRCLE) "1" else "2",
) {
    companion object {
        val defaultCircle = WidgetStyle(
            type = WidgetType.CIRCLE,
            sizeDp = 68f,
            fillColorHex = 0xFF0A2A4A,
            borderColorHex = 0xFF22D3EE,
            alpha = 0.90f,
            borderWidthDp = 3f,
            cornerRadiusDp = 100f,
            showCrosshair = true,
            showGlow = true,
            showLabel = true,
            labelText = "1",
        )

        val defaultSquare = WidgetStyle(
            type = WidgetType.SQUARE,
            sizeDp = 68f,
            fillColorHex = 0xFF0F2347,
            borderColorHex = 0xFF3B82F6,
            alpha = 0.88f,
            borderWidthDp = 3f,
            cornerRadiusDp = 18f,
            showCrosshair = true,
            showGlow = true,
            showLabel = true,
            labelText = "2",
        )
    }
}

@Immutable
data class TimerConfig(
    val hours: Int = 0,
    val minutes: Int = 0,
    val seconds: Int = 10,
    val millis: Int = 0,
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val showMilliseconds: Boolean = true,
    val repeatEnabled: Boolean = false,
) {
    val totalMillis: Long
        get() = ((hours.coerceIn(0, 99) * 3600L) +
            (minutes.coerceIn(0, 59) * 60L) +
            seconds.coerceIn(0, 59)) * 1000L +
            millis.coerceIn(0, 999)
}

@Immutable
data class TimerState(
    val status: TimerStatus = TimerStatus.IDLE,
    val displayMillis: Long = 10_000L,
    val targetMillis: Long = 10_000L,
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val cyclesCompleted: Int = 0,
)

enum class ScriptStepType(val labelAr: String, val descriptionAr: String) {
    DELAY("انتظار زمني", "إيقاف مؤقت بين الأوامر داخل المعاينة"),
    HIGHLIGHT_CIRCLE("إبراز الدائرة", "إصدار وميض مرئي على الدائرة العائمة"),
    HIGHLIGHT_SQUARE("إبراز المربع", "إصدار وميض مرئي على المربع العائم"),
    START_TIMER("تشغيل المؤقت", "بدء المؤقت المخصص داخل التطبيق"),
    NOTE("ملاحظة نصية", "عرض رسالة إرشادية في سجل التنفيذ"),
    PULSE_BOTH("نبض الأداتين", "تأثير بصري متزامن للدائرة والمربع"),
}

@Immutable
data class ScriptStep(
    val id: String,
    val title: String,
    val type: ScriptStepType,
    val durationMs: Long = 1000L,
    val note: String = "",
    val enabled: Boolean = true,
)

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val snapToEdge: Boolean = true,
    val lockWidgetPositions: Boolean = false,
    val hapticFeedback: Boolean = true,
    val autoOpenPanelOnStart: Boolean = false,
    val powerSavingUpdates: Boolean = true,
)

@Immutable
data class OverlayUiState(
    val isCircleVisible: Boolean = false,
    val isSquareVisible: Boolean = false,
    val isControlPanelVisible: Boolean = false,
    val isServiceRunning: Boolean = false,
    val circlePosition: WidgetPosition = WidgetPosition(x = 80, y = 260),
    val squarePosition: WidgetPosition = WidgetPosition(x = 80, y = 420),
    val activeHighlightTarget: WidgetType? = null,
    val lastBannerMessage: String? = null,
    val errorMessage: String? = null,
    val activeScriptLabel: String? = null,
) {
    val anyWidgetVisible: Boolean
        get() = isCircleVisible || isSquareVisible
}
