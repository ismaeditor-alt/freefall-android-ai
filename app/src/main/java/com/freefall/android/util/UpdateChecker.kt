package com.freefall.android.util

import com.freefall.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class UpdateCheckResult(
    val currentVersion: String,
    val latestVersion: String?,
    val updateAvailable: Boolean,
    val downloadUrl: String?,
    val message: String
)

/**
 * Checks GitHub Releases for newer APK versions so users on Android
 * can update directly without a computer.
 */
object UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(repoOwnerAndName: String = "ismaeditor-alt/freefall-android-ai"): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val current = BuildConfig.VERSION_NAME
            runCatching {
                val request = Request.Builder()
                    .url("https://api.github.com/repos/$repoOwnerAndName/releases/latest")
                    .header("Accept", "application/vnd.github+json")
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext UpdateCheckResult(
                            currentVersion = current,
                            latestVersion = null,
                            updateAvailable = false,
                            downloadUrl = null,
                            message = "Tiada keluaran baharu ditemui (HTTP ${resp.code}). Versi semasa: v$current"
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(body).jsonObject
                    val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v") ?: current
                    val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull
                    val apkUrl = obj["assets"]?.jsonArray
                        ?.map { it.jsonObject }
                        ?.firstOrNull { asset ->
                            asset["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk") == true
                        }
                        ?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                        ?: htmlUrl

                    val hasUpdate = tag != current.substringBefore("-")
                    UpdateCheckResult(
                        currentVersion = current,
                        latestVersion = tag,
                        updateAvailable = hasUpdate,
                        downloadUrl = apkUrl,
                        message = if (hasUpdate) "Versi baharu v$tag tersedia untuk dimuat turun!" else "Anda menggunakan versi terkini (v$current)."
                    )
                }
            }.getOrElse { e ->
                UpdateCheckResult(
                    currentVersion = current,
                    latestVersion = null,
                    updateAvailable = false,
                    downloadUrl = null,
                    message = "Gagal menyemak kemas kini: ${e.message}"
                )
            }
        }
}
