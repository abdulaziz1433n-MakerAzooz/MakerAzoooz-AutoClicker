package com.makerazoooz.autoclicker.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.makerazoooz.autoclicker.data.model.WidgetPosition
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType
import kotlin.math.abs

/**
 * Handles smooth dragging, tap detection (to open/close the mini control panel),
 * optional lock mode, edge snapping, screen clamping, and persistent position saving.
 */
class OverlayTouchHandler(
    private val context: Context,
    private val windowManager: WindowManager,
    private val params: WindowManager.LayoutParams,
    private val widgetType: WidgetType,
    private val isLocked: () -> Boolean,
    private val isSnapToEdge: () -> Boolean,
    private val isHapticEnabled: () -> Boolean,
    private val onTap: () -> Unit,
    private val onPositionCommitted: (WidgetPosition) -> Unit,
) : View.OnTouchListener {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                initialX = params.x
                initialY = params.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false
                view.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90).start()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()

                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                }

                if (isDragging && !isLocked()) {
                    val metrics = context.resources.displayMetrics
                    val maxX = (metrics.widthPixels - view.width).coerceAtLeast(0)
                    val maxY = (metrics.heightPixels - view.height).coerceAtLeast(0)
                    params.x = (initialX + dx).coerceIn(0, maxX)
                    params.y = (initialY + dy).coerceIn(0, maxY)
                    safeUpdateView(view)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                if (!isDragging) {
                    if (isHapticEnabled()) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    onTap()
                } else if (!isLocked()) {
                    val metrics = context.resources.displayMetrics
                    val maxX = (metrics.widthPixels - view.width).coerceAtLeast(0)
                    val maxY = (metrics.heightPixels - view.height).coerceAtLeast(0)
                    if (isSnapToEdge()) {
                        val edgeMargin = dpToPx(context, 12f)
                        val centerX = params.x + view.width / 2
                        params.x = if (centerX < metrics.widthPixels / 2) {
                            edgeMargin.coerceIn(0, maxX)
                        } else {
                            (maxX - edgeMargin).coerceAtLeast(0)
                        }
                        if (isHapticEnabled()) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    } else {
                        params.x = params.x.coerceIn(0, maxX)
                    }
                    params.y = params.y.coerceIn(0, maxY)
                    safeUpdateView(view)
                    onPositionCommitted(WidgetPosition(params.x, params.y))
                }
                isDragging = false
                return true
            }
        }
        return false
    }

    private fun safeUpdateView(view: View) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            }
        } catch (_: Exception) {
            // Safely ignore if window was detached concurrently
        }
    }
}

/**
 * Pure native Android Canvas view rendering either the floating Circle or floating Square
 * with crisp anti-aliased strokes, glow, crosshair ticks, optional label, and visual pulse state.
 */
