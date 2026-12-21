package org.fossify.gallery.helpers

import android.content.Context
import com.google.gson.Gson
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.*
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager.FOLDER_ORIGIN_PURPOSE
import org.fossify.gallery.helpers.operations.writeBytesAtomically
import org.fossify.gallery.helpers.vault.VaultContainer.FOLDER_META_MAGIC
import org.fossify.gallery.helpers.vault.VaultContainer.GCM_IV_LENGTH
import java.io.*
import java.util.Locale

private const val ORIGIN_STORAGE_INTERNAL = "internal"
private const val ORIGIN_STORAGE_EXTERNAL = "external"

/** Vault roots whose duplicate-name repair sweep already ran in this process. */
private val duplicateRepairDoneRoots = java.util.Collections.synchronizedSet(HashSet<String>())

/** Vault roots whose duplicate album-name repair sweep already ran in this process. */
private val duplicateAlbumRepairDoneRoots = java.util.Collections.synchronizedSet(HashSet<String>())

internal data class EncryptedFolderOrigin(
    val storageType: String,
    val parentPath: String
)

/**
 * Extracted from [CryptoManager]. Feature group: CryptoManagerAlbums.
 */

// ==================== FOLDER METADATA ENCRYPTION (.meta & .fmeta) ====================

internal fun CryptoManager.writeEncryptedFolderMeta(context: Context, folder: File, originalName: String) {
    if (!isVaultUnlocked) return
    val metaFile = File(folder, VAULT_SUBFOLDER_META_FILE)
    val packed = NativeVaultSession.encryptFolderMetaNative(originalName.toByteArray(Charsets.UTF_8))
    if (packed.size <= GCM_IV_LENGTH) return
    val iv = packed.copyOfRange(0, GCM_IV_LENGTH)
    val encryptedName = packed.copyOfRange(GCM_IV_LENGTH, packed.size)

    val payload = ByteArrayOutputStream().use { baos ->
        DataOutputStream(baos).use { dos ->
            dos.write(FOLDER_META_MAGIC.toByteArray(Charsets.US_ASCII))
            dos.write(iv)
            dos.writeInt(encryptedName.size)
            dos.write(encryptedName)
            dos.flush()
        }
        baos.toByteArray()
    }
    if (!writeBytesAtomically(metaFile, payload)) {
        throw IOException("Failed to atomically write folder metadata for ${folder.name}")
    }
    folderNameCache[folder.absolutePath] = originalName
}


/**
 * Album display names are unique per parent folder (case-insensitive), mirroring the
 * filesystem rule the plain side gets for free and the unique-original-name rule for
 * files. Returns [desiredName] unchanged when free, else the next collision variant.
 */
internal fun CryptoManager.resolveUniqueEncryptedAlbumName(
    parentDir: File,
    desiredName: String,
    excludeFolder: File? = null
): String {
    val takenNames = parentDir.listFiles()
        ?.filter { it.isDirectory && !isVaultRecycleBin(it) && it.absolutePath != excludeFolder?.absolutePath }
        ?.mapNotNull { getDecryptedRawFolderName(it)?.lowercase(Locale.ROOT) }
        ?.toSet()
        ?: emptySet()
    if (desiredName.lowercase(Locale.ROOT) !in takenNames) return desiredName
    var copyIndex = 1
    var candidate = formatCollisionFileName(desiredName, copyIndex)
    while (candidate.lowercase(Locale.ROOT) in takenNames) {
        copyIndex++
        candidate = formatCollisionFileName(desiredName, copyIndex)
    }
    return candidate
}

/** True when another album folder under the same parent already carries [newName]. */
internal fun CryptoManager.hasEncryptedAlbumNameCollision(
    folder: File,
    newName: String
): Boolean {
    val parentDir = folder.parentFile ?: return false
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) return false
    return resolveUniqueEncryptedAlbumName(parentDir, trimmed, excludeFolder = folder) != trimmed
}


