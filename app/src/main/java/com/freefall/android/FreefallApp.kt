package com.freefall.android

import android.app.Application
import com.freefall.android.ai.AiEngineRouter
import com.freefall.android.automation.AutomationEngine
import com.freefall.android.data.db.AutomationRoutineEntity
import com.freefall.android.data.db.FreefallDatabase
import com.freefall.android.data.prefs.PreferencesRepository
import com.freefall.android.data.security.KeystoreManager
import com.freefall.android.voice.VoiceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FreefallApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: FreefallDatabase
        private set
    lateinit var keystoreManager: KeystoreManager
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var aiRouter: AiEngineRouter
        private set
    lateinit var automationEngine: AutomationEngine
        private set
    lateinit var voiceEngine: VoiceEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = FreefallDatabase.getInstance(this)
        keystoreManager = KeystoreManager(this)
        preferencesRepository = PreferencesRepository(this)
        aiRouter = AiEngineRouter(keystoreManager)

        voiceEngine = VoiceEngine(
            context = this,
            onCommandRecognized = { command ->
                appScope.launch {
                    val settings = preferencesRepository.settingsFlow.first()
                    automationEngine.runCommand(command, settings)
                }
            }
        )

        automationEngine = AutomationEngine(
            aiRouter = aiRouter,
            taskDao = database.taskDao(),
            onSpeak = { text -> voiceEngine.speak(text) }
        )

        seedDefaultRoutines()
    }

    fun triggerEmergencyStop() {
        automationEngine.emergencyStop()
        voiceEngine.stopListening()
        voiceEngine.stopTts()
    }

    private fun seedDefaultRoutines() {
        appScope.launch {
            val existing = database.routineDao().observeRoutines().first()
            if (existing.isEmpty()) {
                val defaults = listOf(
                    AutomationRoutineEntity(
                        title = "Buka Chrome & Tatal Berita",
                        voiceTrigger = "Buka Chrome kemudian tatal ke bawah",
                        commandPrompt = "Buka Chrome kemudian tatal ke bawah",
                        preferredMode = "DRIVE"
                    ),
                    AutomationRoutineEntity(
                        title = "Baca Kandungan Skrin Semasa",
                        voiceTrigger = "Baca skrin",
                        commandPrompt = "Baca skrin",
                        preferredMode = "GUIDE"
                    ),
                    AutomationRoutineEntity(
                        title = "Cari Fail Dokumen",
                        voiceTrigger = "Cari fail dokumen",
                        commandPrompt = "Cari fail dokumen",
                        preferredMode = "DRIVE"
                    ),
                    AutomationRoutineEntity(
                        title = "Simulasi Pelayaran Web (Dry Run)",
                        voiceTrigger = "Layari google.com kemudian tatal ke bawah",
                        commandPrompt = "Layari google.com kemudian tatal ke bawah",
                        preferredMode = "DRY_RUN"
                    )
                )
                defaults.forEach { database.routineDao().upsertRoutine(it) }
            }
        }
    }
}
