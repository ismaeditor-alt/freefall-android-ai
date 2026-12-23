package com.freefall.android

import com.freefall.android.ai.AiRequestConfig
import com.freefall.android.ai.LocalOnDeviceProvider
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.OperationMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalOnDeviceProviderTest {

    private val provider = LocalOnDeviceProvider()
    private val malayConfig = AiRequestConfig(
        provider = AiProviderType.LOCAL_ON_DEVICE,
        model = "freefall-local-ms-en-v1",
        apiKey = "",
        baseUrl = "",
        language = AssistantLanguage.MALAY,
        mode = OperationMode.DRIVE
    )

    @Test
    fun parsesMalayMultiStepVoiceCommand() = runTest {
        val plan = provider.planActions(
            userCommand = "Buka Chrome kemudian tatal ke bawah",
            screenSnapshot = null,
            config = malayConfig
        )
        assertEquals(2, plan.steps.size)
        assertEquals(ActionType.OPEN_APP, plan.steps[0].type)
        assertEquals("com.android.chrome", plan.steps[0].packageName)
        assertEquals(ActionType.SCROLL_DOWN, plan.steps[1].type)
    }

    @Test
    fun parsesEnglishAndMalayCommands() = runTest {
        val findFilePlan = provider.planActions("Cari fail invois", null, malayConfig)
        assertEquals(ActionType.FIND_FILE, findFilePlan.steps.first().type)

        val typePlan = provider.planActions("Taip Selamat pagi Malaysia", null, malayConfig)
        assertEquals(ActionType.TYPE_TEXT, typePlan.steps.first().type)
        assertEquals("Selamat pagi Malaysia", typePlan.steps.first().inputText)

        val webPlan = provider.planActions("Layari google.com", null, malayConfig)
        assertEquals(ActionType.OPEN_URL, webPlan.steps.first().type)
        assertTrue(webPlan.steps.first().inputText!!.startsWith("https://"))
    }
}