fun CryptoManager.createHiddenPhysicalAlbum(context: Context, originalName: String): File? {
    if (!isVaultUnlocked) {
        return null
    }
    val vaultRoot = findVaultRoot(context) ?: return null
    // Callers that create user-named albums pre-check name collisions (dialogs show the
    // already-exists message); the default album and sync imports rely on find-by-name
    // matching instead of silent renaming here.
    val vaultNoMedia = File(vaultRoot, NOMEDIA)
    if (!vaultNoMedia.exists()) {
        try { vaultNoMedia.createNewFile() } catch (_: Exception) {}
    }
    var subfolder = File(vaultRoot, randomHex(6))
    while (subfolder.exists()) {
        subfolder = File(vaultRoot, randomHex(6))
    }
    if (!subfolder.mkdirs()) return null

    if (originalName.startsWith('.') && !isDefaultAlbumRawName(originalName) && originalName != VAULT_RECYCLE_BIN_NAME) {
        val noMedia = File(subfolder, NOMEDIA)
        if (!noMedia.exists()) {
            try { noMedia.createNewFile() } catch (_: Exception) {}
        }
    }

    writeEncryptedFolderMeta(context, subfolder, originalName)
    folderNameCache[subfolder.absolutePath] = originalName
    encryptedFolderCache[subfolder.absolutePath] = true
    return subfolder
}


private fun CryptoManager.resolveAlbumDisplayName(folder: File, context: Context): String? {
    val decryptedName = getDecryptedFolderName(folder, context)
    if (decryptedName == null && isVaultUnlocked && File(folder, VAULT_SUBFOLDER_META_FILE).exists()) {
        return null
    }
    return decryptedName ?: folder.name
}

fun CryptoManager.getHiddenPhysicalAlbums(context: Context): List<VaultPhysicalAlbum> {
    val albums = ArrayList<VaultPhysicalAlbum>()
    val vaultRoot = findVaultRoot(context) ?: return emptyList()

    // 1. Vault Root (Main Vault album)
    val rootFiles = vaultRoot.listFiles() ?: emptyArray()
    val rootBinCount = rootFiles.count { isEncryptedFile(it.name) }
    val secretVaultLabel = runCatching {
        context.getString(org.fossify.gallery.R.string.secret_vault)
    }.getOrDefault("Secret Vault")
    albums.add(
        VaultPhysicalAlbum(
            name = secretVaultLabel,
            fullPath = vaultRoot.absolutePath,
            folder = vaultRoot,
            itemCount = rootBinCount
        )
    )

    // 2. Physical subfolders in vaultRoot (excluding virtual albums JSON/ and hidden/system folders)
    rootFiles.filter { it.isDirectory }.forEach { subfolder ->
        val folderName = subfolder.name
        if (folderName.equals("JSON", ignoreCase = true) || folderName.startsWith(".")) {
            return@forEach
        }
        if (isVaultRecycleBin(subfolder)) {
            return@forEach
        }

        val displayName = resolveAlbumDisplayName(subfolder, context)
        if (displayName != null) {
            val binCount = subfolder.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
            albums.add(
                VaultPhysicalAlbum(
                    name = displayName,
                    fullPath = subfolder.absolutePath,
                    folder = subfolder,
                    itemCount = binCount
                )
            )
        }
    }

    // 3. Custom external encrypted physical folders from config (strictly within active vaultRoot)
    for (folder in getScopedEncryptedFolders(context, vaultRoot)) {
        val canInclude = !isVaultRecycleBin(folder) && albums.none { it.fullPath == folder.absolutePath }
        val displayName = if (canInclude) resolveAlbumDisplayName(folder, context) else null
        if (displayName != null) {
            val binCount = folder.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
            albums.add(
                VaultPhysicalAlbum(
                    name = displayName,
                    fullPath = folder.absolutePath,
                    folder = folder,
                    itemCount = binCount
                )
            )
        }
    }

    return albums
}


fun CryptoManager.getDecryptedRawFolderName(folder: File): String? {
    folderNameCache[folder.absolutePath]?.let { return it }
    if (!isVaultUnlocked) return null

    val metaFile = File(folder, VAULT_SUBFOLDER_META_FILE)
    if (!metaFile.exists()) return null

    return try {
        DataInputStream(BufferedInputStream(FileInputStream(metaFile))).use { dis ->
            // Kanonik meta biçimi: FOLDER_META_MAGIC (6 bayt) | IV | length | ciphertext.
            val magicBytes = ByteArray(FOLDER_META_MAGIC.length)
            dis.readFully(magicBytes)
            if (String(magicBytes, Charsets.US_ASCII) != FOLDER_META_MAGIC) return null

            val iv = ByteArray(GCM_IV_LENGTH)
            dis.readFully(iv)
            val len = dis.readInt()
            if (len <= 0 || len > 4096) return null
            val encryptedName = ByteArray(len)
            dis.readFully(encryptedName)
            val plain = NativeVaultSession.decryptFolderMetaNative(iv, encryptedName) ?: return null
            val name = String(plain, Charsets.UTF_8)
            folderNameCache[folder.absolutePath] = name
            name
        }
    } catch (_: Exception) {
        null
    }
}


