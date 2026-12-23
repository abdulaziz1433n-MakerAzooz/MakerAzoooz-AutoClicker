package com.makerazoooz.autoclicker.ui.screens.customize

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.makerazoooz.autoclicker.data.model.ColorPalette
import com.makerazoooz.autoclicker.data.model.ColorSwatchOption
import com.makerazoooz.autoclicker.data.model.OverlayUiState
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.ui.components.SectionCard
import com.makerazoooz.autoclicker.ui.components.SingleWidgetPreviewStage
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    circleStyle: WidgetStyle,
    squareStyle: WidgetStyle,
    overlayState: OverlayUiState,
    onUpdateStyle: (WidgetStyle) -> Unit,
    onResetStyle: (WidgetType) -> Unit,
    onPreviewPulse: (WidgetType) -> Unit,
    onToggleOverlay: (WidgetType, Boolean) -> Unit,
) {
    var selectedType by remember { mutableStateOf(WidgetType.CIRCLE) }
    val activeStyle = if (selectedType == WidgetType.CIRCLE) circleStyle else squareStyle
    val isOverlayVisible = if (selectedType == WidgetType.CIRCLE) {
        overlayState.isCircleVisible
    } else {
        overlayState.isSquareVisible
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Shape selector pills
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ShapeSelectorTab(
                        label = "الدائرة العائمة",
                        icon = Icons.Rounded.RadioButtonUnchecked,
                        selected = selectedType == WidgetType.CIRCLE,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedType = WidgetType.CIRCLE },
                    )
                    ShapeSelectorTab(
                        label = "المربع العائم",
                        icon = Icons.Rounded.CropSquare,
                        selected = selectedType == WidgetType.SQUARE,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedType = WidgetType.SQUARE },
                    )
                }
            }
        }

        // Live preview stage
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleWidgetPreviewStage(
                    style = activeStyle,
                    isHighlighted = overlayState.activeHighlightTarget == selectedType,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onToggleOverlay(selectedType, !isOverlayVisible) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f),
                    ) {
                        Text(
                            text = if (isOverlayVisible) "إخفاء من الشاشة" else "عرض على الشاشة",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FilledTonalButton(
                        onClick = { onPreviewPulse(selectedType) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اختبار الوميض")
                    }
                }
            }
        }

        // Dimensions & Borders Card
        item {
            SectionCard(
                title = "الحجم والشفافية والحواف",
                icon = Icons.Rounded.Tune,
            ) {
                SliderControlRow(
                    label = "الحجم",
                    valueText = "${activeStyle.sizeDp.roundToInt()} dp",
                    value = activeStyle.sizeDp,
                    valueRange = 44f..132f,
                    onValueChange = { onUpdateStyle(activeStyle.copy(sizeDp = it)) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderControlRow(
                    label = "الشفافية",
                    valueText = "${(activeStyle.alpha * 100).roundToInt()}%",
                    value = activeStyle.alpha,
                    valueRange = 0.25f..1f,
                    onValueChange = { onUpdateStyle(activeStyle.copy(alpha = it)) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderControlRow(
                    label = "سُمك الإطار",
                    valueText = "${"%.1f".format(activeStyle.borderWidthDp)} dp",
                    value = activeStyle.borderWidthDp,
                    valueRange = 0f..10f,
                    onValueChange = { onUpdateStyle(activeStyle.copy(borderWidthDp = it)) },
                )

                AnimatedVisibility(visible = selectedType == WidgetType.SQUARE) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        SliderControlRow(
                            label = "استدارة الحواف",
                            valueText = "${activeStyle.cornerRadiusDp.roundToInt()} dp",
                            value = activeStyle.cornerRadiusDp,
                            valueRange = 0f..48f,
                            onValueChange = { onUpdateStyle(activeStyle.copy(cornerRadiusDp = it)) },
                        )
                    }
                }
            }
        }

        // Colors Card
        item {
            SectionCard(
                title = "الألوان",
                icon = Icons.Rounded.Palette,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "لون التعبئة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = ColorPalette.toHexString(activeStyle.fillColorHex),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SwatchRow(
                    options = ColorPalette.fillPresets,
                    selectedArgb = activeStyle.fillColorHex,
                    onSelect = { onUpdateStyle(activeStyle.copy(fillColorHex = it)) },
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "لون الإطار والتوهّج",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = ColorPalette.toHexString(activeStyle.borderColorHex),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SwatchRow(
                    options = ColorPalette.borderPresets,
                    selectedArgb = activeStyle.borderColorHex,
                    onSelect = { onUpdateStyle(activeStyle.copy(borderColorHex = it)) },
                )
            }
        }

        // Visual Details Card
        item {
            SectionCard(
                title = "التفاصيل المرئية",
                icon = Icons.Rounded.AutoAwesome,
            ) {
                SwitchOptionRow(
                    title = "إظهار علامة التوجيه الداخلية",
                    checked = activeStyle.showCrosshair,
                    onCheckedChange = { onUpdateStyle(activeStyle.copy(showCrosshair = it)) },
                )
                SwitchOptionRow(
                    title = "تأثير التوهّج الخارجي",
                    checked = activeStyle.showGlow,
                    onCheckedChange = { onUpdateStyle(activeStyle.copy(showGlow = it)) },
                )
                SwitchOptionRow(
                    title = "عرض رقم / رمز داخل الأداة",
                    checked = activeStyle.showLabel,
                    onCheckedChange = { onUpdateStyle(activeStyle.copy(showLabel = it)) },
                )

                AnimatedVisibility(visible = activeStyle.showLabel) {
                    OutlinedTextField(
                        value = activeStyle.labelText,
                        onValueChange = { onUpdateStyle(activeStyle.copy(labelText = it.take(3))) },
                        label = { Text("النص المختصر (حتى 3 أحرف)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { onResetStyle(selectedType) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استعادة التصميم الافتراضي لـ ${selectedType.labelAr}")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun ShapeSelectorTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun SwatchRow(
    options: List<ColorSwatchOption>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(options, key = { it.argb }) { swatch ->
            val selected = swatch.argb == selectedArgb
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(swatch.argb))
                    .border(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(swatch.argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = swatch.nameAr,
                        tint = if (swatch.argb == 0xFFE0F7FA || swatch.argb == 0xFF67E8F9) {
                            Color(0xFF04222D)
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
