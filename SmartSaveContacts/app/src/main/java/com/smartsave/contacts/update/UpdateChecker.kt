package com.smartsave.contacts.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.smartsave.contacts.BuildConfig
import com.smartsave.contacts.data.prefs.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateInfo(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val sha256Url: String?,
)


sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data class Available(
        val info: UpdateInfo,
    ) : UpdateState

    data class Downloading(
        val info: UpdateInfo,
        val percent: Int,
    ) : UpdateState

    data class NeedsInstallPermission(
        val file: File,
    ) : UpdateState

    data class Error(
        val message: String,
    ) : UpdateState
}

/**
 * Self-update from the public GitHub Releases of [UpdateChecker.REPO].
 *
 * That repository is public and holds nothing but release binaries, so reading it
 * needs NO token and none is shipped in the APK. The upload token lives only on the
 * developer machine (tools/.github_token) and is scoped to that one repository.
 *
 * Android never allows a silent install: after the download the system installer
 * asks the user to confirm, and it only accepts an APK signed with the same key
 * as the installed app.
 */
@Singleton
class UpdateChecker
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val userPreferences: UserPreferences,
    ) {
        private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
        val state: StateFlow<UpdateState> = _state.asStateFlow()

        /** Checks at most once per [AUTO_CHECK_INTERVAL_MS] unless [force]d. */
        suspend fun checkIfDue(force: Boolean = false) {
            if (!force) {
                if (!userPreferences.isAutoUpdateCheckEnabled()) return
                if (System.currentTimeMillis() - userPreferences.getLastUpdateCheck() < AUTO_CHECK_INTERVAL_MS) return
            }
            check(silentWhenCurrent = !force)
        }

        suspend fun check(silentWhenCurrent: Boolean = false) {
            if (_state.value is UpdateState.Downloading) return
            _state.value = UpdateState.Checking
            val result = runCatching { fetchLatest() }
            userPreferences.setLastUpdateCheck(System.currentTimeMillis())
            _state.value =
                result.fold(
                    onSuccess = { info ->
                        when {
                            info != null && isNewer(info.versionName, BuildConfig.VERSION_NAME) -> UpdateState.Available(info)
                            silentWhenCurrent -> UpdateState.Idle
                            else -> UpdateState.UpToDate
                        }
                    },
                    onFailure = { if (silentWhenCurrent) UpdateState.Idle else UpdateState.Error(it.message ?: it.javaClass.simpleName) },
                )
        }

        /** Downloads the APK, verifies its checksum when one is published, then opens the installer. */
        suspend fun downloadAndInstall(info: UpdateInfo) {
            _state.value = UpdateState.Downloading(info, 0)
            val outcome =
                runCatching {
                    val file = download(info)
                    verifyChecksum(file, info)
                    file
                }
            outcome
                .onSuccess { launchInstall(it) }
                .onFailure { _state.value = UpdateState.Error(it.message ?: it.javaClass.simpleName) }
        }

        /** Called after the user granted "install unknown apps" and came back. */
        fun retryInstall() {
            val pending = _state.value as? UpdateState.NeedsInstallPermission ?: return
            launchInstall(pending.file)
        }

        fun dismiss() {
            _state.value = UpdateState.Idle
        }

        private fun launchInstall(file: File) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                _state.value = UpdateState.NeedsInstallPermission(file)
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                return
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            _state.value = UpdateState.Idle
        }

        private suspend fun fetchLatest(): UpdateInfo? =
            withContext(Dispatchers.IO) {
                val conn = open("https://api.github.com/repos/$REPO/releases/latest")
                try {
                    // 404 = repository has no release yet: not an error, just nothing to update to.
                    if (conn.responseCode == 404) return@withContext null
                    if (conn.responseCode !in 200..299) error("GitHub HTTP ${conn.responseCode}")
                    parseRelease(conn.inputStream.bufferedReader().use { it.readText() })
                } finally {
                    conn.disconnect()
                }
            }

        private suspend fun download(info: UpdateInfo): File =
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val target = File(dir, "update-${info.versionName}.apk")
                val conn = open(info.apkUrl, accept = "application/octet-stream")
                try {
                    if (conn.responseCode !in 200..299) error("Unduh gagal (HTTP ${conn.responseCode})")
                    val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
                    var done = 0L
                    var lastPercent = -1
                    conn.inputStream.use { input ->
                        target.outputStream().use { out ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                out.write(buffer, 0, n)
                                done += n
                                val percent = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    _state.value = UpdateState.Downloading(info, percent)
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
                target
            }

        private suspend fun verifyChecksum(
            file: File,
            info: UpdateInfo,
        ) = withContext(Dispatchers.IO) {
            val url = info.sha256Url ?: return@withContext
            val expected =
                open(url, accept = "application/octet-stream").let { conn ->
                    try {
                        conn.inputStream.bufferedReader().use { it.readText() }
                    } finally {
                        conn.disconnect()
                    }
                }.trim().substringBefore(' ').lowercase()
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (expected.isNotEmpty() && expected != actual) {
                file.delete()
                error("Checksum APK tidak cocok, pembaruan dibatalkan.")
            }
        }

        private fun open(
            url: String,
            accept: String = "application/vnd.github+json",
        ): HttpURLConnection =
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "SmartSaveContacts/${BuildConfig.VERSION_NAME}")
            }

        companion object {
            const val REPO = "FaraCrea/SmartSaveContact_Release"
            private const val AUTO_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000

            /** Picks the APK built for this flavor, e.g. `SmartSave-full-v1.2.0.apk`. */
            fun parseRelease(
                json: String,
                flavor: String = BuildConfig.FLAVOR,
            ): UpdateInfo? {
                val root = JSONObject(json)
                if (root.optBoolean("draft") || root.optBoolean("prerelease")) return null
                val tag = root.optString("tag_name").ifBlank { return null }
                val assets = root.optJSONArray("assets") ?: return null
                var apk: JSONObject? = null
                val sums = HashMap<String, String>()
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    if (name.endsWith(".apk") && name.contains(flavor, ignoreCase = true)) apk = a
                    if (name.endsWith(".sha256")) sums[name.removeSuffix(".sha256")] = a.optString("browser_download_url")
                }
                val chosen = apk ?: return null
                return UpdateInfo(
                    versionName = tag.removePrefix("v").removePrefix("V"),
                    notes = root.optString("body").trim(),
                    apkUrl = chosen.getString("browser_download_url"),
                    apkSizeBytes = chosen.optLong("size", 0L),
                    sha256Url = sums[chosen.optString("name")],
                )
            }

            /** Numeric dotted-version comparison; suffixes such as "-full" are ignored. */
            fun isNewer(
                candidate: String,
                current: String,
            ): Boolean {
                fun parts(v: String) = v.substringBefore('-').split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
                val a = parts(candidate)
                val b = parts(current)
                for (i in 0 until maxOf(a.size, b.size)) {
                    val x = a.getOrElse(i) { 0 }
                    val y = b.getOrElse(i) { 0 }
                    if (x != y) return x > y
                }
                return false
            }
        }
    }
