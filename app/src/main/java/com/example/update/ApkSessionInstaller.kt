package com.example.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

sealed interface InstallEvent {
    data class PendingUserAction(
        val sessionId: Int,
        val confirmIntent: Intent
    ) : InstallEvent

    data class Succeeded(val sessionId: Int) : InstallEvent

    data class Failed(
        val sessionId: Int,
        val status: Int,
        val userMessage: String,
        val rawDetail: String?
    ) : InstallEvent
}

/**
 * Installs a verified APK using Android's official [PackageInstaller.Session] API instead of
 * handing a `FileProvider` URI via `ACTION_VIEW`. Streaming directly into the system's staging
 * session avoids self-update URI-grant / cache-eviction failures and surfaces the exact Android
 * `INSTALL_FAILED_*` reason if installation is rejected.
 */
object ApkSessionInstaller {

    const val ACTION_INSTALL_RESULT = "com.aistudio.aethercinema.xkrvqm.action.UPDATE_INSTALL_RESULT"
    private const val EXTRA_SESSION_VERSION = "extra_session_version"
    private const val BUFFER_SIZE = 128 * 1024

    private val _events = MutableSharedFlow<InstallEvent>(
        replay = 0,
        extraBufferCapacity = 8
    )
    val events: SharedFlow<InstallEvent> = _events.asSharedFlow()

    internal fun emitEvent(event: InstallEvent) {
        _events.tryEmit(event)
    }

    suspend fun stageAndCommit(
        appContext: Context,
        apkFile: File,
        versionName: String
    ): Int = withContext(Dispatchers.IO) {
        val ctx = currentCoroutineContext()
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            throw IOException("ملف التحديث غير موجود أو تالف.")
        }

        val installer = appContext.packageManager.packageInstaller
        abandonStaleSessions(installer)

        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
            setSize(apkFile.length())
            setAppPackageName(appContext.packageName)
        }

        val sessionId = installer.createSession(params)
        var session: PackageInstaller.Session? = null
        var committed = false
        try {
            session = installer.openSession(sessionId)
            val totalBytes = apkFile.length()
            val buffer = ByteArray(BUFFER_SIZE)
            var written = 0L

            BufferedInputStream(FileInputStream(apkFile), BUFFER_SIZE).use { input ->
                session.openWrite("base.apk", 0L, totalBytes).use { output ->
                    while (true) {
                        ctx.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (totalBytes > 0L) {
                            session.setStagingProgress((written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    session.fsync(output)
                }
            }

            // Explicit non-exported receiver PendingIntent (required by Android 14+ with FLAG_MUTABLE).
            val callbackIntent = Intent(appContext, UpdateInstallReceiver::class.java).apply {
                action = ACTION_INSTALL_RESULT
                putExtra(EXTRA_SESSION_VERSION, versionName)
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val statusIntent = PendingIntent.getBroadcast(
                appContext,
                sessionId,
                callbackIntent,
                pendingFlags
            )

            session.commit(statusIntent.intentSender)
            committed = true
            sessionId
        } catch (e: CancellationException) {
            runCatching { session?.abandon() }
            throw e
        } catch (e: Throwable) {
            runCatching { session?.abandon() }
            throw e
        } finally {
            runCatching { session?.close() }
            if (!committed) {
                runCatching { installer.abandonSession(sessionId) }
            }
        }
    }

    private fun abandonStaleSessions(installer: PackageInstaller) {
        runCatching {
            installer.mySessions.forEach { info ->
                if (!info.isActive) {
                    runCatching { installer.abandonSession(info.sessionId) }
                }
            }
        }
    }

    fun describeFailure(status: Int, rawMessage: String?): Pair<String, String?> {
        val statusName = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> "STATUS_FAILURE_ABORTED"
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "STATUS_FAILURE_BLOCKED"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "STATUS_FAILURE_CONFLICT"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "STATUS_FAILURE_INCOMPATIBLE"
            PackageInstaller.STATUS_FAILURE_INVALID -> "STATUS_FAILURE_INVALID"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "STATUS_FAILURE_STORAGE"
            else -> "STATUS_FAILURE ($status)"
        }
        val arabic = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                "تم إلغاء عملية التثبيت أو أوقفها النظام."
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                "حظر النظام أو Play Protect تثبيت هذا التحديث. يمكنك تجربته عبر المثبّت البديل أدناه."
            PackageInstaller.STATUS_FAILURE_CONFLICT ->
                "تعذر التثبيت بسبب تعارض مع حزمة مثبّتة حالياً (قد يختلف التوقيع أو توجد نسخة في ملف مستخدم آخر / مجلد آمن)."
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                "هذه الحزمة غير متوافقة مع إصدار أندرويد أو معالج الجهاز، أو أن رقم الإصدار أقدم من المثبّت."
            PackageInstaller.STATUS_FAILURE_INVALID ->
                "ملف التحديث غير صالح أو لم يكتمل تحليله. امسح ملفات التحديث المؤقتة وأعد المحاولة."
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                "لا توجد مساحة تخزين كافية على الهاتف لإتمام التثبيت (يُنصح بتوفير 200 MB على الأقل)."
            else ->
                "رفض نظام أندرويد إكمال التثبيت."
        }
        val detail = listOfNotNull(statusName, rawMessage?.takeIf { it.isNotBlank() })
            .joinToString(": ")
        return arabic to detail
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != ApkSessionInstaller.ACTION_INSTALL_RESULT) return
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    ApkSessionInstaller.emitEvent(InstallEvent.PendingUserAction(sessionId, confirmIntent))
                } else {
                    ApkSessionInstaller.emitEvent(
                        InstallEvent.Failed(
                            sessionId = sessionId,
                            status = PackageInstaller.STATUS_FAILURE,
                            userMessage = "تعذر فتح نافذة تأكيد التثبيت من النظام.",
                            rawDetail = "STATUS_PENDING_USER_ACTION missing EXTRA_INTENT"
                        )
                    )
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                ApkSessionInstaller.emitEvent(InstallEvent.Succeeded(sessionId))
            }
            else -> {
                val (userMsg, detail) = ApkSessionInstaller.describeFailure(status, message)
                ApkSessionInstaller.emitEvent(InstallEvent.Failed(sessionId, status, userMsg, detail))
            }
        }
    }
}