internal fun CryptoManager.isDefaultAlbumRawName(raw: String?): Boolean {
    return raw == VAULT_DEFAULT_ALBUM_NAME ||
        raw == "Varsayılan Gizli Albüm" ||
        raw == "Default Hidden Album" ||
        raw == DEFAULT_SECRET_ALBUM_NAME
}


fun CryptoManager.isDefaultHiddenAlbum(folder: File): Boolean {
    return isDefaultAlbumRawName(getDecryptedRawFolderName(folder))
}


fun CryptoManager.isDefaultHiddenAlbumPath(path: String): Boolean {
    if (path.isEmpty()) return false
    val folder = File(path.trimEnd('/'))
    return folder.exists() && folder.isDirectory && isDefaultHiddenAlbum(folder)
}


fun CryptoManager.renameEncryptedFolder(context: Context, folder: File, newName: String): Boolean {
    val trimmed = newName.trim()
    if (trimmed.isEmpty() || !folder.exists() || !folder.isDirectory) return false
    if (!isEncryptedFolder(folder) || isVaultRecycleBin(folder) || isDefaultHiddenAlbum(folder)) return false
    if (!isVaultUnlocked || hasEncryptedAlbumNameCollision(folder, trimmed)) return false
    return try {
        writeEncryptedFolderMeta(context, folder, trimmed)
        true
    } catch (_: Exception) {
        false
    }
}


fun CryptoManager.getDecryptedFolderName(folder: File, context: Context? = null): String? {
    val raw = getDecryptedRawFolderName(folder) ?: return null
    if (raw == VAULT_RECYCLE_BIN_NAME) {
        return context?.getString(org.fossify.commons.R.string.recycle_bin) ?: "Recycle Bin"
    }
    if (isDefaultAlbumRawName(raw)) {
        return DEFAULT_SECRET_ALBUM_NAME
    }
    return raw
}


fun CryptoManager.getOrCreateDefaultHiddenAlbum(context: Context): File? {
    if (!isVaultUnlocked) {
        return null
    }
    val vaultRoot = findVaultRoot(context) ?: return null

    val subfolders = vaultRoot.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: emptyList()
    for (sub in subfolders) {
        if (isDefaultHiddenAlbum(sub)) {
            val legacyNoMedia = File(sub, NOMEDIA)
            if (legacyNoMedia.exists()) {
                try { legacyNoMedia.delete() } catch (_: Exception) {}
            }
            return sub
        }
    }

    return createHiddenPhysicalAlbum(context, VAULT_DEFAULT_ALBUM_NAME)
}


fun CryptoManager.getVaultDestinationAlbums(context: Context): List<VaultPhysicalAlbum> {
    val albums = ArrayList<VaultPhysicalAlbum>()
    val defaultAlbum = getOrCreateDefaultHiddenAlbum(context)
    val defaultAlbumPath = defaultAlbum?.absolutePath
    val vaultRoot = findVaultRoot(context) ?: return emptyList()

    if (defaultAlbum != null && defaultAlbum.exists()) {
        val count = defaultAlbum.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
        albums.add(
            VaultPhysicalAlbum(
                name = DEFAULT_SECRET_ALBUM_NAME,
                fullPath = defaultAlbum.absolutePath,
                folder = defaultAlbum,
                itemCount = count
            )
        )
    }

    val otherAlbums = ArrayList<VaultPhysicalAlbum>()
    vaultRoot.listFiles()?.filter { it.isDirectory }?.forEach { subfolder ->
        if (subfolder.name.startsWith(".") || subfolder.name.equals("JSON", ignoreCase = true)) return@forEach
        if (isVaultRecycleBin(subfolder)) return@forEach
        if (subfolder.absolutePath == defaultAlbumPath) return@forEach

        val displayName = resolveAlbumDisplayName(subfolder, context)
        if (displayName != null) {
            val binCount = subfolder.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
            otherAlbums.add(
                VaultPhysicalAlbum(
                    name = displayName,
                    fullPath = subfolder.absolutePath,
                    folder = subfolder,
                    itemCount = binCount
                )
            )
        }
    }

    for (folder in getScopedEncryptedFolders(context, vaultRoot)) {
        val alreadyListed = otherAlbums.any { it.fullPath == folder.absolutePath } ||
            albums.any { it.fullPath == folder.absolutePath }
        val canInclude = !isVaultRecycleBin(folder) && folder.absolutePath != defaultAlbumPath && !alreadyListed
        val displayName = if (canInclude) resolveAlbumDisplayName(folder, context) else null
        if (displayName != null) {
            val binCount = folder.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
            otherAlbums.add(
                VaultPhysicalAlbum(
                    name = displayName,
                    fullPath = folder.absolutePath,
                    folder = folder,
                    itemCount = binCount
                )
            )
        }
    }

    otherAlbums.sortBy { it.name.lowercase() }
    albums.addAll(otherAlbums)
    return albums
}

