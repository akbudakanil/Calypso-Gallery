package org.fossify.gallery.helpers.vault

import android.content.Context
import androidx.core.content.edit
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.helpers.SORT_FOLDER_PREFIX
import org.fossify.gallery.extensions.isHiddenVirtualAlbumPath
import org.fossify.gallery.helpers.CUSTOM_SORTING_DISABLED_PREFIX
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.decryptStringFromVault
import org.fossify.gallery.helpers.encryptStringForVault
import org.fossify.gallery.helpers.isEncryptedFolderPath
import org.fossify.gallery.helpers.isEncryptedVaultString
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Encrypts per-album custom sorting preferences for encrypted vault folders and hidden virtual
 * albums inside a single `FVSTR:` AEAD blob so no vault-folder path or sorting bitmask is stored
 * in plaintext `SharedPreferences`.
 *
 * The decrypted in-memory maps are populated lazily while the vault is unlocked and wiped on
 * every vault lock (`CryptoManager.clearViewingCachesOnly()` / `lockVaultInternal()`).
 */
internal object VaultSortingPrefs {
    internal const val PREF_ENCRYPTED_VAULT_SORTING = "vault_encrypted_folder_sorting"
    internal const val PURPOSE = "vault_folder_sorting"

    private val lock = Any()
    private var loadedForUnlockedSession = false
    private val sortingMap = HashMap<String, Int>()
    private val disabledSet = HashSet<String>()

    fun isVaultSortingPath(context: Context, path: String): Boolean {
        if (path.isEmpty()) return false
        return context.isHiddenVirtualAlbumPath(path) ||
            CryptoManager.isEncryptedFile(path) ||
            CryptoManager.isEncryptedFolderPath(context, path)
    }

    fun getCustomSorting(context: Context, path: String): Int? {
        if (!CryptoManager.isVaultUnlocked) return null
        val normalized = normalize(path)
        synchronized(lock) {
            ensureLoadedLocked(context)
            return sortingMap[normalized]
        }
    }

    fun hasCustomSorting(context: Context, path: String): Boolean {
        return getCustomSorting(context, path) != null
    }

    fun saveCustomSorting(context: Context, path: String, sorting: Int) {
        if (!CryptoManager.isVaultUnlocked) return
        val normalized = normalize(path)
        synchronized(lock) {
            ensureLoadedLocked(context)
            sortingMap[normalized] = sorting
            disabledSet.remove(normalized)
            persistLocked(context)
        }
    }

    fun removeCustomSorting(context: Context, path: String) {
        if (!CryptoManager.isVaultUnlocked) return
        val normalized = normalize(path)
        synchronized(lock) {
            ensureLoadedLocked(context)
            val changed = sortingMap.remove(normalized) != null
            if (changed) {
                persistLocked(context)
            }
        }
    }

    fun isCustomSortingDisabled(context: Context, path: String): Boolean {
        if (!CryptoManager.isVaultUnlocked) return false
        val normalized = normalize(path)
        synchronized(lock) {
            ensureLoadedLocked(context)
            return normalized in disabledSet
        }
    }

    fun setCustomSortingDisabled(context: Context, path: String, disabled: Boolean) {
        if (!CryptoManager.isVaultUnlocked) return
        val normalized = normalize(path)
        synchronized(lock) {
            ensureLoadedLocked(context)
            val changed = if (disabled) {
                val removedSort = sortingMap.remove(normalized) != null
                disabledSet.add(normalized) || removedSort
            } else {
                disabledSet.remove(normalized)
            }
            if (changed) {
                persistLocked(context)
            }
        }
    }

    fun clearRamCache() {
        synchronized(lock) {
            loadedForUnlockedSession = false
            sortingMap.clear()
            disabledSet.clear()
        }
    }

