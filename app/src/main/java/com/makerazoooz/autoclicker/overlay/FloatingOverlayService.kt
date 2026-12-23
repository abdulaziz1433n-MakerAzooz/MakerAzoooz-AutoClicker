package com.makerazoooz.autoclicker.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.makerazoooz.autoclicker.MainActivity
import com.makerazoooz.autoclicker.R
import com.makerazoooz.autoclicker.data.model.OverlayUiState
import com.makerazoooz.autoclicker.data.model.TimerState
import com.makerazoooz.autoclicker.data.model.TimerStatus
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.permissions.PermissionHelper
import com.makerazoooz.autoclicker.timer.TimerFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service hosting visual floating overlay widgets (Circle, Square, and Compact Panel).
 * Strict scope: purely visual UI controls — NO AccessibilityService and NO automated clicking.
 * Automatically stops itself when all widgets are hidden to conserve battery and memory.
 */
class FloatingOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var circleView: FloatingShapeView? = null
    private var circleParams: WindowManager.LayoutParams? = null

    private var squareView: FloatingShapeView? = null
    private var squareParams: WindowManager.LayoutParams? = null

    private var controlPanelRefs: ControlPanelRefs? = null
    private var controlPanelParams: WindowManager.LayoutParams? = null

    private var observersStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        OverlayController.init(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE_ALL) {
            OverlayController.hideAllInternal()
            removeAllViewsSafely()
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!PermissionHelper.hasOverlayPermission(this)) {
            OverlayController.hideAllInternal()
            OverlayController.reportError("تم سحب صلاحية الظهور فوق التطبيقات. يرجى إعادة تفعيلها.")
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            startInForegroundCompat(buildNotification(OverlayController.overlayState.value))
            OverlayController.markServiceRunning(true)
        } catch (ex: Exception) {
            OverlayController.hideAllInternal()
            OverlayController.reportError("تعذّر بدء خدمة الأدوات العائمة: ${ex.localizedMessage ?: "خطأ في النظام"}")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!observersStarted) {
            observersStarted = true
            observeStateStreams()
        }

        val currentState = OverlayController.overlayState.value
        syncWidgetsWithState(currentState)
        if (!currentState.anyWidgetVisible) {
            removeAllViewsSafely()
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    private fun observeStateStreams() {
        serviceScope.launch {
            OverlayController.overlayState.collectLatest { state ->
                if (!state.anyWidgetVisible) {
                    removeAllViewsSafely()
                    stopForegroundSafely()
                    stopSelf()
                    return@collectLatest
                }
                syncWidgetsWithState(state)
                updateNotification(state)
                refreshControlPanelAppearance()
            }
        }

        serviceScope.launch {
            OverlayController.circleStyle.collectLatest { style ->
                circleView?.widgetStyle = style
                circleView?.let { v ->
                    circleParams?.let { p -> safeUpdateLayout(v, p) }
                }
            }
        }

        serviceScope.launch {
            OverlayController.squareStyle.collectLatest { style ->
                squareView?.widgetStyle = style
                squareView?.let { v ->
                    squareParams?.let { p -> safeUpdateLayout(v, p) }
                }
            }
        }

        serviceScope.launch {
            OverlayController.timerState.collectLatest { timer ->
                // Only mutate panel TextViews when the panel is actually open on screen
                if (controlPanelRefs != null) {
                    updatePanelTimer(timer)
                }
            }
        }

        serviceScope.launch {
            OverlayController.settings.collectLatest {
                refreshControlPanelAppearance()
            }
        }
    }

    private fun syncWidgetsWithState(state: OverlayUiState) {
        if (!PermissionHelper.hasOverlayPermission(this)) {
            OverlayController.hideAllInternal()
            OverlayController.reportError("صلاحية الظهور فوق التطبيقات غير مفعلة.")
            removeAllViewsSafely()
            stopForegroundSafely()
            stopSelf()
            return
        }

        // Circle widget
        if (state.isCircleVisible) {
            if (circleView == null) {
                addCircleView(state)
            } else {
                circleParams?.let { params ->
                    if (params.x != state.circlePosition.x || params.y != state.circlePosition.y) {
                        params.x = state.circlePosition.x
                        params.y = state.circlePosition.y
                        circleView?.let { safeUpdateLayout(it, params) }
                    }
                }
            }
            circleView?.isHighlighted = state.activeHighlightTarget == WidgetType.CIRCLE
        } else {
            removeCircleView()
        }

        // Square widget
        if (state.isSquareVisible) {
            if (squareView == null) {
                addSquareView(state)
            } else {
                squareParams?.let { params ->
                    if (params.x != state.squarePosition.x || params.y != state.squarePosition.y) {
                        params.x = state.squarePosition.x
                        params.y = state.squarePosition.y
                        squareView?.let { safeUpdateLayout(it, params) }
                    }
                }
            }
            squareView?.isHighlighted = state.activeHighlightTarget == WidgetType.SQUARE
        } else {
            removeSquareView()
        }

        // Mini control panel
        if (state.isControlPanelVisible && state.anyWidgetVisible) {
            if (controlPanelRefs == null) {
                addControlPanel()
            }
            refreshControlPanelAppearance()
            updatePanelTimer(OverlayController.timerState.value)
        } else {
            removeControlPanel()
        }
    }

    private fun addCircleView(state: OverlayUiState) {
        val style = OverlayController.circleStyle.value
        val params = createOverlayParams(state.circlePosition.x, state.circlePosition.y)
        val view = FloatingShapeView(this, style)
        view.setOnTouchListener(
            OverlayTouchHandler(
                context = this,
                windowManager = windowManager,
                params = params,
                widgetType = WidgetType.CIRCLE,
                isLocked = { OverlayController.settings.value.lockWidgetPositions },
                isSnapToEdge = { OverlayController.settings.value.snapToEdge },
                isHapticEnabled = { OverlayController.settings.value.hapticFeedback },
                onTap = { OverlayController.toggleControlPanel() },
                onPositionCommitted = { pos ->
                    OverlayController.updateWidgetPosition(WidgetType.CIRCLE, pos, persist = true)
                },
            ),
        )
        if (safeAddView(view, params)) {
            circleView = view
            circleParams = params
        }
    }

    private fun addSquareView(state: OverlayUiState) {
        val style = OverlayController.squareStyle.value
        val params = createOverlayParams(state.squarePosition.x, state.squarePosition.y)
        val view = FloatingShapeView(this, style)
        view.setOnTouchListener(
            OverlayTouchHandler(
                context = this,
                windowManager = windowManager,
                params = params,
                widgetType = WidgetType.SQUARE,
                isLocked = { OverlayController.settings.value.lockWidgetPositions },
                isSnapToEdge = { OverlayController.settings.value.snapToEdge },
                isHapticEnabled = { OverlayController.settings.value.hapticFeedback },
                onTap = { OverlayController.toggleControlPanel() },
                onPositionCommitted = { pos ->
                    OverlayController.updateWidgetPosition(WidgetType.SQUARE, pos, persist = true)
                },
            ),
        )
        if (safeAddView(view, params)) {
            squareView = view
            squareParams = params
        }
    }

    private fun addControlPanel() {
        val refs = OverlayViewFactory.buildControlPanel(
            context = this,
            onClose = { OverlayController.setControlPanelVisible(false) },
            onPlayPause = { OverlayController.toggleTimerStartPause() },
            onResetTimer = { OverlayController.resetTimer() },
            onToggleCircle = {
                val visible = OverlayController.overlayState.value.isCircleVisible
                OverlayController.setCircleVisible(this, !visible)
            },
            onToggleSquare = {
                val visible = OverlayController.overlayState.value.isSquareVisible
                OverlayController.setSquareVisible(this, !visible)
            },
            onToggleLock = {
                val current = OverlayController.settings.value
                OverlayController.updateSettings(current.copy(lockWidgetPositions = !current.lockWidgetPositions))
            },
            onOpenApp = {
                OverlayController.setControlPanelVisible(false)
                val openIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                try {
                    startActivity(openIntent)
                } catch (_: Exception) {
                    // Safe fallback
                }
            },
            onHideAll = {
                OverlayController.hideAllInternal()
                removeAllViewsSafely()
                stopForegroundSafely()
                stopSelf()
            },
        )

        val metrics = resources.displayMetrics
        val panelWidth = dpToPx(this, 248f)
        val initialX = ((metrics.widthPixels - panelWidth) / 2).coerceAtLeast(16)
        val initialY = (metrics.heightPixels / 4).coerceAtLeast(120)
        val params = createOverlayParams(initialX, initialY)

        if (safeAddView(refs.root, params)) {
            controlPanelRefs = refs
            controlPanelParams = params
        }
    }

    private fun refreshControlPanelAppearance() {
        val refs = controlPanelRefs ?: return
        val state = OverlayController.overlayState.value
        val settings = OverlayController.settings.value

        OverlayViewFactory.stylePill(
            button = refs.circleToggleButton,
            label = if (state.isCircleVisible) "إخفاء الدائرة" else "إظهار الدائرة",
            bgHex = if (state.isCircleVisible) "#0E7490" else "#1C3357",
            textHex = if (state.isCircleVisible) "#E0F7FA" else "#9BB2CC",
        )
        OverlayViewFactory.stylePill(
            button = refs.squareToggleButton,
            label = if (state.isSquareVisible) "إخفاء المربع" else "إظهار المربع",
            bgHex = if (state.isSquareVisible) "#1D4ED8" else "#1C3357",
            textHex = if (state.isSquareVisible) "#DBEAFE" else "#9BB2CC",
        )
        OverlayViewFactory.stylePill(
            button = refs.lockButton,
            label = if (settings.lockWidgetPositions) "مقفلة" else "قفل السحب",
            bgHex = if (settings.lockWidgetPositions) "#B45309" else "#1C3357",
            textHex = if (settings.lockWidgetPositions) "#FEF3C7" else "#EBF4FF",
        )
    }

    private fun updatePanelTimer(timer: TimerState) {
        val refs = controlPanelRefs ?: return
        val showMs = OverlayController.timerConfig.value.showMilliseconds
        refs.timerText.text = TimerFormatter.format(timer.displayMillis, showMs)
        refs.statusBadge.text = timer.status.labelAr
        val running = timer.status == TimerStatus.RUNNING
        OverlayViewFactory.stylePill(
            button = refs.playPauseButton,
            label = if (running) "إيقاف مؤقت" else "تشغيل",
            bgHex = if (running) "#F59E0B" else "#06B6D4",
            textHex = "#02202B",
        )
    }

    private fun createOverlayParams(x: Int, y: Int): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    private fun safeAddView(view: android.view.View, params: WindowManager.LayoutParams): Boolean {
        return try {
            windowManager.addView(view, params)
            true
        } catch (ex: Exception) {
            OverlayController.reportError(
                "تعذّر عرض الأداة العائمة: تأكد من صلاحية الظهور فوق التطبيقات.",
            )
            false
        }
    }

    private fun safeUpdateLayout(view: android.view.View, params: WindowManager.LayoutParams) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun removeCircleView() {
        circleView?.let { safeRemoveView(it) }
        circleView = null
        circleParams = null
    }

    private fun removeSquareView() {
        squareView?.let { safeRemoveView(it) }
        squareView = null
        squareParams = null
    }

    private fun removeControlPanel() {
        controlPanelRefs?.root?.let { safeRemoveView(it) }
        controlPanelRefs = null
        controlPanelParams = null
    }

    private fun removeAllViewsSafely() {
        removeControlPanel()
        removeCircleView()
        removeSquareView()
    }

    private fun safeRemoveView(view: android.view.View) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        } catch (_: Exception) {
            // Safe ignore if already removed
        }
    }

    private fun startInForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundSafely() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.overlay_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: OverlayUiState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val hideIntent = Intent(this, FloatingOverlayService::class.java).apply {
            action = ACTION_HIDE_ALL
        }
        val hidePending = PendingIntent.getService(
            this,
            1,
            hideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val contentText = when {
            state.isCircleVisible && state.isSquareVisible -> getString(R.string.overlay_notification_text_both)
            state.isCircleVisible -> getString(R.string.overlay_notification_text_circle)
            else -> getString(R.string.overlay_notification_text_square)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_overlay_notification)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.overlay_notification_action_open), openPending)
            .addAction(0, getString(R.string.overlay_notification_action_hide), hidePending)
            .build()
    }

    private fun updateNotification(state: OverlayUiState) {
        if (!PermissionHelper.hasNotificationPermission(this)) return
        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, buildNotification(state))
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    override fun onDestroy() {
        removeAllViewsSafely()
        OverlayController.markServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "makerazoooz_overlay_channel"
        const val NOTIFICATION_ID = 1042
        const val ACTION_SYNC = "com.makerazoooz.autoclicker.ACTION_SYNC"
        const val ACTION_HIDE_ALL = "com.makerazoooz.autoclicker.ACTION_HIDE_ALL"
    }
}