class FloatingShapeView(
    context: Context,
    initialStyle: WidgetStyle,
) : View(context) {

    var widgetStyle: WidgetStyle = initialStyle
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    var isHighlighted: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value) {
                    animate().scaleX(1.12f).scaleY(1.12f).setDuration(160).withEndAction {
                        animate().scaleX(1f).scaleY(1f).setDuration(180).start()
                    }.start()
                }
                invalidate()
            }
        }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val shapeRect = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val totalPx = dpToPx(context, widgetStyle.sizeDp + if (widgetStyle.showGlow) 14f else 4f)
        setMeasuredDimension(totalPx, totalPx)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val style = widgetStyle
        val cx = width / 2f
        val cy = height / 2f
        val glowPad = dpToPx(context, if (style.showGlow) 7f else 2f).toFloat()
        val strokePx = dpToPx(context, style.borderWidthDp).toFloat()
        val halfStroke = strokePx / 2f
        val drawRadius = ((minOf(width, height) / 2f) - glowPad - halfStroke).coerceAtLeast(4f)

        val alphaByte = (style.alpha.coerceIn(0.2f, 1f) * 255).toInt()
        val fillColor = applyAlpha(style.fillColorHex.toInt(), alphaByte)
        val borderColor = if (isHighlighted) {
            Color.parseColor("#67E8F9")
        } else {
            applyAlpha(style.borderColorHex.toInt(), (alphaByte.coerceAtLeast(180)))
        }

        shapeRect.set(cx - drawRadius, cy - drawRadius, cx + drawRadius, cy + drawRadius)
        val cornerPx = if (style.type == WidgetType.CIRCLE) {
            drawRadius
        } else {
            dpToPx(context, style.cornerRadiusDp).toFloat().coerceIn(0f, drawRadius)
        }

        // Subtle outer glow
        if (style.showGlow || isHighlighted) {
            val glowColor = if (isHighlighted) Color.parseColor("#67E8F9") else style.borderColorHex.toInt()
            glowPaint.color = applyAlpha(glowColor, if (isHighlighted) 170 else 90)
            glowPaint.strokeWidth = dpToPx(context, if (isHighlighted) 9f else 6f).toFloat()
            if (style.type == WidgetType.CIRCLE) {
                canvas.drawCircle(cx, cy, drawRadius, glowPaint)
            } else {
                canvas.drawRoundRect(shapeRect, cornerPx, cornerPx, glowPaint)
            }
        }

        // Fill body
        fillPaint.color = fillColor
        if (style.type == WidgetType.CIRCLE) {
            canvas.drawCircle(cx, cy, drawRadius, fillPaint)
        } else {
            canvas.drawRoundRect(shapeRect, cornerPx, cornerPx, fillPaint)
        }

        // Border stroke
        if (strokePx > 0f) {
            strokePaint.color = borderColor
            strokePaint.strokeWidth = strokePx
            if (style.type == WidgetType.CIRCLE) {
                canvas.drawCircle(cx, cy, drawRadius, strokePaint)
            } else {
                canvas.drawRoundRect(shapeRect, cornerPx, cornerPx, strokePaint)
            }
        }

        // Precision crosshair ticks
        if (style.showCrosshair) {
            crosshairPaint.color = applyAlpha(Color.WHITE, 210)
            crosshairPaint.strokeWidth = dpToPx(context, 1.8f).toFloat()
            val innerGap = drawRadius * 0.48f
            val outerEdge = drawRadius * 0.80f
            canvas.drawLine(cx - outerEdge, cy, cx - innerGap, cy, crosshairPaint)
            canvas.drawLine(cx + innerGap, cy, cx + outerEdge, cy, crosshairPaint)
            canvas.drawLine(cx, cy - outerEdge, cx, cy - innerGap, crosshairPaint)
            canvas.drawLine(cx, cy + innerGap, cx, cy + outerEdge, crosshairPaint)
        }

        // Center label or core dot
        if (style.showLabel && style.labelText.isNotBlank()) {
            textPaint.textSize = (drawRadius * 0.58f).coerceIn(22f, 54f)
            textPaint.color = applyAlpha(Color.WHITE, 245)
            val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(style.labelText.take(3), cx, baseline, textPaint)
        } else {
            fillPaint.color = applyAlpha(Color.parseColor("#E0F7FA"), 235)
            canvas.drawCircle(cx, cy, dpToPx(context, 4f).toFloat(), fillPaint)
        }
    }

    private fun applyAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }
}

/**
 * Compact floating control panel shown when the user taps either floating widget.
 * Built with pure native Android Views (no WebView) in full Arabic RTL layout.
 */
data class ControlPanelRefs(
    val root: LinearLayout,
    val timerText: TextView,
    val statusBadge: TextView,
    val playPauseButton: Button,
    val circleToggleButton: Button,
    val squareToggleButton: Button,
    val lockButton: Button,
)

object OverlayViewFactory {

    fun buildControlPanel(
        context: Context,
        onClose: () -> Unit,
        onPlayPause: () -> Unit,
        onResetTimer: () -> Unit,
        onToggleCircle: () -> Unit,
        onToggleSquare: () -> Unit,
        onToggleLock: () -> Unit,
        onOpenApp: () -> Unit,
        onHideAll: () -> Unit,
    ): ControlPanelRefs {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            val pad = dpToPx(context, 14f)
            setPadding(pad, pad, pad, pad)
            elevation = dpToPx(context, 12f).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(context, 24f).toFloat()
                setColor(Color.parseColor("#EC091529"))
                setStroke(dpToPx(context, 1.5f), Color.parseColor("#6622D3EE"))
            }
            layoutParams = LinearLayout.LayoutParams(
                dpToPx(context, 248f),
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        // Header row
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleText = TextView(context).apply {
            text = "لوحة التحكم السريعة"
            setTextColor(Color.parseColor("#EBF4FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#9BB2CC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            val size = dpToPx(context, 30f)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#22FFFFFF"))
            }
            setOnClickListener { onClose() }
        }
        header.addView(titleText)
        header.addView(closeBtn)
        root.addView(header)

