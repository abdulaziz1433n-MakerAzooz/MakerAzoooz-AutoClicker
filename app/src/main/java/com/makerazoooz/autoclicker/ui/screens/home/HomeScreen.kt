package com.makerazoooz.autoclicker.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makerazoooz.autoclicker.data.model.AppSettings
import com.makerazoooz.autoclicker.data.model.OverlayUiState
import com.makerazoooz.autoclicker.data.model.TimerConfig
import com.makerazoooz.autoclicker.data.model.TimerMode
import com.makerazoooz.autoclicker.data.model.TimerState
import com.makerazoooz.autoclicker.data.model.TimerStatus
import com.makerazoooz.autoclicker.timer.TimerFormatter
import com.makerazoooz.autoclicker.ui.components.PermissionWarningBanner
import com.makerazoooz.autoclicker.ui.components.SafetyNoticeCard
import com.makerazoooz.autoclicker.ui.components.SectionCard
import com.makerazoooz.autoclicker.ui.components.StatusPill
import com.makerazoooz.autoclicker.ui.screens.PermissionStatus
import com.makerazoooz.autoclicker.ui.theme.CyanBright
import com.makerazoooz.autoclicker.ui.theme.CyanDeep
import com.makerazoooz.autoclicker.ui.theme.StatusSuccess

