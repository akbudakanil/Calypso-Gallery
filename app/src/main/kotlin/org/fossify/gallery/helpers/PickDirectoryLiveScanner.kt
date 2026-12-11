package org.fossify.gallery.helpers

import android.os.Environment
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.isMediaFile
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.NOMEDIA
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.createDirectoryFromMedia
import org.fossify.gallery.extensions.getDistinctPath
import org.fossify.gallery.extensions.getFolderNameFromPath
import org.fossify.gallery.extensions.getPathLocation
import org.fossify.gallery.extensions.isCipherSystemPath
import org.fossify.gallery.extensions.isEncryptedVaultAlbum
import org.fossify.gallery.extensions.isVirtualAlbum
import org.fossify.gallery.extensions.isVirtualAlbumPath
import org.fossify.gallery.extensions.shouldFolderBeVisible
import org.fossify.gallery.extensions.storeDirectoryItems
import org.fossify.gallery.models.Directory
import java.io.File
import java.util.Locale

internal fun BaseSimpleActivity.appendVaultDestinationDirectories(allDirs: ArrayList<Directory>) {
    if (!CryptoManager.isVaultUnlocked) return
    CryptoManager.getOrCreateDefaultHiddenAlbum(this)
    val encryptedAlbums = CryptoManager.getVaultDestinationAlbums(this)
    encryptedAlbums.forEach { album ->
        val alreadyPresent = allDirs.any { d -> d.path.equals(album.fullPath, true) }
        if (!CryptoManager.isVaultRecycleBin(album.folder) && !alreadyPresent) {
            val firstTmb = album.folder.listFiles()?.firstOrNull { f ->
                f.isFile && CryptoManager.isEncryptedFile(f.name)
            }?.absolutePath ?: ""
            allDirs.add(
                Directory(
                    id = null,
                    path = album.fullPath,
                    tmb = firstTmb,
                    name = album.name,
                    mediaCnt = album.itemCount,
                    modified = album.folder.lastModified(),
                    taken = album.folder.lastModified(),
                    size = 0L,
                    location = LOCATION_INTERNAL,
                    types = TYPE_IMAGES or TYPE_VIDEOS,
                    sortValue = ""
                )
            )
        }
    }
}

internal fun BaseSimpleActivity.scanLiveUnencryptedDirectories(
    effectiveMode: PickDirectoryMode,
    forceShowHiddenAndExcluded: Boolean,
    ignoreMediaFilter: Boolean,
    noMediaFolders: ArrayList<String>,
    cachedDbKeys: Set<String>,
    isAborted: () -> Boolean
): ArrayList<Directory>? {
    val snapshot = MediaFetcher(this, isSecretVaultView = false).loadMediaStoreSnapshot(
        isPickImage = false,
        isPickVideo = false,
        favoritePaths = ArrayList(),
        getProperDateTaken = false,
        filterMediaOverride = if (ignoreMediaFilter) CopyMovePolicy.allMediaTypesFilter() else null
    )
    if (isAborted()) return null

    val showExcludedInScope = config.temporarilyShowExcluded || forceShowHiddenAndExcluded
    val showHiddenFoldersInScope = config.temporarilyShowHiddenFolders || forceShowHiddenAndExcluded
    val excludedPaths = if (showExcludedInScope) HashSet() else config.excludedFolders
    val includedPaths = config.includedFolders
    val folderNoMediaStatuses = HashMap<String, Boolean>(noMediaFolders.size).apply {
        noMediaFolders.forEach { folder -> put("$folder/$NOMEDIA", true) }
    }

    val liveDirs = ArrayList<Directory>()
    val liveDistinctKeys = HashSet<String>()
    collectMediaStoreDirectories(
        snapshot = snapshot,
        excludedPaths = excludedPaths,
        includedPaths = includedPaths,
        showHiddenFoldersInScope = showHiddenFoldersInScope,
        folderNoMediaStatuses = folderNoMediaStatuses,
        noMediaFolders = noMediaFolders,
        liveDirs = liveDirs,
        liveDistinctKeys = liveDistinctKeys
    )
    collectIncludedDirectories(includedPaths, liveDirs, liveDistinctKeys)
    collectCandidateDiskDirectories(
        effectiveMode = effectiveMode,
        showExcludedInScope = showExcludedInScope,
        excludedPaths = excludedPaths,
        includedPaths = includedPaths,
        showHiddenFoldersInScope = showHiddenFoldersInScope,
        folderNoMediaStatuses = folderNoMediaStatuses,
        liveDirs = liveDirs,
        liveDistinctKeys = liveDistinctKeys
    )

    val newFoldersToCache = liveDirs.filterTo(ArrayList()) { dir ->
        !dir.isVirtualAlbum() &&
            !CryptoManager.isEncryptedFolderPath(this, dir.path) &&
            dir.path != config.tempFolderPath &&
            dir.path.getDistinctPath() !in cachedDbKeys
    }
    if (newFoldersToCache.isNotEmpty()) {
        storeDirectoryItems(newFoldersToCache)
    }

    return if (isAborted()) null else liveDirs
}