// ==================== FOLDER ORIGIN METADATA (.origin) ====================

private fun normalizeOriginPath(path: String): String {
    val forward = path.trim().replace('\\', '/')
    if (forward == "/") return "/"
    return forward.trimEnd('/')
}

private fun isSameOrChildPath(pathNorm: String, rootNorm: String): Boolean {
    if (rootNorm.isEmpty()) return false
    return pathNorm.equals(rootNorm, ignoreCase = true) ||
        pathNorm.startsWith("$rootNorm/", ignoreCase = true)
}

private fun hasValidRelativeSegments(relPath: String): Boolean {
    if (relPath.isEmpty()) return true
    if (relPath.startsWith('/') || relPath.contains('\\') || relPath.contains('\u0000')) return false
    return relPath.split('/').none { it.isEmpty() || it == "." || it == ".." }
}

private fun extractRelativeSubpath(pathNorm: String, rootNorm: String): String? {
    if (!isSameOrChildPath(pathNorm, rootNorm)) return null
    return if (pathNorm.equals(rootNorm, ignoreCase = true)) {
        ""
    } else {
        pathNorm.substring(rootNorm.length + 1).takeIf { hasValidRelativeSegments(it) }
    }
}

internal fun CryptoManager.buildEncryptedFolderOrigin(
    context: Context,
    sourceFolder: File
): EncryptedFolderOrigin? {
    val parentFile = sourceFolder.parentFile ?: return null
    val parentNorm = normalizeOriginPath(parentFile.absolutePath)
    if (parentNorm.isEmpty()) return null

    val internalRootRaw = runCatching { context.internalStoragePath }.getOrDefault("")
    val internalRootNorm = normalizeOriginPath(internalRootRaw)
    var internalRel: String? = null
    if (internalRootNorm.isNotEmpty()) {
        internalRel = extractRelativeSubpath(parentNorm, internalRootNorm)
        if (internalRel == null) {
            val parentCanon = runCatching { normalizeOriginPath(parentFile.canonicalPath) }.getOrNull()
            val internalCanon = runCatching {
                normalizeOriginPath(File(internalRootRaw).canonicalPath)
            }.getOrNull()
            if (parentCanon != null && internalCanon != null) {
                internalRel = extractRelativeSubpath(parentCanon, internalCanon)
            }
        }
    }

    return if (internalRel != null) {
        EncryptedFolderOrigin(ORIGIN_STORAGE_INTERNAL, internalRel)
    } else {
        EncryptedFolderOrigin(ORIGIN_STORAGE_EXTERNAL, parentNorm)
    }
}

internal fun CryptoManager.writeEncryptedFolderOrigin(
    context: Context,
    encryptedFolder: File,
    origin: EncryptedFolderOrigin
) {
    if (!isVaultUnlocked) return
    val json = Gson().toJson(origin)
    val encrypted = encryptStringForVault(context, json, FOLDER_ORIGIN_PURPOSE)
    if (!isEncryptedVaultString(encrypted)) return

    val originFile = File(encryptedFolder, VAULT_SUBFOLDER_ORIGIN_FILE)
    if (!writeBytesAtomically(originFile, encrypted.toByteArray(Charsets.UTF_8))) {
        throw IOException("Failed to atomically write folder origin metadata")
    }
}