    private fun ensureLoadedLocked(context: Context) {
        if (loadedForUnlockedSession) return
        sortingMap.clear()
        disabledSet.clear()

        val prefs = context.getSharedPrefs()
        val stored = prefs.getString(PREF_ENCRYPTED_VAULT_SORTING, null)
        if (!stored.isNullOrEmpty() && CryptoManager.isEncryptedVaultString(stored)) {
            val json = runCatching { CryptoManager.decryptStringFromVault(stored, PURPOSE) }.getOrNull()
            if (!json.isNullOrEmpty()) {
                parseSortingJson(json, sortingMap, disabledSet)
            }
        }

        if (migrateLegacyPlaintext(context, prefs, sortingMap, disabledSet)) {
            persistLocked(context)
        }
        loadedForUnlockedSession = true
    }

    private fun persistLocked(context: Context) {
        if (!CryptoManager.isVaultUnlocked) return
        val prefs = context.getSharedPrefs()
        if (sortingMap.isEmpty() && disabledSet.isEmpty()) {
            prefs.edit { remove(PREF_ENCRYPTED_VAULT_SORTING) }
            return
        }
        val sortingObj = JSONObject()
        sortingMap.forEach { (k, v) -> sortingObj.put(k, v) }
        val disabledArr = JSONArray()
        disabledSet.forEach { disabledArr.put(it) }
        val root = JSONObject()
            .put(KEY_SORTING, sortingObj)
            .put(KEY_DISABLED, disabledArr)
        val encrypted = runCatching {
            CryptoManager.encryptStringForVault(context, root.toString(), PURPOSE)
        }.getOrNull() ?: return
        if (CryptoManager.isEncryptedVaultString(encrypted)) {
            prefs.edit { putString(PREF_ENCRYPTED_VAULT_SORTING, encrypted) }
        }
    }
}

private const val KEY_SORTING = "sorting"
private const val KEY_DISABLED = "disabled"

private fun normalize(path: String): String = path.lowercase(Locale.getDefault())

private fun parseSortingJson(
    json: String,
    sortingMap: MutableMap<String, Int>,
    disabledSet: MutableSet<String>,
) {
    runCatching {
        val root = JSONObject(json)
        val sortingObj = root.optJSONObject(KEY_SORTING)
        if (sortingObj != null) {
            val keys = sortingObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                sortingMap[key] = sortingObj.optInt(key)
            }
        }
        val disabledArr = root.optJSONArray(KEY_DISABLED)
        if (disabledArr != null) {
            for (i in 0 until disabledArr.length()) {
                val key = disabledArr.optString(i)
                if (key.isNotEmpty()) {
                    disabledSet.add(key)
                }
            }
        }
    }
}

private fun migrateLegacyPlaintext(
    context: Context,
    prefs: android.content.SharedPreferences,
    sortingMap: MutableMap<String, Int>,
    disabledSet: MutableSet<String>,
): Boolean {
    val keysToRemove = ArrayList<String>()
    for ((key, value) in prefs.all) {
        if (tryMigrateEntry(context, key, value, sortingMap, disabledSet)) {
            keysToRemove.add(key)
        }
    }
    if (keysToRemove.isEmpty()) return false
    prefs.edit {
        keysToRemove.forEach { remove(it) }
    }
    return true
}

private fun tryMigrateEntry(
    context: Context,
    key: String,
    value: Any?,
    sortingMap: MutableMap<String, Int>,
    disabledSet: MutableSet<String>,
): Boolean = when {
    key.startsWith(SORT_FOLDER_PREFIX) && value is Int -> {
        val rawPath = key.removePrefix(SORT_FOLDER_PREFIX)
        val isVault = VaultSortingPrefs.isVaultSortingPath(context, rawPath)
        if (isVault) sortingMap.putIfAbsent(normalize(rawPath), value)
        isVault
    }
    key.startsWith(CUSTOM_SORTING_DISABLED_PREFIX) && value is Boolean -> {
        val rawPath = key.removePrefix(CUSTOM_SORTING_DISABLED_PREFIX)
        val isVault = VaultSortingPrefs.isVaultSortingPath(context, rawPath)
        if (isVault && value) disabledSet.add(normalize(rawPath))
        isVault
    }
    else -> false
}
