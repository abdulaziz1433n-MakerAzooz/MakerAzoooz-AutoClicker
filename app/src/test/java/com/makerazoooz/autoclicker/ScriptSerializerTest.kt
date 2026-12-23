package com.makerazoooz.autoclicker

import com.makerazoooz.autoclicker.data.model.ScriptStep
import com.makerazoooz.autoclicker.data.model.ScriptStepType
import com.makerazoooz.autoclicker.data.script.ScriptSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptSerializerTest {

    @Test
    fun roundTrip_preservesStepsAndFields() {
        val input = listOf(
            ScriptStep("id-1", "اختبار الدائرة", ScriptStepType.HIGHLIGHT_CIRCLE, 1250L, "ملاحظة", true),
            ScriptStep("id-2", "انتظار", ScriptStepType.DELAY, 500L, "", false),
        )

        val json = ScriptSerializer.toJson(input)
        val result = ScriptSerializer.fromJson(json)
        assertTrue(result.isSuccess)
        val output = result.getOrThrow()
        assertEquals(2, output.size)
        assertEquals(input[0], output[0])
        assertEquals(input[1], output[1])
    }

    @Test
    fun fromJson_invalidPayload_returnsFailure() {
        val result = ScriptSerializer.fromJson("{not valid json")
        assertTrue(result.isFailure)
    }

    @Test
    fun fromJson_emptyString_returnsEmptyList() {
        val result = ScriptSerializer.fromJson("   ")
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun fromJson_unknownType_fallsBackToNote() {
        val json = """{"steps":[{"id":"x","title":"عنصر","type":"UNKNOWN_TYPE","durationMs":300,"enabled":true}]}"""
        val result = ScriptSerializer.fromJson(json)
        assertTrue(result.isSuccess)
        assertEquals(ScriptStepType.NOTE, result.getOrThrow().first().type)
    }

    @Test
    fun defaultSteps_areNonEmptyAndEnabled() {
        val defaults = ScriptSerializer.defaultSteps()
        assertTrue(defaults.isNotEmpty())
        assertTrue(defaults.all { it.enabled })
    }
}