internal fun CryptoManager.readEncryptedFolderOrigin(folder: File): EncryptedFolderOrigin? {
    if (!isVaultUnlocked) return null
    val originFile = File(folder, VAULT_SUBFOLDER_ORIGIN_FILE)
    if (!originFile.isFile) return null

    return try {
        val content = originFile.readText(Charsets.UTF_8).trim()
        val json = if (isEncryptedVaultString(content)) {
            decryptStringFromVault(content, FOLDER_ORIGIN_PURPOSE)
        } else {
            null
        }
        val parsed = json?.let { Gson().fromJson(it, EncryptedFolderOrigin::class.java) }
        val validType = parsed != null && (
            parsed.storageType == ORIGIN_STORAGE_INTERNAL ||
                parsed.storageType == ORIGIN_STORAGE_EXTERNAL
            )
        if (validType && !parsed!!.parentPath.contains('\u0000')) parsed else null
    } catch (_: Exception) {
        null
    }
}

private fun CryptoManager.listMountedExternalOriginRoots(
    context: Context,
    internalRootNorm: String
): List<File> {
    val candidates = ArrayList<File>()
    candidates.addAll(listExternalStorageVolumeRoots(context))
    runCatching { context.sdCardPath }.getOrNull()
        ?.takeIf { it.isNotEmpty() }
        ?.let { candidates.add(File(it)) }
    runCatching { context.config.OTGPath }.getOrNull()
        ?.takeIf {
            it.isNotEmpty() &&
                !it.startsWith("otg:", ignoreCase = true) &&
                !it.startsWith("content://", ignoreCase = true)
        }
        ?.let { candidates.add(File(it)) }
    otgMountBaseOverrideForTest?.forEach { base ->
        base.listFiles()?.filter { it.isDirectory }?.let { candidates.addAll(it) }
    }

    val unique = LinkedHashMap<String, File>()
    for (root in candidates) {
        val norm = normalizeOriginPath(root.absolutePath)
        if (norm.isEmpty() || norm.equals(internalRootNorm, ignoreCase = true)) continue
        if (root.exists() && root.isDirectory) {
            unique.putIfAbsent(norm.lowercase(), root)
        }
    }
    return unique.values.toList()
}

private fun resolveInternalOriginCandidate(
    origin: EncryptedFolderOrigin,
    internalRoot: File,
    internalRootNorm: String
): Triple<File, File, Boolean>? {
    if (!hasValidRelativeSegments(origin.parentPath)) return null
    val candidate = if (origin.parentPath.isEmpty()) internalRoot else File(internalRoot, origin.parentPath)
    val candidateNorm = normalizeOriginPath(candidate.absolutePath)
    return if (isSameOrChildPath(candidateNorm, internalRootNorm)) {
        Triple(candidate, internalRoot, false)
    } else {
        null
    }
}

private fun CryptoManager.resolveExternalOriginCandidate(
    context: Context,
    origin: EncryptedFolderOrigin,
    internalRootNorm: String
): Triple<File, File, Boolean>? {
    val originParentNorm = normalizeOriginPath(origin.parentPath)
    if (originParentNorm.isEmpty() || originParentNorm.split('/').any { it == "." || it == ".." }) {
        return null
    }
    val matchedRoot = listMountedExternalOriginRoots(context, internalRootNorm).firstOrNull { root ->
        isSameOrChildPath(originParentNorm, normalizeOriginPath(root.absolutePath))
    } ?: return null

    val rootNorm = normalizeOriginPath(matchedRoot.absolutePath)
    val rel = extractRelativeSubpath(originParentNorm, rootNorm) ?: return null
    val candidate = if (rel.isEmpty()) matchedRoot else File(matchedRoot, rel)
    return Triple(candidate, matchedRoot, true)
}

private fun CryptoManager.resolveOriginCandidateAndRoot(
    context: Context,
    origin: EncryptedFolderOrigin,
    internalRoot: File,
    internalRootNorm: String
): Triple<File, File, Boolean>? {
    return if (origin.storageType == ORIGIN_STORAGE_INTERNAL) {
        resolveInternalOriginCandidate(origin, internalRoot, internalRootNorm)
    } else {
        resolveExternalOriginCandidate(context, origin, internalRootNorm)
    }
}

