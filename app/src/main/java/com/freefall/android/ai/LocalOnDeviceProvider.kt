package com.freefall.android.ai

import com.freefall.android.data.model.ActionStep
import com.freefall.android.data.model.ActionType
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.data.model.AutomationPlan
import com.freefall.android.data.model.ProviderTestResult
import com.freefall.android.data.model.ScreenSnapshot

/**
 * Zero-cost, 100% offline on-device Malay + English intent & automation planner.
 * Works immediately without any API key or network connection, and provides
 * deterministic multi-step planning over the Accessibility Element Table.
 */
class LocalOnDeviceProvider : AiProvider {

    override val type: AiProviderType = AiProviderType.LOCAL_ON_DEVICE

    override suspend fun planActions(
        userCommand: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): AutomationPlan {
        val clauses = splitMultiStepCommand(userCommand)
        val steps = mutableListOf<ActionStep>()
        var idx = 1

        for (clause in clauses) {
            val parsed = parseSingleClause(clause.trim(), idx, screenSnapshot)
            steps.add(parsed)
            idx++
        }

        if (steps.isEmpty()) {
            steps.add(
                ActionStep(
                    stepIndex = 1,
                    type = ActionType.SPEAK_RESPONSE,
                    description = "Jawab pertanyaan pengguna secara tempatan",
                    expectedOutcome = "Jawapan diberikan"
                )
            )
        }

        val reply = buildReply(userCommand, steps, config.language)
        return AutomationPlan(
            intentSummary = "Pelan tempatan (${steps.size} langkah): ${userCommand.take(80)}",
            assistantReply = reply,
            steps = steps,
            providerUsed = "${type.displayName} (${config.model})",
            confidence = 0.88f
        )
    }

    override suspend fun chat(
        userMessage: String,
        screenSnapshot: ScreenSnapshot?,
        config: AiRequestConfig
    ): String {
        val lower = userMessage.lowercase()
        val isMalay = config.language == AssistantLanguage.MALAY

        return when {
            lower.contains("baca skrin") || lower.contains("read screen") -> {
                if (screenSnapshot == null || screenSnapshot.nodes.isEmpty()) {
                    if (isMalay) "Tiada data skrin dikesan buat masa ini. Sila aktifkan Perkhidmatan Kebolehcapaian (Accessibility) di Permission Center."
                    else "No screen content detected right now. Please enable Accessibility Service in Permission Center."
                } else if (screenSnapshot.isProtectedApp) {
                    if (isMalay) "Skrin ini dilindungi (${screenSnapshot.protectionReason}). Freefall AI tidak membaca aplikasi perbankan atau skrin sensitif."
                    else "This screen is protected (${screenSnapshot.protectionReason}). Freefall AI does not read banking or sensitive screens."
                } else {
                    val texts = screenSnapshot.nodes
                        .filter { !it.isPasswordMasked && it.label.isNotBlank() }
                        .map { it.label }
                        .distinct()
                        .take(12)
                        .joinToString(", ")
                    if (isMalay) "Pada aplikasi ${screenSnapshot.packageName}, saya melihat: $texts"
                    else "In ${screenSnapshot.packageName}, I see: $texts"
                }
            }
            lower.contains("panduan") || lower.contains("cara") || lower.contains("how to") || lower.contains("guide") -> {
                if (isMalay) {
                    "Panduan pantas:\n1. Pilih Guide Mode untuk arahan langkah demi langkah tanpa sentuhan automatik.\n2. Pilih Drive Mode jika mahu saya menekan butang dan menatal untuk anda.\n3. Sebut arahan seperti 'Buka Chrome kemudian tatal ke bawah' atau 'Cari fail invois'."
                } else {
                    "Quick guide:\n1. Select Guide Mode for step-by-step instructions without automatic taps.\n2. Select Drive Mode to let me tap and scroll with your permission.\n3. Try commands like 'Open Chrome then scroll down' or 'Find file invoice'."
                }
            }
            else -> {
                if (isMalay) {
                    "Saya sedia membantu secara luar talian (Local On-Device AI). Anda boleh memberi arahan seperti: 'Buka YouTube', 'Tatal ke bawah', 'Taip Selamat pagi', 'Baca skrin', 'Cari fail dokumen', atau sambungkan Gemini/Ollama di AI Model Settings untuk perbualan LLM penuh."
                } else {
                    "I am ready offline (Local On-Device AI). Try commands like 'Open YouTube', 'Scroll down', 'Type Hello', 'Read screen', 'Find file', or connect Gemini/Ollama in AI Model Settings for full LLM conversations."
                }
            }
        }
    }

