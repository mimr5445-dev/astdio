package com.example.update

import org.json.JSONObject

data class ApkArtifactInfo(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val downloadUrl: String
)

data class DeltaPatchInfo(
    val fromVersionCode: Int,
    val fromVersionName: String,
    val fromSha256: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val downloadUrl: String
)

data class GitHubReleaseAsset(
    val name: String,
    val browserDownloadUrl: String,
    val apiUrl: String,
    val sizeBytes: Long
)

data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val tag: String,
    val releaseNotes: String,
    val publishedAt: String,
    val signingCertSha256: String,
    val apk: ApkArtifactInfo,
    val patches: List<DeltaPatchInfo>,
    val releasePageUrl: String = "",
    val releaseAssetsByName: Map<String, GitHubReleaseAsset> = emptyMap()
) {
    fun findMatchingPatch(installedApkSha256: String?): DeltaPatchInfo? {
        if (installedApkSha256.isNullOrBlank()) return null
        val target = installedApkSha256.trim()
        return patches
            .filter { it.fromSha256.equals(target, ignoreCase = true) && it.sizeBytes in 1L until apk.sizeBytes }
            .minByOrNull { it.sizeBytes }
    }

    fun isSignatureCompatible(installedCertSha256: String?): Boolean {
        if (signingCertSha256.isBlank() || installedCertSha256.isNullOrBlank()) return true
        return normalizeFingerprint(signingCertSha256) == normalizeFingerprint(installedCertSha256)
    }

    fun resolveAssetUrls(fileName: String, fallbackUrl: String): Pair<String, String?> {
        val asset = releaseAssetsByName[fileName]
        return if (asset != null) {
            asset.browserDownloadUrl to asset.apiUrl
        } else {
            fallbackUrl to null
        }
    }

    companion object {
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        fun isValidRepoSlug(slug: String): Boolean {
            val trimmed = slug.trim()
            return REPO_SLUG_REGEX.matches(trimmed) && !trimmed.contains("..")
        }

        fun normalizeFingerprint(fp: String): String =
            fp.replace(":", "").replace(" ", "").uppercase()

        fun parse(
            jsonText: String,
            releasePageUrl: String = "",
            releaseAssetsByName: Map<String, GitHubReleaseAsset> = emptyMap()
        ): UpdateManifest {
            val root = JSONObject(jsonText)
            val apkObj = root.getJSONObject("apk")
            val apk = ApkArtifactInfo(
                fileName = apkObj.getString("fileName"),
                sizeBytes = apkObj.getLong("sizeBytes"),
                sha256 = apkObj.getString("sha256"),
                downloadUrl = apkObj.getString("downloadUrl")
            )

            val patchesArray = root.optJSONArray("patches")
            val patches = buildList {
                if (patchesArray != null) {
                    for (i in 0 until patchesArray.length()) {
                        val obj = patchesArray.getJSONObject(i)
                        add(
                            DeltaPatchInfo(
                                fromVersionCode = obj.getInt("fromVersionCode"),
                                fromVersionName = obj.optString("fromVersionName", ""),
                                fromSha256 = obj.getString("fromSha256"),
                                fileName = obj.getString("fileName"),
                                sizeBytes = obj.getLong("sizeBytes"),
                                sha256 = obj.getString("sha256"),
                                downloadUrl = obj.getString("downloadUrl")
                            )
                        )
                    }
                }
            }

            return UpdateManifest(
                versionCode = root.getInt("versionCode"),
                versionName = root.getString("versionName"),
                tag = root.optString("tag", ""),
                releaseNotes = root.optString("releaseNotes", ""),
                publishedAt = root.optString("publishedAt", ""),
                signingCertSha256 = root.optString("signingCertSha256", ""),
                apk = apk,
                patches = patches,
                releasePageUrl = releasePageUrl,
                releaseAssetsByName = releaseAssetsByName
            )
        }
    }
}
