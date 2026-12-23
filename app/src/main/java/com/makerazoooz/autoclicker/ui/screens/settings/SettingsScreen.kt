package com.makerazoooz.autoclicker.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.makerazoooz.autoclicker.BuildConfig
import com.makerazoooz.autoclicker.data.model.AppSettings
import com.makerazoooz.autoclicker.data.model.ThemeMode
import com.makerazoooz.autoclicker.ui.components.ConfirmActionDialog
import com.makerazoooz.autoclicker.ui.components.SafetyNoticeCard
import com.makerazoooz.autoclicker.ui.components.SectionCard
import com.makerazoooz.autoclicker.ui.components.StatusPill
import com.makerazoooz.autoclicker.ui.screens.PermissionStatus
import com.makerazoooz.autoclicker.ui.theme.StatusError
import com.makerazoooz.autoclicker.ui.theme.StatusSuccess
import com.makerazoooz.autoclicker.ui.theme.StatusWarning

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissions: PermissionStatus,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onResetPositions: () -> Unit,
    onResetAllSettings: () -> Unit,
) {
    var showResetAllDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Permissions Card
        item {
            SectionCard(
                title = "الصلاحيات",
                subtitle = "يطلب التطبيق الصلاحيات الرسمية فقط لعرض الأدوات العائمة وإشعار الحالة",
                icon = Icons.Rounded.Security,
            ) {
                PermissionRow(
                    title = "الظهور فوق التطبيقات",
                    description = "مطلوبة لعرض الدائرة والمربع ولوحة التحكم العائمة.",
                    icon = Icons.Rounded.Layers,
                    granted = permissions.overlayGranted,
                    actionLabel = if (permissions.overlayGranted) "إدارة" else "منح الصلاحية",
                    onActionClick = onRequestOverlayPermission,
                )

                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    title = "الإشعارات",
                    description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "لعرض إشعار الحالة وزر إخفاء الأدوات السريع."
                    } else {
                        "مفعّلة تلقائيًا في هذا الإصدار من Android."
                    },
                    icon = Icons.Rounded.NotificationsActive,
                    granted = permissions.notificationGranted,
                    actionLabel = if (permissions.notificationGranted) "مفعّلة" else "طلب الإذن",
                    actionEnabled = !permissions.notificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    onActionClick = onRequestNotificationPermission,
                )
            }
        }

        // Theme Mode Card
        item {
            SectionCard(
                title = "المظهر والوضع",
                subtitle = "ألوان أزرق داكن وسماوي مستوحاة من Android 16",
                icon = Icons.Rounded.Palette,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeOptionCard(
                        label = "تلقائي",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings(settings.copy(themeMode = ThemeMode.SYSTEM)) },
                    )
                    ThemeOptionCard(
                        label = "داكن",
                        icon = Icons.Rounded.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings(settings.copy(themeMode = ThemeMode.DARK)) },
                    )
                    ThemeOptionCard(
                        label = "فاتح",
                        icon = Icons.Rounded.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings(settings.copy(themeMode = ThemeMode.LIGHT)) },
                    )
                }
            }
        }

        // Overlay Behavior & Power Saving Card
        item {
            SectionCard(
                title = "سلوك الأدوات والأداء",
                subtitle = "تحكم في الحركة والحفظ واستهلاك الموارد",
                icon = Icons.Rounded.Tune,
            ) {
                SettingSwitchRow(
                    title = "المحاذاة التلقائية للحافة",
                    description = "التصاق ناعم للأداة بأقرب جانب عند إفلاتها.",
                    checked = settings.snapToEdge,
                    onCheckedChange = { onUpdateSettings(settings.copy(snapToEdge = it)) },
                )
                SettingSwitchRow(
                    title = "قفل مواضع الأدوات",
                    description = "منع تحريك الدائرة أو المربع بالخطأ أثناء الاستخدام.",
                    checked = settings.lockWidgetPositions,
                    onCheckedChange = { onUpdateSettings(settings.copy(lockWidgetPositions = it)) },
                )
                SettingSwitchRow(
                    title = "الاهتزاز اللمسي الخفيف",
                    description = "رد فعل لطيف عند النقر أو المحاذاة.",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedback = it)) },
                )
                SettingSwitchRow(
                    title = "فتح لوحة التحكم تلقائيًا",
                    description = "عرض اللوحة المصغّرة مباشرة عند إظهار الأدوات.",
                    checked = settings.autoOpenPanelOnStart,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoOpenPanelOnStart = it)) },
                )
                SettingSwitchRow(
                    title = "وضع توفير الطاقة للمؤقت",
                    description = "تقليل معدل تحديث الشاشة لتوفير البطارية والمعالج.",
                    checked = settings.powerSavingUpdates,
                    onCheckedChange = { onUpdateSettings(settings.copy(powerSavingUpdates = it)) },
                    icon = Icons.Rounded.BatterySaver,
                )
            }
        }

        // Data & Reset Card
        item {
            SectionCard(
                title = "إدارة البيانات المحفوظة",
                icon = Icons.Rounded.DeleteSweep,
            ) {
                OutlinedButton(
                    onClick = onResetPositions,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إعادة تعيين مواضع الأدوات العائمة")
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { showResetAllDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusError.copy(alpha = 0.14f),
                        contentColor = StatusError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إعادة ضبط جميع الإعدادات والأوامر", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // About Card
        item {
            SectionCard(
                title = "حول التطبيق",
                icon = Icons.Rounded.Info,
            ) {
                InfoRow("اسم التطبيق", "MakerAzoooz Auto Clicker")
                InfoRow("الإصدار", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                InfoRow("التقنية", "Kotlin + Jetpack Compose + Material 3")
                InfoRow("اتجاه الواجهة", "العربية الكاملة (RTL)")
                InfoRow("توافق Android", "API 26 – API ${Build.VERSION.SDK_INT.coerceAtLeast(36)}")
            }
        }

        item {
            SafetyNoticeCard()
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }

    if (showResetAllDialog) {
        ConfirmActionDialog(
            title = "إعادة ضبط المصنع؟",
            message = "سيتم إخفاء الأدوات العائمة ومسح جميع التخصيصات والمواضع المحفوظة وإعادة الأوامر للقالب الافتراضي.",
            confirmText = "إعادة الضبط",
            destructive = true,
            onConfirm = {
                onResetAllSettings()
                showResetAllDialog = false
            },
            onDismiss = { showResetAllDialog = false },
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    actionLabel: String,
    actionEnabled: Boolean = true,
    onActionClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (granted) StatusSuccess else StatusWarning).copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) StatusSuccess else StatusWarning,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StatusPill(
                        label = if (granted) "مفعّلة" else "مطلوبة",
                        active = granted,
                        activeColor = StatusSuccess,
                        inactiveColor = StatusWarning,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedButton(
                onClick = onActionClick,
                enabled = actionEnabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