@Composable
fun HomeScreen(
    overlayState: OverlayUiState,
    timerConfig: TimerConfig,
    timerState: TimerState,
    settings: AppSettings,
    permissions: PermissionStatus,
    savedScriptsCount: Int,
    enabledScriptsCount: Int,
    onGrantOverlayPermission: () -> Unit,
    onToggleCircle: (Boolean) -> Unit,
    onToggleSquare: (Boolean) -> Unit,
    onToggleBoth: (Boolean) -> Unit,
    onToggleMiniPanel: () -> Unit,
    onToggleLockPositions: () -> Unit,
    onUpdateTimerConfig: (TimerConfig) -> Unit,
    onToggleTimerStartPause: () -> Unit,
    onResetTimer: () -> Unit,
    onNavigateToCustomize: () -> Unit,
    onNavigateToScript: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero dashboard header
        item {
            HeroStatusCard(
                overlayState = overlayState,
                overlayGranted = permissions.overlayGranted,
                onToggleBoth = onToggleBoth,
                onToggleMiniPanel = onToggleMiniPanel,
            )
        }

        // Permission banner if overlay not granted
        item {
            AnimatedVisibility(
                visible = !permissions.overlayGranted,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                PermissionWarningBanner(onGrantClick = onGrantOverlayPermission)
            }
        }

        // Quick Stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickStatTile(
                    title = "الدائرة",
                    value = if (overlayState.isCircleVisible) "ظاهرة" else "مخفية",
                    subValue = "X:${overlayState.circlePosition.x}  Y:${overlayState.circlePosition.y}",
                    active = overlayState.isCircleVisible,
                    icon = Icons.Rounded.RadioButtonUnchecked,
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleCircle(!overlayState.isCircleVisible) },
                )
                QuickStatTile(
                    title = "المربع",
                    value = if (overlayState.isSquareVisible) "ظاهر" else "مخفي",
                    subValue = "X:${overlayState.squarePosition.x}  Y:${overlayState.squarePosition.y}",
                    active = overlayState.isSquareVisible,
                    icon = Icons.Rounded.CropSquare,
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleSquare(!overlayState.isSquareVisible) },
                )
            }
        }

        // Individual Floating Widgets Control Card
        item {
            SectionCard(
                title = "الأدوات العائمة",
                subtitle = "أظهر أو أخفِ كل أداة بشكل مستقل، واسحبها بحرية على الشاشة",
                icon = Icons.Rounded.Layers,
                trailing = {
                    Surface(
                        onClick = onToggleLockPositions,
                        shape = RoundedCornerShape(12.dp),
                        color = if (settings.lockWidgetPositions) {
                            Color(0xFFF59E0B).copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (settings.lockWidgetPositions) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (settings.lockWidgetPositions) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (settings.lockWidgetPositions) "مقفلة" else "حرة",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
            ) {
                WidgetToggleRow(
                    title = "الدائرة العائمة",
                    description = "مؤشر دائري مرئي قابل للسحب مع لوحة تحكم",
                    icon = Icons.Rounded.RadioButtonUnchecked,
                    checked = overlayState.isCircleVisible,
                    onCheckedChange = onToggleCircle,
                )
                Spacer(modifier = Modifier.height(10.dp))
                WidgetToggleRow(
                    title = "المربع العائم",
                    description = "مؤشر مربع بزوايا قابلة للتخصيص والشفافية",
                    icon = Icons.Rounded.CropSquare,
                    checked = overlayState.isSquareVisible,
                    onCheckedChange = onToggleSquare,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onToggleMiniPanel,
                        enabled = overlayState.anyWidgetVisible,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (overlayState.isControlPanelVisible) "إخفاء اللوحة" else "لوحة مصغّرة")
                    }
                    OutlinedButton(
                        onClick = onNavigateToCustomize,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تخصيص الشكل")
                    }
                }
            }
        }

        // Precision Timer Card (H / M / S / ms)
        item {
            TimerDashboardCard(
                timerConfig = timerConfig,
                timerState = timerState,
                onUpdateConfig = onUpdateTimerConfig,
                onToggleStartPause = onToggleTimerStartPause,
                onReset = onResetTimer,
            )
        }

        // Saved scripts shortcut card
        item {
            SectionCard(
                title = "محرر الأوامر (Script)",
                subtitle = "نظّم أوامر المعاينة المرئية وحفظها محليًا",
                icon = Icons.Rounded.Code,
                trailing = {
                    StatusPill(
                        label = "$enabledScriptsCount مفعّل",
                        active = enabledScriptsCount > 0,
                        activeColor = MaterialTheme.colorScheme.primary,
                    )
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "إجمالي الأوامر المحفوظة: $savedScriptsCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onNavigateToScript,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("فتح المحرر")
                    }
                }
            }
        }

        item {
            SafetyNoticeCard()
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun HeroStatusCard(
    overlayState: OverlayUiState,
    overlayGranted: Boolean,
    onToggleBoth: (Boolean) -> Unit,
    onToggleMiniPanel: () -> Unit,
) {
    val active = overlayState.anyWidgetVisible
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF061630),
            Color(0xFF0C2D59),
            CyanDeep,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(gradient)
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MakerAzoooz Auto Clicker",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            !overlayGranted -> "بانتظار منح صلاحية الظهور"
                            overlayState.isCircleVisible && overlayState.isSquareVisible -> "الدائرة والمربع العائمان نشطان الآن"
                            overlayState.isCircleVisible -> "الدائرة العائمة نشطة الآن"
                            overlayState.isSquareVisible -> "المربع العائم نشط الآن"
                            else -> "الأدوات العائمة جاهزة للتشغيل"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD6EEFF),
                    )
                }
                StatusPill(
                    label = if (active) "نشط" else "متوقف",
                    active = active,
                    activeColor = CyanBright,
                    inactiveColor = Color(0xFFBFD7ED),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onToggleBoth(!active) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) Color(0xFFEF4444) else CyanBright,
                        contentColor = if (active) Color.White else Color(0xFF04222D),
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = if (active) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (active) "إخفاء الأدوات" else "إظهار الأداتين",
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (active) {
                    FilledTonalButton(
                        onClick = onToggleMiniPanel,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("التحكم", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatTile(
    title: String,
    value: String,
    subValue: String,
    active: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "statBorder",
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (active) StatusSuccess else MaterialTheme.colorScheme.outline),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun WidgetToggleRow(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun TimerDashboardCard(
    timerConfig: TimerConfig,
    timerState: TimerState,
    onUpdateConfig: (TimerConfig) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
) {
    var hoursText by remember(timerConfig.hours) { mutableStateOf(timerConfig.hours.toString()) }
    var minutesText by remember(timerConfig.minutes) { mutableStateOf(timerConfig.minutes.toString()) }
    var secondsText by remember(timerConfig.seconds) { mutableStateOf(timerConfig.seconds.toString()) }
    var millisText by remember(timerConfig.millis) { mutableStateOf(timerConfig.millis.toString()) }

    val running = timerState.status == TimerStatus.RUNNING
    val progress = if (timerState.targetMillis > 0L) {
        if (timerState.mode == TimerMode.COUNTDOWN) {
            (timerState.displayMillis.toFloat() / timerState.targetMillis.toFloat()).coerceIn(0f, 1f)
        } else {
            (timerState.displayMillis.toFloat() / timerState.targetMillis.toFloat()).coerceIn(0f, 1f)
        }
    } else {
        0f
    }

    SectionCard(
        title = "المؤقت الدقيق",
        subtitle = "خصص الساعات والدقائق والثواني والميلي ثانية بكفاءة طاقة عالية",
        icon = Icons.Rounded.Timer,
        trailing = {
            StatusPill(
                label = timerState.status.labelAr,
                active = running,
                activeColor = MaterialTheme.colorScheme.primary,
            )
        },
    ) {
        // Digital readout panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = TimerFormatter.format(timerState.displayMillis, timerConfig.showMilliseconds),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                if (timerState.cyclesCompleted > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "الدورات المكتملة: ${timerState.cyclesCompleted}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mode & options chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TimerMode.entries.forEach { mode ->
                FilterChip(
                    selected = timerConfig.mode == mode,
                    onClick = { onUpdateConfig(timerConfig.copy(mode = mode)) },
                    label = { Text(mode.labelAr) },
                    shape = RoundedCornerShape(12.dp),
                )
            }
            FilterChip(
                selected = timerConfig.repeatEnabled,
                onClick = { onUpdateConfig(timerConfig.copy(repeatEnabled = !timerConfig.repeatEnabled)) },
                label = { Text("تكرار") },
                shape = RoundedCornerShape(12.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // H / M / S / ms inputs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TimeInputField(
                label = "ساعة",
                value = hoursText,
                modifier = Modifier.weight(1f),
                enabled = !running,
            ) { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                hoursText = filtered
                val parsed = (filtered.toIntOrNull() ?: 0).coerceIn(0, 99)
                onUpdateConfig(timerConfig.copy(hours = parsed))
            }
            TimeInputField(
                label = "دقيقة",
                value = minutesText,
                modifier = Modifier.weight(1f),
                enabled = !running,
            ) { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                minutesText = filtered
                val parsed = (filtered.toIntOrNull() ?: 0).coerceIn(0, 59)
                onUpdateConfig(timerConfig.copy(minutes = parsed))
            }
            TimeInputField(
                label = "ثانية",
                value = secondsText,
                modifier = Modifier.weight(1f),
                enabled = !running,
            ) { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                secondsText = filtered
                val parsed = (filtered.toIntOrNull() ?: 0).coerceIn(0, 59)
                onUpdateConfig(timerConfig.copy(seconds = parsed))
            }
            TimeInputField(
                label = "مللي ث",
                value = millisText,
                modifier = Modifier.weight(1.1f),
                enabled = !running,
            ) { raw ->
                val filtered = raw.filter { it.isDigit() }.take(3)
                millisText = filtered
                val parsed = (filtered.toIntOrNull() ?: 0).coerceIn(0, 999)
                onUpdateConfig(timerConfig.copy(millis = parsed))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "إظهار الميلي ثانية",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Switch(
                checked = timerConfig.showMilliseconds,
                onCheckedChange = { onUpdateConfig(timerConfig.copy(showMilliseconds = it)) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Start / Pause & Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onToggleStartPause,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (running) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                    contentColor = if (running) Color(0xFF1F1300) else MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (running) "إيقاف مؤقت" else "تشغيل المؤقت",
                    fontWeight = FontWeight.Bold,
                )
            }

            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("تصفير")
            }
        }
    }
}

@Composable
private fun TimeInputField(
    label: String,
    value: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.titleMedium.copy(
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.Monospace,
        ),
        modifier = modifier,
    )
}
