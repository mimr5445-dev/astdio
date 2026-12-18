package com.example.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class InstalledAppInfo(
    val versionCode: Int,
    val versionName: String,
    val apkSizeBytes: Long,
    val apkSha256: String?,
    val signingCertSha256: String?,
    val isDebugBuild: Boolean
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(
        val manifest: UpdateManifest,
        val matchingPatch: DeltaPatchInfo?,
        val signatureCompatible: Boolean
    ) : UpdateCheckResult

    data class UpToDate(val latestVersionName: String?) : UpdateCheckResult
    data object NoReleasesYet : UpdateCheckResult
    data class AuthRequired(val releasesPageUrl: String) : UpdateCheckResult
    data class Error(val message: String, val releasesPageUrl: String) : UpdateCheckResult
}

data class PreparedUpdate(
    val apkFile: File,
    val versionName: String,
    val versionCode: Int,
    val usedDeltaPatch: Boolean,
    val downloadedBytes: Long
)

class AppUpdateManager(private val appContext: Context) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Store staged APKs in filesDir (not cacheDir) so Android's freeStorage() cache pruner
    // never evicts the APK while PackageInstaller is staging a self-update.
    val updatesDir: File
        get() = File(appContext.filesDir, UPDATES_DIR_NAME)

    private val legacyCacheDir: File
        get() = File(appContext.cacheDir, UPDATES_DIR_NAME)

    fun getConfiguredRepo(): String =
        prefs.getString(KEY_REPO, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO }

    fun setConfiguredRepo(repo: String) {
        val cleaned = repo.trim().removePrefix("https://github.com/").removeSuffix("/")
        prefs.edit().putString(KEY_REPO, cleaned.ifBlank { DEFAULT_REPO }).apply()
    }

    fun getAccessToken(): String = prefs.getString(KEY_TOKEN, "").orEmpty()

    fun setAccessToken(token: String) {
        val cleaned = token.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_TOKEN).apply()
        } else {
            prefs.edit().putString(KEY_TOKEN, cleaned).apply()
        }
    }

    fun getLastCheckedAt(): Long = prefs.getLong(KEY_LAST_CHECK, 0L)

    fun shouldRunBackgroundCheck(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val last = getLastCheckedAt()
        return (nowMillis - last) >= AUTO_CHECK_INTERVAL_MS
    }

    fun releasesPageUrl(repo: String = getConfiguredRepo()): String =
        "https://github.com/${repo.trim().ifBlank { DEFAULT_REPO }}/releases"

    fun getCachedUpdatesSizeBytes(): Long {
        val current = updatesDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        val legacy = legacyCacheDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        return current + legacy
    }

    fun clearCachedUpdates(): Long {
        var freed = 0L
        listOf(updatesDir, legacyCacheDir).forEach { dir ->
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        val len = file.length()
                        if (runCatching { file.delete() }.getOrDefault(false)) {
                            freed += len
                        }
                    }
                }
            }
        }
        return freed
    }

    /**
     * Deletes legacy `cacheDir/updates/` leftovers and any staged APK whose versionCode is
     * already at or below the currently installed version (e.g., right after an update succeeds).
     */
    fun cleanupInstalledAndLegacyUpdates() {
        runCatching {
            if (legacyCacheDir.isDirectory) {
                legacyCacheDir.deleteRecursively()
            }
            val currentVc = BuildConfig.VERSION_CODE
            val versionRegex = Regex("^update_v(\\d+)\\.apk$")
            updatesDir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                if (file.name.endsWith(".part") || file.name.endsWith(".adpatch")) {
                    file.delete()
                } else {
                    val vc = versionRegex.matchEntire(file.name)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    if (vc != null && vc <= currentVc) {
                        file.delete()
                    }
                }
            }
        }
    }

    /**
     * Verifies the APK archive's package name, versionCode, and signing certificate (when
     * readable by PackageManager) before committing a [PackageInstaller] session.
     * Returns `null` when valid, or an Arabic explanation if incompatible/corrupt.
     */
    fun verifyArchiveBeforeInstall(apkFile: File, installedInfo: InstalledAppInfo): String? {
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            return "ملف التحديث غير موجود. امسح الملفات المؤقتة وأعد التحميل."
        }
        val pm = appContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = runCatching {
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        }.getOrNull() ?: return "تعذر قراءة بيانات ملف التحديث (قد يكون الملف تالفاً أو ناقصاً)."

        if (archiveInfo.packageName != appContext.packageName) {
            return "معرّف الحزمة داخل ملف التحديث لا يطابق التطبيق الحالي (${archiveInfo.packageName})."
        }

        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode < installedInfo.versionCode.toLong()) {
            return "إصدار الملف ($archiveVersionCode) أقدم من الإصدار المثبّت حالياً (${installedInfo.versionCode})."
        }

        val installedCert = installedInfo.signingCertSha256
        if (!installedCert.isNullOrBlank()) {
            val archiveCertBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = archiveInfo.signingInfo
                val sigs = when {
                    signingInfo == null -> {
                        @Suppress("DEPRECATION")
                        archiveInfo.signatures
                    }
                    signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                    else -> signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (archiveCertBytes != null) {
                val archiveCertSha = runCatching {
                    MessageDigest.getInstance("SHA-256").digest(archiveCertBytes)
                        .joinToString(":") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
                }.getOrNull()
                if (!archiveCertSha.isNullOrBlank() &&
                    UpdateManifest.normalizeFingerprint(archiveCertSha) !=
                    UpdateManifest.normalizeFingerprint(installedCert)
                ) {
                    return "بصمة توقيع ملف التحديث تختلف عن النسخة المثبّتة حالياً."
                }
            }
        }
        return null
    }

    fun buildInstallUri(apkFile: File): Uri =
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apkFile)

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    suspend fun inspectInstalledApp(): InstalledAppInfo = withContext(Dispatchers.IO) {
        val sourcePath = appContext.applicationInfo.sourceDir
        val apkFile = sourcePath?.let { File(it) }?.takeIf { it.isFile }
        val apkSize = apkFile?.length() ?: 0L
        val apkSha = apkFile?.let { file ->
            runCatching { DeltaPatcher.sha256(file) }.getOrNull()
        }
        val certSha = readSigningCertSha256()
        InstalledAppInfo(
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME,
            apkSizeBytes = apkSize,
            apkSha256 = apkSha,
            signingCertSha256 = certSha,
            isDebugBuild = BuildConfig.DEBUG
        )
    }

    suspend fun checkForUpdates(installedInfo: InstalledAppInfo): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val repo = getConfiguredRepo()
            val pageUrl = releasesPageUrl(repo)
            if (!UpdateManifest.isValidRepoSlug(repo)) {
                return@withContext UpdateCheckResult.Error(
                    message = "صيغة المستودع غير صحيحة. استخدم الشكل owner/repo.",
                    releasesPageUrl = pageUrl
                )
            }

            val token = getAccessToken().takeIf { it.isNotBlank() }
            val latestUrl = "https://api.github.com/repos/$repo/releases/latest"

            try {
                val latestResp = fetchText(latestUrl, token)
                val releaseJson: JSONObject? = when (latestResp.code) {
                    200 -> JSONObject(latestResp.body)
                    401, 403 -> return@withContext UpdateCheckResult.AuthRequired(pageUrl)
                    404 -> {
                        // Either no published stable release yet, or repo is private without token.
                        val listResp = fetchText(
                            "https://api.github.com/repos/$repo/releases?per_page=8",
                            token
                        )
                        when (listResp.code) {
                            200 -> {
                                val arr = JSONArray(listResp.body)
                                findFirstReleaseWithManifest(arr)
                            }
                            401, 403 -> return@withContext UpdateCheckResult.AuthRequired(pageUrl)
                            404 -> {
                                return@withContext if (token == null) {
                                    UpdateCheckResult.AuthRequired(pageUrl)
                                } else {
                                    UpdateCheckResult.Error(
                                        message = "تعذر العثور على المستودع أو أن الرمز لا يملك صلاحية قراءة المحتوى.",
                                        releasesPageUrl = pageUrl
                                    )
                                }
                            }
                            else -> return@withContext UpdateCheckResult.Error(
                                message = "استجابة غير متوقعة من GitHub (رمز ${listResp.code}).",
                                releasesPageUrl = pageUrl
                            )
                        }
                    }
                    else -> return@withContext UpdateCheckResult.Error(
                        message = "استجابة غير متوقعة من GitHub (رمز ${latestResp.code}).",
                        releasesPageUrl = pageUrl
                    )
                }

                prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()

                if (releaseJson == null) {
                    return@withContext UpdateCheckResult.NoReleasesYet
                }

                val assetsMap = parseAssetsMap(releaseJson)
                val manifestAsset = assetsMap[MANIFEST_FILE_NAME]
                    ?: return@withContext UpdateCheckResult.NoReleasesYet

                val htmlUrl = releaseJson.optString("html_url", pageUrl)
                val manifestResp = if (token != null) {
                    fetchText(manifestAsset.apiUrl, token, accept = "application/octet-stream")
                } else {
                    fetchText(manifestAsset.browserDownloadUrl, null, accept = "*/*")
                }
                if (manifestResp.code != 200) {
                    return@withContext UpdateCheckResult.Error(
                        message = "تعذر قراءة بيانات الإصدار (رمز ${manifestResp.code}).",
                        releasesPageUrl = htmlUrl
                    )
                }

                val manifest = UpdateManifest.parse(
                    jsonText = manifestResp.body,
                    releasePageUrl = htmlUrl,
                    releaseAssetsByName = assetsMap
                )

                if (manifest.versionCode <= installedInfo.versionCode) {
                    return@withContext UpdateCheckResult.UpToDate(manifest.versionName)
                }

                val compatible = manifest.isSignatureCompatible(installedInfo.signingCertSha256)
                val matchingPatch = if (compatible) {
                    manifest.findMatchingPatch(installedInfo.apkSha256)
                } else {
                    null
                }

                UpdateCheckResult.UpdateAvailable(
                    manifest = manifest,
                    matchingPatch = matchingPatch,
                    signatureCompatible = compatible
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val detail = e.javaClass.simpleName + (e.message?.let { ": $it" }.orEmpty())
                UpdateCheckResult.Error(
                    message = "تعذر الاتصال بخادم التحديثات. تحقق من اتصالك بالإنترنت. ($detail)",
                    releasesPageUrl = pageUrl
                )
            } catch (e: Exception) {
                UpdateCheckResult.Error(
                    message = e.localizedMessage ?: "حدث خطأ غير متوقع أثناء فحص التحديثات.",
                    releasesPageUrl = pageUrl
                )
            }
        }

    suspend fun downloadAndPrepareUpdate(
        manifest: UpdateManifest,
        patch: DeltaPatchInfo?,
        onDownloadProgress: (downloaded: Long, total: Long, isDelta: Boolean) -> Unit,
        onVerifying: () -> Unit,
        onPatchProgress: (Float) -> Unit
    ): PreparedUpdate = withContext(Dispatchers.IO) {
        val ctx = currentCoroutineContext()
        val token = getAccessToken().takeIf { it.isNotBlank() }
        val dir = updatesDir.apply { mkdirs() }
        val targetApkFile = File(dir, "update_v${manifest.versionCode}.apk")

        // Reuse already-verified downloaded/reconstructed APK if present.
        if (targetApkFile.isFile) {
            onVerifying()
            val existingSha = runCatching {
                DeltaPatcher.sha256(targetApkFile) { ctx.ensureActive() }
            }.getOrNull()
            if (existingSha != null && existingSha.equals(manifest.apk.sha256, ignoreCase = true)) {
                return@withContext PreparedUpdate(
                    apkFile = targetApkFile,
                    versionName = manifest.versionName,
                    versionCode = manifest.versionCode,
                    usedDeltaPatch = patch != null,
                    downloadedBytes = 0L
                )
            } else {
                runCatching { targetApkFile.delete() }
            }
        }

        // Clean older cached update files to avoid wasting space before downloading.
        clearCachedUpdates()
        dir.mkdirs()

        // Try smart delta patch first if available and base APK is readable.
        val baseApkFile = appContext.applicationInfo.sourceDir?.let { File(it) }?.takeIf { it.isFile }
        if (patch != null && baseApkFile != null) {
            val patchFile = File(dir, "delta_${patch.fromVersionCode}_to_${manifest.versionCode}.adpatch")
            val (browserUrl, apiUrl) = manifest.resolveAssetUrls(patch.fileName, patch.downloadUrl)
            val chosenUrl = if (token != null && apiUrl != null) apiUrl else browserUrl
            val useApiAccept = token != null && apiUrl != null

            val patchedOk = try {
                val downloaded = downloadFileVerified(
                    initialUrl = chosenUrl,
                    destFile = patchFile,
                    expectedSha256 = patch.sha256,
                    token = token,
                    useApiAccept = useApiAccept,
                    fallbackTotalBytes = patch.sizeBytes,
                    onProgress = { dl, total -> onDownloadProgress(dl, total, true) }
                )
                onVerifying()
                onPatchProgress(0f)
                DeltaPatcher.applyPatch(
                    oldFile = baseApkFile,
                    patchFile = patchFile,
                    outFile = targetApkFile,
                    expectedTargetSha256 = manifest.apk.sha256,
                    checkCancelled = { ctx.ensureActive() },
                    onProgress = onPatchProgress
                )
                downloaded
            } catch (e: CancellationException) {
                runCatching { patchFile.delete() }
                runCatching { targetApkFile.delete() }
                throw e
            } catch (_: Exception) {
                // Fall back automatically to full APK if delta download/patch fails.
                runCatching { patchFile.delete() }
                runCatching { targetApkFile.delete() }
                -1L
            } finally {
                runCatching { patchFile.delete() }
            }

            if (patchedOk >= 0L && targetApkFile.isFile) {
                return@withContext PreparedUpdate(
                    apkFile = targetApkFile,
                    versionName = manifest.versionName,
                    versionCode = manifest.versionCode,
                    usedDeltaPatch = true,
                    downloadedBytes = patchedOk
                )
            }
        }

        // Full APK download (initial path or automatic fallback after failed delta).
        val (browserUrl, apiUrl) = manifest.resolveAssetUrls(manifest.apk.fileName, manifest.apk.downloadUrl)
        val chosenUrl = if (token != null && apiUrl != null) apiUrl else browserUrl
        val useApiAccept = token != null && apiUrl != null

        val downloaded = downloadFileVerified(
            initialUrl = chosenUrl,
            destFile = targetApkFile,
            expectedSha256 = manifest.apk.sha256,
            token = token,
            useApiAccept = useApiAccept,
            fallbackTotalBytes = manifest.apk.sizeBytes,
            onProgress = { dl, total -> onDownloadProgress(dl, total, false) }
        )
        onVerifying()

        PreparedUpdate(
            apkFile = targetApkFile,
            versionName = manifest.versionName,
            versionCode = manifest.versionCode,
            usedDeltaPatch = false,
            downloadedBytes = downloaded
        )
    }

    private fun findFirstReleaseWithManifest(releases: JSONArray): JSONObject? {
        for (i in 0 until releases.length()) {
            val obj = releases.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val assets = parseAssetsMap(obj)
            if (assets.containsKey(MANIFEST_FILE_NAME)) {
                return obj
            }
        }
        return null
    }

    private fun parseAssetsMap(release: JSONObject): Map<String, GitHubReleaseAsset> {
        val arr = release.optJSONArray("assets") ?: return emptyMap()
        val result = LinkedHashMap<String, GitHubReleaseAsset>()
        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            val name = a.optString("name", "")
            val browserUrl = a.optString("browser_download_url", "")
            val apiUrl = a.optString("url", "")
            val size = a.optLong("size", 0L)
            if (name.isNotBlank() && browserUrl.isNotBlank()) {
                result[name] = GitHubReleaseAsset(name, browserUrl, apiUrl, size)
            }
        }
        return result
    }

    private data class HttpTextResponse(val code: Int, val body: String)

    private fun fetchText(
        initialUrl: String,
        token: String?,
        accept: String = "application/vnd.github+json"
    ): HttpTextResponse {
        val conn = openFollowingRedirects(initialUrl, token, accept)
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpTextResponse(code, body)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun downloadFileVerified(
        initialUrl: String,
        destFile: File,
        expectedSha256: String,
        token: String?,
        useApiAccept: Boolean,
        fallbackTotalBytes: Long,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): Long {
        val ctx = currentCoroutineContext()
        val tempFile = File(destFile.parentFile, "${destFile.name}.part")
        runCatching { if (tempFile.exists()) tempFile.delete() }

        val accept = if (useApiAccept) "application/octet-stream" else "*/*"
        val conn = openFollowingRedirects(initialUrl, token, accept)
        var completed = false
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException("فشل التحميل من الخادم (رمز $code).")
            }
            val headerLen = conn.contentLengthLong
            val totalBytes = if (headerLen > 0L) headerLen else fallbackTotalBytes
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastEmit = 0L

            conn.inputStream.use { input ->
                BufferedOutputStream(FileOutputStream(tempFile), 64 * 1024).use { out ->
                    while (true) {
                        ctx.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastEmit = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    out.flush()
                }
            }

            val actualSha = digest.digest().joinToString("") {
                String.format(Locale.US, "%02x", it.toInt() and 0xFF)
            }
            if (!actualSha.equals(expectedSha256.trim(), ignoreCase = true)) {
                throw IOException("فشل التحقق من سلامة الملف المحمّل (SHA-256).")
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            completed = true
            return downloaded
        } finally {
            conn.disconnect()
            if (!completed) {
                runCatching { if (tempFile.exists()) tempFile.delete() }
            }
        }
    }

    /**
     * Follows HTTPS redirects manually so the GitHub Authorization header is NEVER
     * forwarded to external blob/CDN hosts (e.g., objects.githubusercontent.com / S3).
     */
    private fun openFollowingRedirects(
        initialUrl: String,
        token: String?,
        accept: String
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val url = URL(currentUrl)
            if (!url.protocol.equals("https", ignoreCase = true)) {
                throw IOException("يُسمح بتحميل التحديثات عبر HTTPS فقط.")
            }
            val host = url.host.orEmpty()
            val isGitHubHost = host.equals("api.github.com", ignoreCase = true) ||
                host.equals("github.com", ignoreCase = true)

            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "AetherStudio-Android/${BuildConfig.VERSION_NAME}")
                setRequestProperty(
                    "Accept",
                    if (host.equals("api.github.com", ignoreCase = true)) accept else "*/*"
                )
                if (isGitHubHost && !token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("إعادة توجيه غير صالحة من الخادم.")
                }
                currentUrl = URL(url, location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IOException("تجاوز الحد الأقصى لإعادة التوجيه.")
    }

    private fun readSigningCertSha256(): String? {
        return runCatching {
            val pm = appContext.packageManager
            val pkg = appContext.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return@runCatching null
                val sigs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return@runCatching null
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString(":") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
        }.getOrNull()
    }

    companion object {
        const val DEFAULT_REPO = "mimr5445-dev/astdio"
        const val MANIFEST_FILE_NAME = "update-manifest.json"
        const val UPDATES_DIR_NAME = "updates"
        private const val PREFS_NAME = "aether_updates_prefs"
        private const val KEY_REPO = "github_repo"
        private const val KEY_TOKEN = "github_token"
        private const val KEY_LAST_CHECK = "last_check_ms"
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
        private const val MAX_REDIRECTS = 6
    }
}
