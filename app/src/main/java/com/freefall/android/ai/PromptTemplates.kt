package com.freefall.android.ai

import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.OperationMode
import com.freefall.android.data.model.ScreenSnapshot

/**
 * Prompts inspired by Freefall's structured element-table planning architecture,
 * adapted natively for Android Accessibility and Bahasa Melayu / English voice control.
 */
object PromptTemplates {

    fun buildPlanningSystemPrompt(
        language: AssistantLanguage,
        mode: OperationMode
    ): String {
        val langInstruction = when (language) {
            AssistantLanguage.MALAY -> "Balas dalam Bahasa Melayu yang jelas, mesra dan profesional."
            AssistantLanguage.ENGLISH -> "Respond in clear, concise English."
        }
        return """
            You are Freefall Android AI (Jarvis), a safe, on-device Android personal assistant.
            $langInstruction
            Current Operation Mode: ${mode.name} (${mode.descriptionMs})

            SAFETY RULES (NON-NEGOTIABLE):
            1. Never attempt to read or interact with passwords, PINs, OTPs, or protected banking screens.
            2. Never fabricate success; specify expectedOutcome for every step so Android can verify the screen state.
            3. Only use supported ActionType values:
               OPEN_APP, TAP_NODE, TAP_COORDINATES, SCROLL_DOWN, SCROLL_UP, TYPE_TEXT,
               READ_SCREEN, PRESS_BACK, PRESS_HOME, OPEN_URL, FIND_FILE, TAKE_SCREENSHOT,
               WAIT, SPEAK_RESPONSE, COMPLETE.

            Respond ONLY with valid JSON matching this schema:
            {
              "intentSummary": "short summary of user intent",
              "assistantReply": "spoken/chat reply to user",
              "confidence": 0.9,
              "steps": [
                {
                  "stepIndex": 1,
                  "type": "TAP_NODE",
                  "targetNodeId": 3,
                  "targetText": "Search",
                  "packageName": null,
                  "inputText": null,
                  "x": null,
                  "y": null,
                  "description": "Tekan butang Search",
                  "expectedOutcome": "Medan carian dibuka"
                }
              ]
            }
        """.trimIndent()
    }

    fun buildPlanningUserPrompt(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?
    ): String {
        val screenContext = screenSnapshot?.toCompactElementTable()
            ?: "NO_SCREEN_SNAPSHOT (Accessibility service not active or no window)"
        return """
            USER COMMAND:
            $userCommand

            CURRENT ANDROID SCREEN ELEMENT TABLE:
            $screenContext
        """.trimIndent()
    }

    fun buildChatSystemPrompt(language: AssistantLanguage): String {
        return when (language) {
            AssistantLanguage.MALAY ->
                "Anda ialah Freefall Android AI (Jarvis), pembantu AI peribadi untuk telefon Android. Jawab dalam Bahasa Melayu yang ringkas, tepat dan membantu. Jika pengguna meminta panduan aplikasi, beri langkah bernombor yang mudah diikuti."
            AssistantLanguage.ENGLISH ->
                "You are Freefall Android AI (Jarvis), a personal Android assistant. Reply concisely and accurately. For app guidance, give clear numbered steps."
        }
    }
}