private fun BaseSimpleActivity.isVaultOrSystemFolder(folderPath: String): Boolean {
    return CryptoManager.isEncryptedFolderPath(this, folderPath) ||
        isEncryptedVaultAlbum(folderPath) ||
        isCipherSystemPath(folderPath) ||
        CryptoManager.isVaultRecycleBinPath(this, folderPath)
}

private data class MediaStoreScanContext(
    val snapshot: MediaFetcher.MediaStoreSnapshot,
    val excludedPaths: MutableSet<String>,
    val includedPaths: MutableSet<String>,
    val showHiddenFoldersInScope: Boolean,
    val folderNoMediaStatuses: HashMap<String, Boolean>,
    val albumCovers: ArrayList<org.fossify.gallery.models.AlbumCover>,
    val hiddenString: String,
    val noMediaFolders: ArrayList<String>
) {
    val defaultLocale: Locale = Locale.getDefault()
}

private fun BaseSimpleActivity.collectMediaStoreDirectories(
    snapshot: MediaFetcher.MediaStoreSnapshot,
    excludedPaths: MutableSet<String>,
    includedPaths: MutableSet<String>,
    showHiddenFoldersInScope: Boolean,
    folderNoMediaStatuses: HashMap<String, Boolean>,
    noMediaFolders: ArrayList<String>,
    liveDirs: ArrayList<Directory>,
    liveDistinctKeys: HashSet<String>
) {
    val scanContext = MediaStoreScanContext(
        snapshot = snapshot,
        excludedPaths = excludedPaths,
        includedPaths = includedPaths,
        showHiddenFoldersInScope = showHiddenFoldersInScope,
        folderNoMediaStatuses = folderNoMediaStatuses,
        albumCovers = config.parseAlbumCovers(),
        hiddenString = getString(R.string.hidden),
        noMediaFolders = noMediaFolders
    )

    snapshot.mediaFolders.forEach { folderPath ->
        val dir = buildMediaStoreDirectory(folderPath, scanContext)
        if (dir != null && liveDistinctKeys.add(dir.path.getDistinctPath())) {
            liveDirs.add(dir)
        }
    }
}

private fun BaseSimpleActivity.buildMediaStoreDirectory(
    folderPath: String,
    ctx: MediaStoreScanContext
): Directory? {
    if (isVaultOrSystemFolder(folderPath)) return null
    val isVisible = folderPath.shouldFolderBeVisible(
        excludedPaths = ctx.excludedPaths,
        includedPaths = ctx.includedPaths,
        showHidden = ctx.showHiddenFoldersInScope,
        folderNoMediaStatuses = ctx.folderNoMediaStatuses
    ) { p, hasNoMedia ->
        ctx.folderNoMediaStatuses[p] = hasNoMedia
    }
    val folderMedia = if (isVisible) ctx.snapshot.folderMedia[folderPath.lowercase(ctx.defaultLocale)] else null
    if (folderMedia.isNullOrEmpty()) return null

    return createDirectoryFromMedia(
        path = folderPath,
        curMedia = folderMedia,
        albumCovers = ctx.albumCovers,
        hiddenString = ctx.hiddenString,
        includedFolders = ctx.includedPaths,
        getProperFileSize = false,
        noMediaFolders = ctx.noMediaFolders
    )
}