private fun CryptoManager.isDisallowedDecryptParent(
    context: Context,
    candidateParent: File,
    internalRoot: File,
    internalRootNorm: String,
    storageRoot: File
): Boolean {
    val candidateNorm = normalizeOriginPath(candidateParent.absolutePath)
    val storageRootNorm = normalizeOriginPath(storageRoot.absolutePath)
    val cipherRootNorm = normalizeOriginPath(File(internalRoot, CIPHER_APP_DIR_NAME).absolutePath)
    val vaultRootNorm = findVaultRoot(context)?.let { normalizeOriginPath(it.absolutePath) }
    val canonicalEscape = if (candidateParent.exists()) {
        val candidateCanon = runCatching { normalizeOriginPath(candidateParent.canonicalPath) }.getOrNull()
        val storageCanon = runCatching { normalizeOriginPath(storageRoot.canonicalPath) }.getOrNull()
        candidateCanon != null && storageCanon != null && !isSameOrChildPath(candidateCanon, storageCanon)
    } else {
        false
    }

    return !isSameOrChildPath(candidateNorm, storageRootNorm) ||
        HiddenFoldersPolicy.isAndroidRestrictedSubpath(candidateNorm, internalRootNorm) ||
        isSameOrChildPath(candidateNorm, cipherRootNorm) ||
        (vaultRootNorm != null && isSameOrChildPath(candidateNorm, vaultRootNorm)) ||
        canonicalEscape
}

private fun findExistingAncestorWithinRoot(candidateParent: File, storageRoot: File): File? {
    val rootNorm = normalizeOriginPath(storageRoot.absolutePath)
    var current: File? = candidateParent
    var found: File? = null
    var done = false
    while (current != null && !done) {
        val currentNorm = normalizeOriginPath(current.absolutePath)
        if (!isSameOrChildPath(currentNorm, rootNorm)) {
            done = true
        } else if (current.exists()) {
            found = if (current.isDirectory) current else null
            done = true
        } else if (currentNorm.equals(rootNorm, ignoreCase = true)) {
            done = true
        } else {
            current = current.parentFile
        }
    }
    return found
}

internal fun CryptoManager.resolveValidOriginParentDir(context: Context, folder: File): File? {
    if (isDefaultHiddenAlbum(folder) || isVaultRecycleBin(folder)) return null
    val origin = readEncryptedFolderOrigin(folder) ?: return null
    val internalRootRaw = runCatching { context.internalStoragePath }.getOrDefault("").trimEnd('/', '\\')
    if (internalRootRaw.isEmpty()) return null

    val internalRoot = File(internalRootRaw)
    val internalRootNorm = normalizeOriginPath(internalRoot.absolutePath)
    val resolved = resolveOriginCandidateAndRoot(
        context = context,
        origin = origin,
        internalRoot = internalRoot,
        internalRootNorm = internalRootNorm
    )
    var validParent: File? = null
    if (resolved != null) {
        val (candidateParent, storageRoot, isExternal) = resolved
        val disallowed = isDisallowedDecryptParent(
            context = context,
            candidateParent = candidateParent,
            internalRoot = internalRoot,
            internalRootNorm = internalRootNorm,
            storageRoot = storageRoot
        )
        val ancestor = if (disallowed) null else findExistingAncestorWithinRoot(candidateParent, storageRoot)
        val writable = ancestor != null && if (isExternal) canWriteToDirectory(ancestor) else ancestor.canWrite()
        if (writable) {
            validParent = candidateParent
        }
    }
    return validParent
}


/**
 * Enforces the album invariant that no folder holds two encrypted files with the same
 * original name (case-insensitive). Duplicates created before this invariant existed (or
 * by external manipulation of the vault folder) are renamed to the next collision-variant
 * name; the oldest file keeps the original name. Physical .bin paths never change, so
 * virtual album references and journal rows stay valid. Returns the number of renames.
 */
