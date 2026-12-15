package org.fossify.gallery.helpers.operations

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.fossify.commons.extensions.tryFastDocumentDelete
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.secureWipeAndDeleteFile
import org.fossify.gallery.helpers.syncDir
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * ADR 0003 §3a / §3: write to a staging file in the *same directory* as the final destination,
 * fsync it, then commit with an atomic rename. A dead process can therefore only leave an orphan
 * `.stage_*` file — never a partially written file under the final name.
 *
 * When ATOMIC_MOVE is unsupported the caller must mark the item FAILED. There is deliberately no
 * copy+delete fallback: it would reintroduce partial files and double peak disk usage.
 */
object AtomicStaging {

    private const val STAGE_PREFIX = ".stage_"
    private const val STAGE_SUFFIX = ".tmp"

    fun fileFor(target: File, ctx: OperationContext): File {
        val operationId = ctx.operationId ?: "adhoc"
        val index = if (ctx.itemIndex >= 0) "_${ctx.itemIndex}" else ""
        val parent = target.parentFile ?: File(".")
        return File(parent, "$STAGE_PREFIX$operationId$index$STAGE_SUFFIX")
    }

    /** Flush the staged bytes and commit them under the final name. */
    fun commit(staging: File, target: File, alreadyFileSynced: Boolean = false) {
        if (!alreadyFileSynced) {
            RandomAccessFile(staging, "rw").use { it.fd.sync() }
        }
        Files.move(
            staging.toPath(),
            target.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING
        )
        CryptoManager.syncDir(target.parentFile)
    }

    /**
     * Remove an orphan staging file. Plaintext-bearing staging files (decrypt, plain copy) are
     * securely wiped; ciphertext-only staging files can be deleted normally (ADR 0002 §7).
     */
    fun discard(staging: File, containsPlaintext: Boolean, context: Context? = null) {
        if (!staging.exists()) return
        if (containsPlaintext) {
            CryptoManager.secureWipeAndDeleteFile(
                file = staging,
                context = context,
                syncParentDir = true,
                purgeTraces = false
            )
        } else {
            staging.delete()
            CryptoManager.syncDir(staging.parentFile)
        }
    }

    /** Stable names used by the startup orphan cleanup (ADR §9/6). */
    fun isStagingFile(name: String): Boolean =
        name.startsWith(STAGE_PREFIX) && name.endsWith(STAGE_SUFFIX)

    // ==================== SAF / DocumentFile targets ====================

    /** SAF staging name; mirrors the direct-File naming so journals stay readable. */
    fun safStageName(ctx: OperationContext): String {
        val operationId = ctx.operationId ?: "adhoc"
        val index = if (ctx.itemIndex >= 0) "_${ctx.itemIndex}" else ""
        return "$STAGE_PREFIX$operationId$index$STAGE_SUFFIX"
    }

    fun isSafStaging(name: String): Boolean = isStagingFile(name)

    /**
     * SAF commit: `DocumentFile.renameTo` is a directory-entry operation for tree providers.
     * A failure is reported to the caller — there is deliberately no copy+delete fallback,
     * which would reintroduce a partial file under the final name (ADR 0003 §3a).
     */
    fun commitSaf(staging: DocumentFile, finalName: String): Boolean =
        runCatching { staging.renameTo(finalName) }.getOrDefault(false)

    fun discardSaf(staging: DocumentFile) {
        runCatching { staging.delete() }
    }

    /** Full-stream SHA-256 for SAF targets, where no `File` path exists for MediaIdentity. */
    fun safFingerprint(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.openInputStream(uri)?.use { streamFingerprint(it) } ?: ""
    }.getOrDefault("")

