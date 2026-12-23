package com.makerazoooz.autoclicker.data.script

import com.makerazoooz.autoclicker.data.model.ScriptStep
import com.makerazoooz.autoclicker.data.model.ScriptStepType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object ScriptSerializer {

    fun toJson(steps: List<ScriptStep>): String {
        val array = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject().apply {
                put("id", step.id)
                put("title", step.title)
                put("type", step.type.name)
                put("durationMs", step.durationMs.coerceAtLeast(0L))
                put("note", step.note)
                put("enabled", step.enabled)
            }
            array.put(obj)
        }
        return JSONObject().apply {
            put("app", "MakerAzoooz Auto Clicker")
            put("version", 1)
            put("steps", array)
        }.toString(2)
    }

    fun fromJson(rawJson: String): Result<List<ScriptStep>> {
        return runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return@runCatching emptyList()

            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("steps")
                    ?: throw IllegalArgumentException("تنسيق الملف غير صالح: قائمة الأوامر غير موجودة.")
            }

            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val typeName = obj.optString("type", ScriptStepType.NOTE.name)
                    val type = ScriptStepType.entries.firstOrNull { it.name == typeName }
                        ?: ScriptStepType.NOTE
                    val title = obj.optString("title").ifBlank { type.labelAr }
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val durationMs = obj.optLong("durationMs", 1000L).coerceIn(0L, 86_400_000L)
                    val note = obj.optString("note", "")
                    val enabled = obj.optBoolean("enabled", true)

                    add(
                        ScriptStep(
                            id = id,
                            title = title,
                            type = type,
                            durationMs = durationMs,
                            note = note,
                            enabled = enabled,
                        ),
                    )
                }
            }
        }
    }

    fun defaultSteps(): List<ScriptStep> = listOf(
        ScriptStep(
            id = "step-1",
            title = "تهيئة الأدوات العائمة",
            type = ScriptStepType.NOTE,
            durationMs = 600L,
            note = "بداية معاينة التسلسل المرئي داخل التطبيق فقط",
            enabled = true,
        ),
        ScriptStep(
            id = "step-2",
            title = "إبراز الدائرة العائمة",
            type = ScriptStepType.HIGHLIGHT_CIRCLE,
            durationMs = 1200L,
            note = "وميض سماوي للتأكد من موضع الدائرة",
            enabled = true,
        ),
        ScriptStep(
            id = "step-3",
            title = "انتظار قصير",
            type = ScriptStepType.DELAY,
            durationMs = 800L,
            note = "فاصل زمني مخصص قبل الخطوة التالية",
            enabled = true,
        ),
        ScriptStep(
            id = "step-4",
            title = "إبراز المربع العائم",
            type = ScriptStepType.HIGHLIGHT_SQUARE,
            durationMs = 1200L,
            note = "تأثير بصري على المربع العائم",
            enabled = true,
        ),
        ScriptStep(
            id = "step-5",
            title = "نبض متزامن للأداتين",
            type = ScriptStepType.PULSE_BOTH,
            durationMs = 1500L,
            note = "إنهاء التسلسل بعرض متزامن",
            enabled = true,
        ),
    )
}
