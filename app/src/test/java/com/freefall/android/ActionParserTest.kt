package com.freefall.android

import com.freefall.android.ai.ActionPlanParser
import com.freefall.android.data.model.ActionType
import org.junit.Assert.assertEquals
import org.junit.Test

class ActionParserTest {

    @Test
    fun parsesFencedJsonPlanCorrectly() {
        val raw = """
            ```json
            {
              "intentSummary": "Buka tetapan",
              "assistantReply": "Saya akan membuka Tetapan sekarang.",
              "confidence": 0.95,
              "steps": [
                {
                  "stepIndex": 1,
                  "type": "OPEN_APP",
                  "targetText": "Settings",
                  "packageName": "com.android.settings",
                  "description": "Buka Tetapan",
                  "expectedOutcome": "Aplikasi Tetapan dibuka"
                }
              ]
            }
            ```
        """.trimIndent()

        val plan = ActionPlanParser.parseOrFallback(raw, "Gemini", "Buka tetapan")
        assertEquals("Buka tetapan", plan.intentSummary)
        assertEquals(1, plan.steps.size)
        assertEquals(ActionType.OPEN_APP, plan.steps[0].type)
        assertEquals("com.android.settings", plan.steps[0].packageName)
    }

    @Test
    fun fallsBackGracefullyOnPlainTextReply() {
        val plan = ActionPlanParser.parseOrFallback("Halo! Bagaimana saya boleh bantu?", "Ollama", "Halo")
        assertEquals(1, plan.steps.size)
        assertEquals(ActionType.SPEAK_RESPONSE, plan.steps[0].type)
    }
}
