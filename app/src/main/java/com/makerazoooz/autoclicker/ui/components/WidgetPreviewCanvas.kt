package com.makerazoooz.autoclicker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType

@Composable
fun SingleWidgetPreviewStage(
    style: WidgetStyle,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "widgetPreviewScale",
    )

    val stageBg = Brush.linearGradient(
        colors = listOf(
            Color(0xFF061124),
            Color(0xFF0B2040),
            Color(0xFF0A324D),
        ),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(stageBg)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(26.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Subtle precision grid backdrop
            val step = 28.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.06f)
            var x = step
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            val cx = size.width / 2f
            val cy = size.height / 2f
            val basePx = style.sizeDp.dp.toPx() * scale
            val strokePx = style.borderWidthDp.dp.toPx()
            val drawRadius = ((basePx / 2f) - (strokePx / 2f)).coerceAtLeast(10f)
            val fillColor = Color(style.fillColorHex).copy(alpha = style.alpha.coerceIn(0.2f, 1f))
            val borderColor = if (isHighlighted) {
                Color(0xFF67E8F9)
            } else {
                Color(style.borderColorHex).copy(alpha = style.alpha.coerceAtLeast(0.7f))
            }
            val cornerPx = if (style.type == WidgetType.CIRCLE) {
                drawRadius
            } else {
                style.cornerRadiusDp.dp.toPx().coerceIn(0f, drawRadius)
            }

            // Outer glow
            if (style.showGlow || isHighlighted) {
                val glowColor = if (isHighlighted) Color(0xFF67E8F9) else Color(style.borderColorHex)
                val glowStroke = Stroke(width = if (isHighlighted) 18f else 13f)
                if (style.type == WidgetType.CIRCLE) {
                    drawCircle(
                        color = glowColor.copy(alpha = if (isHighlighted) 0.55f else 0.30f),
                        radius = drawRadius,
                        center = Offset(cx, cy),
                        style = glowStroke,
                    )
                } else {
                    drawRoundRect(
                        color = glowColor.copy(alpha = if (isHighlighted) 0.55f else 0.30f),
                        topLeft = Offset(cx - drawRadius, cy - drawRadius),
                        size = Size(drawRadius * 2f, drawRadius * 2f),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = glowStroke,
                    )
                }
            }

            // Fill body
            if (style.type == WidgetType.CIRCLE) {
                drawCircle(
                    color = fillColor,
                    radius = drawRadius,
                    center = Offset(cx, cy),
                )
            } else {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(cx - drawRadius, cy - drawRadius),
                    size = Size(drawRadius * 2f, drawRadius * 2f),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }

            // Border stroke
            if (strokePx > 0f) {
                val borderStroke = Stroke(width = strokePx)
                if (style.type == WidgetType.CIRCLE) {
                    drawCircle(
                        color = borderColor,
                        radius = drawRadius,
                        center = Offset(cx, cy),
                        style = borderStroke,
                    )
                } else {
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(cx - drawRadius, cy - drawRadius),
                        size = Size(drawRadius * 2f, drawRadius * 2f),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = borderStroke,
                    )
                }
            }

            // Crosshair ticks
            if (style.showCrosshair) {
                val tickColor = Color.White.copy(alpha = 0.85f)
                val inner = drawRadius * 0.48f
                val outer = drawRadius * 0.82f
                val w = 2.dp.toPx()
                drawLine(tickColor, Offset(cx - outer, cy), Offset(cx - inner, cy), w, StrokeCap.Round)
                drawLine(tickColor, Offset(cx + inner, cy), Offset(cx + outer, cy), w, StrokeCap.Round)
                drawLine(tickColor, Offset(cx, cy - outer), Offset(cx, cy - inner), w, StrokeCap.Round)
                drawLine(tickColor, Offset(cx, cy + inner), Offset(cx, cy + outer), w, StrokeCap.Round)
            }

            // Label or core dot
            if (style.showLabel && style.labelText.isNotBlank()) {
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = (drawRadius * 0.56f).coerceIn(22f, 70f)
                    isFakeBoldText = true
                }
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(
                    style.labelText.take(3),
                    cx,
                    baseline,
                    textPaint,
                )
            } else {
                drawCircle(
                    color = Color(0xFFE0F7FA),
                    radius = 4.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }
    }
}