fun CryptoManager.repairDuplicateEncryptedFileNames(context: Context): Int {
    if (!isVaultUnlocked) return 0
    val vaultRoot = findVaultRoot(context) ?: return 0
    // The sweep reads every .bin header in the vault; run it once per vault per process
    // (new duplicates can only appear via entry paths that now prevent them, or via
    // external manipulation, which the next process start will repair).
    if (!duplicateRepairDoneRoots.add(vaultRoot.absolutePath)) return 0
    val binFolder = getVaultRecycleBin(context)
    val binPath = binFolder?.absolutePath

    val byParent = vaultRoot.walkTopDown()
        .onEnter { dir -> binPath == null || dir.absolutePath != binPath }
        .filter { it.isFile && isEncryptedBinFile(it) }
        .groupBy { it.parentFile }

    var renamedCount = 0
    byParent.forEach { (_, binFiles) ->
        renamedCount += repairDuplicateNamesInFolder(binFiles)
    }
    return renamedCount
}

private fun CryptoManager.repairDuplicateNamesInFolder(binFiles: List<File>): Int {
    val entries = binFiles.mapNotNull { file ->
        readMetadata(file, includeThumbnail = false, cacheResult = false)?.let { file to it }
    }
    val byName = entries.groupBy { it.second.originalName.lowercase(Locale.ROOT) }
    val takenNames = byName.keys.toMutableSet()
    var renamedCount = 0
    byName.values.forEach { duplicates ->
        if (duplicates.size < 2) return@forEach
        val sorted = duplicates.sortedWith(
            compareBy({ it.second.lastModified }, { it.first.absolutePath })
        )
        sorted.drop(1).forEach { (binFile, meta) ->
            val candidate = nextFreeCollisionName(meta.originalName, takenNames)
            if (renameEncryptedFile(binFile, candidate)) {
                takenNames.add(candidate.lowercase(Locale.ROOT))
                renamedCount++
            }
        }
    }
    return renamedCount
}

private fun CryptoManager.nextFreeCollisionName(originalName: String, takenNames: Set<String>): String {
    var copyIndex = 1
    var candidate = formatCollisionFileName(originalName, copyIndex)
    while (candidate.lowercase(Locale.ROOT) in takenNames) {
        copyIndex++
        candidate = formatCollisionFileName(originalName, copyIndex)
    }
    return candidate
}

/**
 * Enforces unique album display names among sibling folders under the vault, mirroring
 * the plain-filesystem rule and the unique-original-name rule for files. Pre-existing
 * duplicates (e.g. two albums encrypted from same-named plain folders without merging)
 * are renamed to the next collision variant; the default album always keeps its name.
 * Runs once per vault per process, from unlock-time reconciliation. Returns rename count.
 */
fun CryptoManager.repairDuplicateEncryptedAlbumNames(context: Context): Int {
    if (!isVaultUnlocked) return 0
    val vaultRoot = findVaultRoot(context) ?: return 0
    if (!duplicateAlbumRepairDoneRoots.add(vaultRoot.absolutePath)) return 0
    val binPath = getVaultRecycleBin(context)?.absolutePath

    val foldersByParent = vaultRoot.walkTopDown()
        .onEnter { dir -> binPath == null || dir.absolutePath != binPath }
        .filter { it.isDirectory && it.absolutePath != vaultRoot.absolutePath }
        .groupBy { it.parentFile }

    var renamedCount = 0
    foldersByParent.forEach { (parentDir, childDirs) ->
        if (parentDir == null) return@forEach
        renamedCount += repairDuplicateAlbumNamesIn(context, childDirs)
    }
    return renamedCount
}

private fun CryptoManager.repairDuplicateAlbumNamesIn(
    context: Context,
    childDirs: List<File>
): Int {
    val entries = childDirs.mapNotNull { dir ->
        getDecryptedRawFolderName(dir)?.let { dir to it }
    }.filter { (dir, _) -> !isVaultRecycleBin(dir) }
    val byName = entries.groupBy { it.second.lowercase(Locale.ROOT) }
    val takenNames = byName.keys.toMutableSet()
    var renamedCount = 0
    byName.values.forEach { duplicates ->
        if (duplicates.size < 2) return@forEach
        val sorted = duplicates.sortedWith(
            compareByDescending<Pair<File, String>> { isDefaultAlbumRawName(it.second) }
                .thenBy { it.first.absolutePath }
        )
        sorted.drop(1).forEach { (folder, displayName) ->
            val candidate = nextFreeCollisionName(displayName, takenNames)
            runCatching { writeEncryptedFolderMeta(context, folder, candidate) }
                .onSuccess {
                    takenNames.add(candidate.lowercase(Locale.ROOT))
                    renamedCount++
                }
        }
    }
    return renamedCount
}
