package com.makerazoooz.autoclicker.ui.screens.script

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.makerazoooz.autoclicker.data.model.ScriptStep
import com.makerazoooz.autoclicker.data.model.ScriptStepType
import com.makerazoooz.autoclicker.timer.TimerFormatter
import com.makerazoooz.autoclicker.ui.components.ConfirmActionDialog
import com.makerazoooz.autoclicker.ui.components.SectionCard
import com.makerazoooz.autoclicker.ui.components.StatusPill
import com.makerazoooz.autoclicker.ui.theme.StatusError

@Composable
fun ScriptScreen(
    scripts: List<ScriptStep>,
    runningStepId: String?,
    scriptLog: List<String>,
    onAddStep: (String, ScriptStepType, Long, String) -> Unit,
    onUpdateStep: (ScriptStep) -> Unit,
    onDeleteStep: (String) -> Unit,
    onDuplicateStep: (ScriptStep) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onMoveStep: (Int, Boolean) -> Unit,
    onRunPreview: () -> Unit,
    onStopPreview: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onExportJson: () -> String,
    onCopyJson: () -> Unit,
    onImportJson: (String) -> Boolean,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<ScriptStep?>(null) }
    var deletingStep by remember { mutableStateOf<ScriptStep?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var jsonDialogModeIsImport by remember { mutableStateOf(false) }

    val isRunning = runningStepId != null
    val enabledCount = scripts.count { it.enabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Editor Header & Preview Actions
        item {
            SectionCard(
                title = "محرر أوامر المعاينة",
                subtitle = "أنشئ واحفظ ونظّم تسلسلات بصرية داخل التطبيق فقط دون أي نقرات خارجية",
                icon = Icons.Rounded.Code,
                trailing = {
                    StatusPill(
                        label = if (isRunning) "يعمل الآن" else "$enabledCount / ${scripts.size}",
                        active = isRunning,
                        activeColor = MaterialTheme.colorScheme.primary,
                    )
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { if (isRunning) onStopPreview() else onRunPreview() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) StatusError else MaterialTheme.colorScheme.primary,
                            contentColor = if (isRunning) Color.White else MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.weight(1.25f),
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "إيقاف المعاينة" else "تشغيل المعاينة",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة أمر", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            jsonDialogModeIsImport = false
                            showJsonDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصدير JSON", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            jsonDialogModeIsImport = true
                            showJsonDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استيراد JSON", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onRestoreDefaults) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "استعادة القالب الافتراضي",
                        )
                    }
                }
            }
        }

        // Empty state
        if (scripts.isEmpty()) {
            item {
                SectionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد أوامر محفوظة بعد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "أضف أول أمر لتنظيم تسلسل المعاينة المرئية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة أمر جديد")
                        }
                    }
                }
            }
        }

        // Step cards
        itemsIndexed(
            items = scripts,
            key = { _, item -> item.id },
        ) { index, step ->
            ScriptStepCard(
                index = index,
                totalCount = scripts.size,
                step = step,
                isRunningThis = runningStepId == step.id,
                onToggleEnabled = { onToggleEnabled(step.id, it) },
                onMoveUp = { onMoveStep(index, true) },
                onMoveDown = { onMoveStep(index, false) },
                onEdit = { editingStep = step },
                onDuplicate = { onDuplicateStep(step) },
                onDelete = { deletingStep = step },
            )
        }

        // Live preview execution log
        item {
            AnimatedVisibility(visible = scriptLog.isNotEmpty()) {
                SectionCard(
                    title = "سجل المعاينة",
                    icon = Icons.AutoMirrored.Rounded.Notes,
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            scriptLog.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }

    // Add Step Dialog
    if (showAddDialog) {
        ScriptStepEditorDialog(
            dialogTitle = "إضافة أمر جديد",
            initialStep = null,
            onDismiss = { showAddDialog = false },
            onSave = { title, type, durationMs, note ->
                onAddStep(title, type, durationMs, note)
                showAddDialog = false
            },
        )
    }

    // Edit Step Dialog
    editingStep?.let { step ->
        ScriptStepEditorDialog(
            dialogTitle = "تعديل الأمر",
            initialStep = step,
            onDismiss = { editingStep = null },
            onSave = { title, type, durationMs, note ->
                onUpdateStep(
                    step.copy(
                        title = title.ifBlank { type.labelAr },
                        type = type,
                        durationMs = durationMs,
                        note = note,
                    ),
                )
                editingStep = null
            },
        )
    }

    // Delete Confirm Dialog
    deletingStep?.let { step ->
        ConfirmActionDialog(
            title = "حذف الأمر؟",
            message = "هل تريد حذف «${step.title}» من قائمة الأوامر؟",
            confirmText = "حذف",
            destructive = true,
            onConfirm = {
                onDeleteStep(step.id)
                deletingStep = null
            },
            onDismiss = { deletingStep = null },
        )
    }

    // JSON Export/Import Dialog
    if (showJsonDialog) {
        ScriptJsonDialog(
            isImport = jsonDialogModeIsImport,
            initialJson = if (jsonDialogModeIsImport) "" else onExportJson(),
            onCopy = onCopyJson,
            onImport = { raw ->
                if (onImportJson(raw)) {
                    showJsonDialog = false
                }
            },
            onDismiss = { showJsonDialog = false },
        )
    }
}

@Composable
private fun ScriptStepCard(
    index: Int,
    totalCount: Int,
    step: ScriptStep,
    isRunningThis: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isRunningThis -> MaterialTheme.colorScheme.primary
            step.enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        },
        label = "stepBorder",
    )

    val containerColor by animateColorAsState(
        targetValue = if (isRunningThis) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "stepContainer",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(if (isRunningThis) 2.dp else 1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (step.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = stepIconFor(step.type),
                            contentDescription = null,
                            tint = if (step.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${index + 1}. ${step.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (step.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${step.type.labelAr} • ${TimerFormatter.formatCompactDuration(step.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = step.enabled,
                    onCheckedChange = onToggleEnabled,
                )
            }

            if (step.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = step.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMoveUp, enabled = index > 0) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "تحريك للأعلى", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "تحريك للأسفل", modifier = Modifier.size(18.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف",
                            tint = StatusError,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptStepEditorDialog(
    dialogTitle: String,
    initialStep: ScriptStep?,
    onDismiss: () -> Unit,
    onSave: (String, ScriptStepType, Long, String) -> Unit,
) {
    var title by remember { mutableStateOf(initialStep?.title ?: "") }
    var type by remember { mutableStateOf(initialStep?.type ?: ScriptStepType.HIGHLIGHT_CIRCLE) }
    var durationText by remember { mutableStateOf((initialStep?.durationMs ?: 1000L).toString()) }
    var note by remember { mutableStateOf(initialStep?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(dialogTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الأمر") },
                    placeholder = { Text(type.labelAr) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "نوع الأمر",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScriptStepType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(option.labelAr, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                }

                Text(
                    text = type.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { raw -> durationText = raw.filter { it.isDigit() }.take(7) },
                    label = { Text("المدة (بالميلي ثانية)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ms = (durationText.toLongOrNull() ?: 1000L).coerceIn(100L, 86_400_000L)
                    onSave(title, type, ms, note)
                },
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("حفظ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}

@Composable
private fun ScriptJsonDialog(
    isImport: Boolean,
    initialJson: String,
    onCopy: () -> Unit,
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var content by remember { mutableStateOf(initialJson) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (isImport) "استيراد أوامر JSON" else "تصدير أوامر JSON",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            OutlinedTextField(
                value = content,
                onValueChange = { if (isImport) content = it },
                readOnly = !isImport,
                label = { Text(if (isImport) "الصق نص JSON هنا" else "بيانات الأوامر المحفوظة") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(14.dp),
                minLines = 6,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            if (isImport) {
                Button(
                    onClick = { onImport(content) },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("استيراد", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onCopy,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        },
    )
}

private fun stepIconFor(type: ScriptStepType): ImageVector = when (type) {
    ScriptStepType.DELAY -> Icons.Rounded.Schedule
    ScriptStepType.HIGHLIGHT_CIRCLE -> Icons.Rounded.RadioButtonUnchecked
    ScriptStepType.HIGHLIGHT_SQUARE -> Icons.Rounded.CropSquare
    ScriptStepType.START_TIMER -> Icons.Rounded.Timer
    ScriptStepType.NOTE -> Icons.AutoMirrored.Rounded.Notes
    ScriptStepType.PULSE_BOTH -> Icons.Rounded.AutoAwesome
}