    fun streamFingerprint(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private const val STREAM_BUFFER_BYTES = 64 * 1024
}

private const val ATOMIC_HELPER_BUFFER_BYTES = 64 * 1024

/**
 * Atomically writes [bytes] to [target] via a sibling `.stage_*` file + `fsync` + rename,
 * never truncating or pre-deleting [target] ahead of the rename. Safe against SD-card pulls.
 */
fun writeBytesAtomically(target: File, bytes: ByteArray): Boolean {
    val parent = target.parentFile
    if (parent == null || (!parent.exists() && !parent.mkdirs())) return false
    val staging = File(parent, ".stage_meta_${System.nanoTime()}.tmp")
    return try {
        FileOutputStream(staging).use { fos ->
            fos.write(bytes)
            fos.flush()
            fos.fd.sync()
        }
        if (staging.length() != bytes.size.toLong()) {
            throw IOException("Incomplete staged metadata write")
        }
        replaceSameDirFile(staging, target)
        CryptoManager.syncDir(parent)
        true
    } catch (_: Exception) {
        false
    } finally {
        if (staging.exists()) {
            runCatching { staging.delete() }
        }
    }
}

/**
 * Copies [source] to [target] atomically via a sibling `.stage_*` file + `fsync` + SHA-256
 * verification, preserving any pre-existing [target] intact if the disk disconnects mid-copy.
 */
fun copyFileAtomically(source: File, target: File): Boolean {
    val parent = target.parentFile ?: return false
    val ready = source.exists() && source.isFile && (parent.exists() || parent.mkdirs())
    if (!ready) return false
    val expectedLength = source.length()
    val lastModified = source.lastModified()
    val staging = File(parent, ".stage_copy_${System.nanoTime()}.tmp")
    return try {
        writeAndVerifyStagedCopy(source, staging, target, expectedLength, lastModified)
        CryptoManager.syncDir(parent)
        target.exists() && target.length() == expectedLength
    } catch (_: Exception) {
        false
    } finally {
        if (staging.exists()) {
            runCatching { staging.delete() }
        }
    }
}

/**
 * Move [source] to [target], replacing [target] atomically when on the same filesystem, or via a
 * verified sibling `.stage_*` file in [target]'s parent directory across volumes (e.g. SD card).
 * Never deletes [target] ahead of the commit, so a failed move or pulled SD card leaves [target] intact.
 */
fun moveFileReplacingSafely(source: File, target: File, context: Context? = null): Boolean {
    if (source.absolutePath == target.absolutePath) return source.exists()
    if (!source.exists() || !source.isFile) return false
    return when (tryFastAtomicReplace(source, target)) {
        true -> true
        false -> stageMoveReplacingAcrossStores(source, target, context)
        null -> false
    }
}

private fun tryFastAtomicReplace(source: File, target: File): Boolean? {
    return try {
        Files.move(
            source.toPath(),
            target.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING
        )
        CryptoManager.syncDir(target.parentFile)
        true
    } catch (_: AtomicMoveNotSupportedException) {
        false
    } catch (_: Exception) {
        null
    }
}

private fun stageMoveReplacingAcrossStores(source: File, target: File, context: Context?): Boolean {
    val parent = target.parentFile
    if (parent == null || (!parent.exists() && !parent.mkdirs())) return false
    val expectedLength = source.length()
    val staging = File(parent, ".stage_move_${System.nanoTime()}.tmp")
    val containsPlaintext = !CryptoManager.isEncryptedFile(source.name)
    return try {
        writeAndVerifyStagedCopy(source, staging, target, expectedLength, source.lastModified())
        CryptoManager.syncDir(parent)
        if (!target.exists() || target.length() != expectedLength) {
            throw IOException("Target verification failed after commit")
        }
        deleteSourceAfterCrossStoreCommit(source, context)
    } catch (_: Exception) {
        AtomicStaging.discard(staging, containsPlaintext = containsPlaintext, context = context)
        false
    } finally {
        if (staging.exists()) {
            AtomicStaging.discard(staging, containsPlaintext = containsPlaintext, context = context)
        }
    }
}

private fun deleteSourceAfterCrossStoreCommit(source: File, context: Context?): Boolean {
    val deleted = source.delete() || (
        context != null &&
            runCatching { context.tryFastDocumentDelete(source.absolutePath, false) }.getOrDefault(false)
        )
    val completed = deleted || !source.exists()
    if (completed) {
        CryptoManager.syncDir(source.parentFile)
    }
    return completed
}

private fun writeAndVerifyStagedCopy(
    source: File,
    staging: File,
    target: File,
    expectedLength: Long,
    lastModified: Long
) {
    val srcHash = copyAndSyncWithSha256(source, staging, expectedLength)
    val stagedHash = FileInputStream(staging).use { AtomicStaging.streamFingerprint(it) }
    if (srcHash != stagedHash) {
        throw IOException("Staged copy hash mismatch")
    }
    replaceSameDirFile(staging, target)
    if (lastModified > 0L) {
        runCatching { target.setLastModified(lastModified) }
    }
}

private fun replaceSameDirFile(staging: File, target: File) {
    try {
        Files.move(
            staging.toPath(),
            target.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING
        )
    } catch (_: AtomicMoveNotSupportedException) {
        Files.move(
            staging.toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING
        )
    }
}

private fun copyAndSyncWithSha256(source: File, staging: File, expectedLength: Long): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val fis = FileInputStream(source)
    val copied = try {
        FileOutputStream(staging).use { fos ->
            pumpStreamsWithDigest(fis, fos, digest)
        }
    } finally {
        runCatching { fis.close() }
    }
    if (copied != expectedLength || staging.length() != expectedLength) {
        throw IOException("Incomplete staged write ($copied of $expectedLength bytes)")
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

private fun pumpStreamsWithDigest(
    fis: FileInputStream,
    fos: FileOutputStream,
    digest: MessageDigest
): Long {
    var copied = 0L
    val buffer = ByteArray(ATOMIC_HELPER_BUFFER_BYTES)
    while (true) {
        val read = fis.read(buffer)
        if (read <= 0) break
        fos.write(buffer, 0, read)
        digest.update(buffer, 0, read)
        copied += read
    }
    fos.flush()
    fos.fd.sync()
    return copied
}