        // Timer card
        val timerCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val padH = dpToPx(context, 10f)
            val padV = dpToPx(context, 10f)
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(context, 16f).toFloat()
                setColor(Color.parseColor("#FF10233F"))
                setStroke(dpToPx(context, 1f), Color.parseColor("#3322D3EE"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpToPx(context, 10f)
            }
        }

        val timerText = TextView(context).apply {
            text = "00:00:10.000"
            setTextColor(Color.parseColor("#67E8F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
        }

        val statusBadge = TextView(context).apply {
            text = "جاهز"
            setTextColor(Color.parseColor("#9BB2CC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpToPx(context, 2f)
            }
        }
        timerCard.addView(timerText)
        timerCard.addView(statusBadge)
        root.addView(timerCard)

        // Timer controls row
        val timerRow = horizontalRow(context, topMarginDp = 10f)
        val playPauseBtn = pillButton(context, "تشغيل", "#06B6D4", "#02202B") { onPlayPause() }
        val resetBtn = pillButton(context, "تصفير", "#1C3357", "#EBF4FF") { onResetTimer() }
        timerRow.addView(playPauseBtn, weightedParams(context, 1f, endMarginDp = 6f))
        timerRow.addView(resetBtn, weightedParams(context, 0.85f))
        root.addView(timerRow)

        // Widgets visibility row
        val widgetsRow = horizontalRow(context, topMarginDp = 8f)
        val circleBtn = pillButton(context, "الدائرة", "#1C3357", "#EBF4FF") { onToggleCircle() }
        val squareBtn = pillButton(context, "المربع", "#1C3357", "#EBF4FF") { onToggleSquare() }
        widgetsRow.addView(circleBtn, weightedParams(context, 1f, endMarginDp = 6f))
        widgetsRow.addView(squareBtn, weightedParams(context, 1f))
        root.addView(widgetsRow)

        // Lock & Open row
        val utilRow = horizontalRow(context, topMarginDp = 8f)
        val lockBtn = pillButton(context, "قفل", "#1C3357", "#EBF4FF") { onToggleLock() }
        val openBtn = pillButton(context, "التطبيق", "#1D4ED8", "#FFFFFF") { onOpenApp() }
        utilRow.addView(lockBtn, weightedParams(context, 1f, endMarginDp = 6f))
        utilRow.addView(openBtn, weightedParams(context, 1f))
        root.addView(utilRow)

        // Hide all button
        val hideAllBtn = pillButton(context, "إخفاء جميع الأدوات", "#45151B", "#FCA5A5") { onHideAll() }
        root.addView(
            hideAllBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(context, 36f),
            ).apply { topMargin = dpToPx(context, 8f) },
        )

        return ControlPanelRefs(
            root = root,
            timerText = timerText,
            statusBadge = statusBadge,
            playPauseButton = playPauseBtn,
            circleToggleButton = circleBtn,
            squareToggleButton = squareBtn,
            lockButton = lockBtn,
        )
    }

    fun stylePill(button: Button, label: String, bgHex: String, textHex: String) {
        button.text = label
        button.setTextColor(Color.parseColor(textHex))
        button.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(button.context, 12f).toFloat()
            setColor(Color.parseColor(bgHex))
        }
    }

    private fun horizontalRow(context: Context, topMarginDp: Float): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpToPx(context, topMarginDp)
            }
        }
    }

    private fun weightedParams(
        context: Context,
        weight: Float,
        endMarginDp: Float = 0f,
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, dpToPx(context, 36f), weight).apply {
            marginEnd = dpToPx(context, endMarginDp)
        }
    }

    private fun pillButton(
        context: Context,
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit,
    ): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.parseColor(textHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dpToPx(context, 6f), 0, dpToPx(context, 6f), 0)
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(context, 12f).toFloat()
                setColor(Color.parseColor(bgHex))
            }
            setOnClickListener { onClick() }
        }
    }
}

fun dpToPx(context: Context, dp: Float): Int {
    return TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp,
        context.resources.displayMetrics,
    ).toInt()
}
