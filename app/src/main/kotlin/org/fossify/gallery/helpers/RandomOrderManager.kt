package org.fossify.gallery.helpers

import android.os.SystemClock
import org.fossify.gallery.models.Directory
import org.fossify.gallery.models.Medium
import org.fossify.gallery.models.ThumbnailItem
import java.util.Locale
import kotlin.random.Random

const val RANDOM_ORDER_EXPIRY_MS = VAULT_AUTO_LOCK_TIMEOUT_MS

/**
 * Maintains session-stable random orderings for directory and media views across
 * cache-to-scan updates, screen transitions, and item viewing, expiring only after
 * prolonged backgrounding (>= 30 minutes, aligned with [VAULT_AUTO_LOCK_TIMEOUT_MS])
 * or explicit user refresh/shuffle actions.
 */
object RandomOrderManager {
    private const val VAULT_SHOW_ALL_SCOPE = "vault_show_all"
    private val lock = Any()
    private var lastBackgroundedAtMs = 0L
    private var sessionGeneration = 1L
    private val directoryOrders = HashMap<String, ArrayList<String>>()
    private val mediaOrders = HashMap<String, ArrayList<String>>()

    private fun elapsedNowMs(): Long =
        runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }

    fun normalizeScopeKey(scopeKey: String): String {
        return if (scopeKey.isEmpty() || scopeKey == SHOW_ALL) {
            SHOW_ALL
        } else {
            scopeKey.trimEnd('/').lowercase(Locale.ROOT)
        }
    }

    fun onAppBackgrounded(nowMs: Long = elapsedNowMs()) {
        synchronized(lock) {
            lastBackgroundedAtMs = nowMs
        }
    }

    fun onAppForegrounded(nowMs: Long = elapsedNowMs()): Boolean {
        synchronized(lock) {
            val expired = lastBackgroundedAtMs > 0L && nowMs - lastBackgroundedAtMs >= RANDOM_ORDER_EXPIRY_MS
            lastBackgroundedAtMs = 0L
            if (expired) {
                directoryOrders.clear()
                mediaOrders.clear()
                sessionGeneration++
            }
            return expired
        }
    }

    fun getSessionGeneration(): Long {
        synchronized(lock) {
            return sessionGeneration
        }
    }

    fun sortDirectoriesRandomly(
        dirs: ArrayList<Directory>,
        scopeKey: String = "default",
        random: Random = Random.Default
    ): ArrayList<Directory> {
        if (dirs.size <= 1) {
            return ArrayList(dirs)
        }

        synchronized(lock) {
            val stored = directoryOrders[scopeKey]
            if (stored == null || stored.isEmpty()) {
                val shuffled = ArrayList(dirs)
                shuffled.shuffle(random)
                directoryOrders[scopeKey] = shuffled.mapTo(ArrayList(shuffled.size)) { it.path }
                return shuffled
            }

            val indexByPath = HashMap<String, Int>(stored.size)
            stored.forEachIndexed { index, path ->
                indexByPath[path] = index
            }

            val known = ArrayList<Directory>(dirs.size)
            val unknown = ArrayList<Directory>()
            for (dir in dirs) {
                if (indexByPath.containsKey(dir.path)) {
                    known.add(dir)
                } else {
                    unknown.add(dir)
                }
            }

            known.sortBy { indexByPath[it.path] }
            if (unknown.isNotEmpty()) {
                unknown.shuffle(random)
                stored.addAll(0, unknown.map { it.path })
            }

            return ArrayList<Directory>(known.size + unknown.size).apply {
                addAll(unknown)
                addAll(known)
            }
        }
    }

    fun sortMediaRandomly(
        media: ArrayList<Medium>,
        scopeKey: String,
        random: Random = Random.Default
    ) {
        if (media.size <= 1) {
            return
        }

        val key = normalizeScopeKey(scopeKey)
        synchronized(lock) {
            val stored = mediaOrders[key]
            if (stored == null || stored.isEmpty()) {
                media.shuffle(random)
                mediaOrders[key] = media.mapTo(ArrayList(media.size)) { it.path }
                return
            }

            val indexByPath = HashMap<String, Int>(stored.size)
            stored.forEachIndexed { index, path ->
                indexByPath[path] = index
            }

            val known = ArrayList<Medium>(media.size)
            val unknown = ArrayList<Medium>()
            for (medium in media) {
                if (indexByPath.containsKey(medium.path)) {
                    known.add(medium)
                } else {
                    unknown.add(medium)
                }
            }

            known.sortBy { indexByPath[it.path] }
            if (unknown.isNotEmpty()) {
                unknown.shuffle(random)
                stored.addAll(0, unknown.map { it.path })
            }

            media.clear()
            media.addAll(unknown)
            media.addAll(known)
        }
    }

    fun setMediaOrder(scopeKey: String, orderedPaths: List<String>) {
        val key = normalizeScopeKey(scopeKey)
        synchronized(lock) {
            mediaOrders[key] = ArrayList(orderedPaths.distinct())
        }
    }

    /**
     * Reorders an in-memory [ThumbnailItem] list (containing only [Medium] items) to match the
     * stored random order for [scopeKey]. Returns true when the list order changed.
     */
    fun applyStoredMediaOrderToThumbnailItems(items: ArrayList<ThumbnailItem>, scopeKey: String): Boolean {
        if (items.size <= 1 || items.any { it !is Medium }) {
            return false
        }
        val key = normalizeScopeKey(scopeKey)
        val reordered = synchronized(lock) {
            val stored = mediaOrders[key]
            if (stored.isNullOrEmpty()) {
                null
            } else {
                val indexByPath = HashMap<String, Int>(stored.size)
                stored.forEachIndexed { index, path -> indexByPath[path] = index }
                val known = ArrayList<Medium>(items.size)
                val unknown = ArrayList<Medium>()
                for (item in items) {
                    val medium = item as Medium
                    if (indexByPath.containsKey(medium.path)) known.add(medium) else unknown.add(medium)
                }
                known.sortBy { indexByPath[it.path] }
                ArrayList<ThumbnailItem>(items.size).apply {
                    addAll(unknown)
                    addAll(known)
                }
            }
        } ?: return false

        val changed = items.indices.any { (items[it] as Medium).path != (reordered[it] as Medium).path }
        if (changed) {
            items.clear()
            items.addAll(reordered)
        }
        return changed
    }

    fun onPathRenamed(oldPath: String, newPath: String) {
        if (oldPath == newPath) {
            return
        }

        synchronized(lock) {
            for (order in directoryOrders.values) {
                for (i in order.indices) {
                    if (order[i] == oldPath) {
                        order[i] = newPath
                    }
                }
            }
            for (order in mediaOrders.values) {
                for (i in order.indices) {
                    if (order[i] == oldPath) {
                        order[i] = newPath
                    }
                }
            }
        }
    }

    fun invalidateDirectoryOrder(scopeKey: String? = null) {
        synchronized(lock) {
            if (scopeKey == null) {
                directoryOrders.clear()
            } else {
                directoryOrders.remove(scopeKey)
            }
        }
    }

    fun invalidateMediaScope(scopeKey: String) {
        val key = normalizeScopeKey(scopeKey)
        synchronized(lock) {
            mediaOrders.remove(key)
        }
    }

    /**
     * Purges vault-specific random order entries on full vault session expiry or explicit vault
     * exit while preserving normal unencrypted gallery orderings.
     */
    fun clearVaultOrders(vaultRootPath: String? = null) {
        val normalizedRoot = vaultRootPath?.trimEnd('/', '\\')?.lowercase(Locale.ROOT).orEmpty()
        synchronized(lock) {
            mediaOrders.remove(VAULT_SHOW_ALL_SCOPE)
            val mediaIter = mediaOrders.entries.iterator()
            while (mediaIter.hasNext()) {
                val (scopeKey, orderedPaths) = mediaIter.next()
                val matchesRoot = normalizedRoot.isNotEmpty() && isPathUnderRoot(scopeKey, normalizedRoot)
                val holdsEncrypted = orderedPaths.any { path ->
                    CryptoManager.isEncryptedFile(path) ||
                        (normalizedRoot.isNotEmpty() && isPathUnderRoot(path.lowercase(Locale.ROOT), normalizedRoot))
                }
                if (matchesRoot || holdsEncrypted) {
                    mediaIter.remove()
                }
            }

            if (normalizedRoot.isNotEmpty()) {
                for (order in directoryOrders.values) {
                    order.removeAll { path -> isPathUnderRoot(path.lowercase(Locale.ROOT), normalizedRoot) }
                }
            }
        }
    }

    private fun isPathUnderRoot(candidateLower: String, rootLower: String): Boolean {
        return candidateLower == rootLower ||
            candidateLower.startsWith("$rootLower/") ||
            candidateLower.startsWith("$rootLower\\")
    }

    internal fun resetForTests() {
        synchronized(lock) {
            lastBackgroundedAtMs = 0L
            sessionGeneration = 1L
            directoryOrders.clear()
            mediaOrders.clear()
        }
    }
}
