package com.example.update

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.GZIPInputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-JVM streaming decoder for `AETHERD1` binary delta patches (produced by
 * `scripts/make_delta_patch.py`). Reconstructs the exact, bit-for-bit identical
 * new APK from the currently installed APK and a small patch file using bounded
 * memory (~1 MB), preserving Android APK Signature Scheme v2/v3 validity.
 */
object DeltaPatcher {

    private val MAGIC = "AETHERD1".toByteArray(Charsets.US_ASCII)
    private const val HEADER_SIZE = 40L
    private const val MAX_OUTPUT_BYTES = 512L * 1024L * 1024L
    private const val BUFFER_SIZE = 64 * 1024

    fun sha256(file: File, checkCancelled: () -> Unit = {}): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        BufferedInputStream(FileInputStream(file), BUFFER_SIZE).use { input ->
            while (true) {
                checkCancelled()
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexStringLower()
    }

    /**
     * Applies [patchFile] on top of [oldFile] and writes the reconstructed bytes to [outFile].
     * Returns the lowercase SHA-256 hex digest of [outFile].
     * Deletes [outFile] if verification or patching fails.
     */
    fun applyPatch(
        oldFile: File,
        patchFile: File,
        outFile: File,
        expectedTargetSha256: String? = null,
        checkCancelled: () -> Unit = {},
        onProgress: (Float) -> Unit = {}
    ): String {
        if (!oldFile.isFile) throw IOException("Base file not found: ${oldFile.name}")
        if (!patchFile.isFile) throw IOException("Patch file not found: ${patchFile.name}")
        val patchTotalLen = patchFile.length()
        if (patchTotalLen < HEADER_SIZE) throw IOException("Invalid patch header length")

        val newSize: Long
        val ctrlGzLen: Long
        val diffGzLen: Long
        val extraGzLen: Long

        DataInputStream(FileInputStream(patchFile)).use { header ->
            val magic = ByteArray(8)
            header.readFully(magic)
            if (!magic.contentEquals(MAGIC)) {
                throw IOException("Unsupported patch format")
            }
            newSize = header.readLong()
            ctrlGzLen = header.readLong()
            diffGzLen = header.readLong()
            extraGzLen = header.readLong()
        }

        if (newSize < 0L || newSize > MAX_OUTPUT_BYTES) {
            throw IOException("Patch target size out of bounds: $newSize")
        }
        if (ctrlGzLen <= 0L || diffGzLen <= 0L || extraGzLen <= 0L) {
            throw IOException("Corrupt patch section lengths")
        }
        val expectedPatchLen = HEADER_SIZE + ctrlGzLen + diffGzLen + extraGzLen
        if (expectedPatchLen != patchTotalLen) {
            throw IOException("Patch file truncated or corrupt")
        }

        val ctrlOffset = HEADER_SIZE
        val diffOffset = ctrlOffset + ctrlGzLen
        val extraOffset = diffOffset + diffGzLen

        outFile.parentFile?.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
        val oldLen = oldFile.length()

        var success = false
        try {
            RandomAccessFile(oldFile, "r").use { oldRaf ->
                openGzipSlice(patchFile, ctrlOffset, ctrlGzLen).use { ctrlRaw ->
                    DataInputStream(ctrlRaw).use { ctrl ->
                        openGzipSlice(patchFile, diffOffset, diffGzLen).use { diffStream ->
                            openGzipSlice(patchFile, extraOffset, extraGzLen).use { extraStream ->
                                BufferedOutputStream(FileOutputStream(outFile), BUFFER_SIZE).use { out ->
                                    val workBuf = ByteArray(BUFFER_SIZE)
                                    val oldBuf = ByteArray(BUFFER_SIZE)
                                    var oldPos = 0L
                                    var newPos = 0L
                                    var lastReportedProgress = -1f

                                    while (newPos < newSize) {
                                        checkCancelled()
                                        val addLen = ctrl.readLong()
                                        val copyLen = ctrl.readLong()
                                        val seekOffset = ctrl.readLong()

                                        if (addLen < 0L || copyLen < 0L ||
                                            addLen > newSize - newPos ||
                                            copyLen > newSize - newPos - addLen
                                        ) {
                                            throw IOException("Corrupt patch control block")
                                        }

                                        var remainingAdd = addLen
                                        while (remainingAdd > 0L) {
                                            checkCancelled()
                                            val chunk = min(remainingAdd, BUFFER_SIZE.toLong()).toInt()
                                            readFully(diffStream, workBuf, chunk)

                                            val overlapStart = min(
                                                chunk.toLong(),
                                                max(0L, -oldPos)
                                            ).toInt()
                                            val overlapEnd = min(
                                                chunk.toLong(),
                                                max(0L, oldLen - oldPos)
                                            ).toInt().coerceAtLeast(overlapStart)
                                            val overlapCount = overlapEnd - overlapStart

                                            if (overlapCount > 0) {
                                                oldRaf.seek(oldPos + overlapStart)
                                                oldRaf.readFully(oldBuf, 0, overlapCount)
                                                for (j in 0 until overlapCount) {
                                                    val idx = overlapStart + j
                                                    workBuf[idx] = (
                                                        (workBuf[idx].toInt() and 0xFF) +
                                                            (oldBuf[j].toInt() and 0xFF)
                                                        ).toByte()
                                                }
                                            }

                                            out.write(workBuf, 0, chunk)
                                            digest.update(workBuf, 0, chunk)
                                            newPos += chunk
                                            oldPos += chunk
                                            remainingAdd -= chunk
                                        }

                                        var remainingCopy = copyLen
                                        while (remainingCopy > 0L) {
                                            checkCancelled()
                                            val chunk = min(remainingCopy, BUFFER_SIZE.toLong()).toInt()
                                            readFully(extraStream, workBuf, chunk)
                                            out.write(workBuf, 0, chunk)
                                            digest.update(workBuf, 0, chunk)
                                            newPos += chunk
                                            remainingCopy -= chunk
                                        }

                                        oldPos += seekOffset

                                        if (newSize > 0L) {
                                            val progress = (newPos.toFloat() / newSize.toFloat()).coerceIn(0f, 1f)
                                            if (progress - lastReportedProgress >= 0.02f || newPos == newSize) {
                                                lastReportedProgress = progress
                                                onProgress(progress)
                                            }
                                        }
                                    }
                                    out.flush()
                                }
                            }
                        }
                    }
                }
            }

            if (newSize == 0L) {
                onProgress(1f)
            }

            val actualSha = digest.digest().toHexStringLower()
            if (expectedTargetSha256 != null &&
                !actualSha.equals(expectedTargetSha256.trim(), ignoreCase = true)
            ) {
                throw IOException("SHA-256 mismatch after applying delta patch")
            }
            success = true
            return actualSha
        } finally {
            if (!success) {
                runCatching { if (outFile.exists()) outFile.delete() }
            }
        }
    }

    private fun openGzipSlice(file: File, offset: Long, length: Long): InputStream {
        val fis = FileInputStream(file)
        try {
            fis.channel.position(offset)
            val bounded = BoundedInputStream(fis, length)
            return GZIPInputStream(BufferedInputStream(bounded, 16 * 1024), 16 * 1024)
        } catch (t: Throwable) {
            runCatching { fis.close() }
            throw t
        }
    }

    private fun readFully(stream: InputStream, buffer: ByteArray, length: Int) {
        var offset = 0
        while (offset < length) {
            val read = stream.read(buffer, offset, length - offset)
            if (read < 0) throw EOFException("Unexpected end of patch stream")
            offset += read
        }
    }

    private fun ByteArray.toHexStringLower(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) {
            sb.append(String.format(Locale.US, "%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }

    private class BoundedInputStream(
        private val delegate: InputStream,
        private var remaining: Long
    ) : InputStream() {

        override fun read(): Int {
            if (remaining <= 0L) return -1
            val value = delegate.read()
            if (value >= 0) remaining--
            return value
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0L) return -1
            val toRead = min(len.toLong(), remaining).toInt()
            val count = delegate.read(b, off, toRead)
            if (count > 0) remaining -= count
            return count
        }

        override fun close() {
            delegate.close()
        }
    }
}