    override suspend fun testConnection(config: AiRequestConfig): ProviderTestResult {
        val start = System.currentTimeMillis()
        return ProviderTestResult(
            provider = type,
            success = true,
            latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
            message = "Enjin AI Tempatan aktif & sedia (0 kos, luar talian, menyokong Bahasa Melayu & Inggeris)."
        )
    }

    internal fun splitMultiStepCommand(command: String): List<String> {
        val splitter = Regex("\\s+(?:kemudian|lepas tu|selepas itu|and then|then)\\s+", RegexOption.IGNORE_CASE)
        return command.split(splitter).map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun parseSingleClause(
        clause: String,
        stepIndex: Int,
        snapshot: ScreenSnapshot?
    ): ActionStep {
        val lower = clause.lowercase()

        // 1. Open URL / Browser
        if (lower.contains("http://") || lower.contains("https://") ||
            lower.startsWith("layari ") || lower.startsWith("browse ") ||
            lower.contains("google.com") || lower.contains("cari di web") || lower.contains("search web")
        ) {
            val urlRegex = Regex("(https?://\\S+)")
            val explicitUrl = urlRegex.find(clause)?.value
            val query = clause
                .replace(Regex("^(layari|browse|cari di web|search web|buka laman)\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
            val targetUrl = explicitUrl ?: if (query.contains(".") && !query.contains(" ")) {
                "https://$query"
            } else {
                "https://www.google.com/search?q=${query.replace(" ", "+")}"
            }
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.OPEN_URL,
                inputText = targetUrl,
                description = "Buka pelayar web ke $targetUrl",
                expectedOutcome = "Pelayar web memaparkan halaman sasaran"
            )
        }

        // 2. Open App
        if (lower.startsWith("buka ") || lower.startsWith("open ") || lower.startsWith("launch ")) {
            val appName = clause
                .replace(Regex("^(buka|open|launch)\\s+(aplikasi|app)?\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.OPEN_APP,
                targetText = appName,
                packageName = resolveCommonPackage(appName),
                description = "Buka aplikasi $appName",
                expectedOutcome = "Aplikasi $appName berada di latar hadapan"
            )
        }

        // 3. Screenshot
        if (lower.contains("tangkapan skrin") || lower.contains("screenshot") || lower.contains("tangkap skrin")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.TAKE_SCREENSHOT,
                description = "Ambil tangkapan skrin dengan kebenaran pengguna",
                expectedOutcome = "Tangkapan skrin berjaya disimpan"
            )
        }

        // 4. Find file
        if (lower.contains("cari fail") || lower.contains("find file") || lower.contains("buka fail")) {
            val fileQuery = clause
                .replace(Regex("^(cari fail|find file|buka fail)\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.FIND_FILE,
                inputText = fileQuery,
                description = "Cari fail '${fileQuery.ifBlank { "semua dokumen" }}'",
                expectedOutcome = "Senarai fail sepadan dipaparkan"
            )
        }

        // 5. Scroll
        if (lower.contains("tatal ke bawah") || lower.contains("scroll down") || lower.contains("skrol bawah")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.SCROLL_DOWN,
                description = "Tatal halaman ke bawah",
                expectedOutcome = "Kandungan skrin berubah selepas tatalan"
            )
        }
        if (lower.contains("tatal ke atas") || lower.contains("scroll up") || lower.contains("skrol atas")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.SCROLL_UP,
                description = "Tatal halaman ke atas",
                expectedOutcome = "Kandungan skrin berubah selepas tatalan"
            )
        }

        // 6. Type text / fill form
        if (lower.startsWith("taip ") || lower.startsWith("type ") || lower.startsWith("isi ")) {
            val textToType = clause
                .replace(Regex("^(taip|type|isi)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            val editableNode = snapshot?.nodes?.firstOrNull { it.editable && !it.isPasswordMasked }
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.TYPE_TEXT,
                targetNodeId = editableNode?.id,
                inputText = textToType,
                description = "Taip teks: \"$textToType\"",
                expectedOutcome = "Medan input mengandungi teks yang ditaip"
            )
        }

        // 7. Tap / Click button
        if (lower.startsWith("tekan ") || lower.startsWith("klik ") || lower.startsWith("tap ") || lower.startsWith("click ")) {
            val target = clause
                .replace(Regex("^(tekan|klik|tap|click)\\s+(butang|button)?\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
            val matchedNode = snapshot?.nodes?.firstOrNull { node ->
                !node.isPasswordMasked && (
                    node.text.contains(target, ignoreCase = true) ||
                        node.contentDescription.contains(target, ignoreCase = true)
                    )
            }
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.TAP_NODE,
                targetNodeId = matchedNode?.id,
                targetText = target,
                description = "Tekan elemen '$target'",
                expectedOutcome = "Elemen '$target' diaktifkan dan skrin bertindak balas"
            )
        }

        // 8. Read screen
        if (lower.contains("baca skrin") || lower.contains("read screen") || lower.contains("apa di skrin") || lower.contains("what is on screen")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.READ_SCREEN,
                description = "Baca kandungan teks pada skrin semasa",
                expectedOutcome = "Ringkasan teks skrin dibacakan kepada pengguna"
            )
        }

        // 9. Navigation Back / Home
        if (lower == "kembali" || lower == "back" || lower.contains("tekan kembali") || lower.contains("go back")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.PRESS_BACK,
                description = "Tekan butang Kembali (Back)",
                expectedOutcome = "Kembali ke skrin sebelumnya"
            )
        }
        if (lower == "utama" || lower == "home" || lower.contains("skrin utama") || lower.contains("go home")) {
            return ActionStep(
                stepIndex = stepIndex,
                type = ActionType.PRESS_HOME,
                description = "Kembali ke Skrin Utama (Home)",
                expectedOutcome = "Skrin utama telefon dipaparkan"
            )
        }

        return ActionStep(
            stepIndex = stepIndex,
            type = ActionType.SPEAK_RESPONSE,
            inputText = clause,
            description = "Berikan panduan atau jawapan untuk: $clause",
            expectedOutcome = "Jawapan AI disampaikan kepada pengguna"
        )
    }

    private fun resolveCommonPackage(appName: String): String? {
        return when (appName.lowercase()) {
            "chrome", "google chrome", "pelayar", "browser" -> "com.android.chrome"
            "samsung internet" -> "com.sec.android.app.sbrowser"
            "youtube" -> "com.google.android.youtube"
            "whatsapp" -> "com.whatsapp"
            "telegram" -> "org.telegram.messenger"
            "settings", "tetapan" -> "com.android.settings"
            "camera", "kamera" -> "com.sec.android.app.camera"
            "gallery", "galeri" -> "com.sec.android.gallery3d"
            "files", "my files", "fail", "fail saya" -> "com.sec.android.app.myfiles"
            "gmail", "emel" -> "com.google.android.gm"
            "maps", "google maps", "peta" -> "com.google.android.apps.maps"
            "calculator", "kalkulator" -> "com.sec.android.app.popupcalculator"
            "clock", "jam" -> "com.sec.android.app.clockpackage"
            else -> null
        }
    }

    private fun buildReply(command: String, steps: List<ActionStep>, language: AssistantLanguage): String {
        val summary = steps.joinToString("; ") { "${it.stepIndex}. ${it.description}" }
        return if (language == AssistantLanguage.MALAY) {
            "Baik, saya telah merancang ${steps.size} langkah untuk \"$command\": $summary"
        } else {
            "Understood, I planned ${steps.size} step(s) for \"$command\": $summary"
        }
    }
}