private fun BaseSimpleActivity.collectIncludedDirectories(
    includedPaths: Set<String>,
    liveDirs: ArrayList<Directory>,
    liveDistinctKeys: HashSet<String>
) {
    includedPaths.forEach { includedPath ->
        val distinctKey = includedPath.getDistinctPath()
        if (includedPath.isNotEmpty() && !isVaultOrSystemFolder(includedPath) && distinctKey !in liveDistinctKeys) {
            val folder = File(includedPath)
            val mediaFiles = if (folder.exists() && folder.isDirectory) {
                folder.listFiles()?.filter { f -> f.isFile && f.path.isMediaFile() }.orEmpty()
            } else {
                emptyList()
            }
            if (mediaFiles.isNotEmpty()) {
                liveDistinctKeys.add(distinctKey)
                liveDirs.add(buildDiskDirectory(includedPath, folder, mediaFiles))
            }
        }
    }
}

private fun BaseSimpleActivity.collectCandidateDiskDirectories(
    effectiveMode: PickDirectoryMode,
    showExcludedInScope: Boolean,
    excludedPaths: MutableSet<String>,
    includedPaths: MutableSet<String>,
    showHiddenFoldersInScope: Boolean,
    folderNoMediaStatuses: HashMap<String, Boolean>,
    liveDirs: ArrayList<Directory>,
    liveDistinctKeys: HashSet<String>
) {
    val candidateDiskFolders = LinkedHashSet<String>().apply {
        addAll(config.everShownFolders)
        add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM).toString())
        add("${Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)}/Camera")
        add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString())
        if (showExcludedInScope) addAll(config.excludedFolders)
    }
    val showHiddenMedia = CopyMovePolicy.shouldShowHiddenMediaInPicker(
        mode = effectiveMode,
        showHiddenMedia = config.showHiddenMedia,
        shouldShowHidden = config.shouldShowHidden
    )

    candidateDiskFolders.forEach { folderPath ->
        val distinctKey = folderPath.getDistinctPath()
        val dir = if (distinctKey !in liveDistinctKeys) {
            buildCandidateDiskDirectory(
                folderPath = folderPath,
                excludedPaths = excludedPaths,
                includedPaths = includedPaths,
                showHiddenFoldersInScope = showHiddenFoldersInScope,
                folderNoMediaStatuses = folderNoMediaStatuses,
                showHiddenMedia = showHiddenMedia
            )
        } else {
            null
        }
        if (dir != null) {
            liveDistinctKeys.add(distinctKey)
            liveDirs.add(dir)
        }
    }
}

private fun BaseSimpleActivity.buildCandidateDiskDirectory(
    folderPath: String,
    excludedPaths: MutableSet<String>,
    includedPaths: MutableSet<String>,
    showHiddenFoldersInScope: Boolean,
    folderNoMediaStatuses: HashMap<String, Boolean>,
    showHiddenMedia: Boolean
): Directory? {
    val isSpecial = folderPath.isEmpty() ||
        folderPath == FAVORITES ||
        folderPath == RECYCLE_BIN ||
        folderPath.isVirtualAlbumPath()
    if (isSpecial || isVaultOrSystemFolder(folderPath) || ShareMetadataSanitizer.isShareTempPath(folderPath)) {
        return null
    }
    val isVisible = folderPath.shouldFolderBeVisible(
        excludedPaths = excludedPaths,
        includedPaths = includedPaths,
        showHidden = showHiddenFoldersInScope,
        folderNoMediaStatuses = folderNoMediaStatuses
    ) { p, hasNoMedia ->
        folderNoMediaStatuses[p] = hasNoMedia
    }
    val folder = if (isVisible) File(folderPath) else return null
    if (!folder.exists() || !folder.isDirectory) return null
    val mediaFiles = folder.listFiles()?.filter { f ->
        f.isFile && f.path.isMediaFile() && (showHiddenMedia || !f.name.startsWith('.'))
    }.orEmpty()
    return if (mediaFiles.isNotEmpty()) buildDiskDirectory(folderPath, folder, mediaFiles) else null
}

private fun BaseSimpleActivity.buildDiskDirectory(
    folderPath: String,
    folder: File,
    mediaFiles: List<File>
): Directory {
    return Directory(
        id = null,
        path = folderPath,
        tmb = mediaFiles.first().absolutePath,
        name = getFolderNameFromPath(folderPath),
        mediaCnt = mediaFiles.size,
        modified = folder.lastModified(),
        taken = folder.lastModified(),
        size = 0L,
        location = getPathLocation(folderPath),
        types = CopyMovePolicy.allMediaTypesFilter(),
        sortValue = ""
    )
}
