package org.fossify.gallery.helpers.vault

import android.content.Context
import android.net.Uri
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Generates KeePass 2.x XML v2.0 `.keyx` files with 256-bit unseeded CSPRNG material and
 * a 4-byte SHA-256 verification Hash attribute (ADR 0012 O5-A).
 */
object VaultKeyfileGenerator {
    const val DEFAULT_KEYX_FILENAME = "calypso-vault.keyx"
    private const val HASH_PREFIX_BYTES = 4
    private const val BYTE_MASK = 0xff

    class GeneratedKeyfile(
        val xmlBytes: ByteArray,
        val material: ByteArray
    ) {
        fun wipe() {
            xmlBytes.fill(0)
            material.fill(0)
        }
    }

    fun generate(): GeneratedKeyfile {
        val material = ByteArray(VaultKeyfileParser.KEYFILE_MATERIAL_BYTES)
        SecureRandom().nextBytes(material)
        val digest = MessageDigest.getInstance("SHA-256").digest(material)
        val hashHex = buildString(HASH_PREFIX_BYTES * 2) {
            for (i in 0 until HASH_PREFIX_BYTES) {
                append("%02X".format(digest[i].toInt() and BYTE_MASK))
            }
        }
        digest.fill(0)

        val keyHex = buildString(material.size * 2) {
            for (b in material) {
                append("%02X".format(b.toInt() and BYTE_MASK))
            }
        }
        val xml = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<KeyFile>\n")
            append("\t<Meta>\n")
            append("\t\t<Version>2.0</Version>\n")
            append("\t</Meta>\n")
            append("\t<Key>\n")
            append("\t\t<Data Hash=\"")
            append(hashHex)
            append("\">")
            append(keyHex)
            append("</Data>\n")
            append("\t</Key>\n")
            append("</KeyFile>\n")
        }
        return GeneratedKeyfile(
            xmlBytes = xml.toByteArray(Charsets.UTF_8),
            material = material
        )
    }

    fun writeToUri(context: Context, uri: Uri, generated: GeneratedKeyfile): Boolean {
        val wrote = writeBytesToUri(context, uri, generated.xmlBytes)
        return wrote && verifyWrittenKeyx(context, uri, generated.material)
    }

    private fun writeBytesToUri(context: Context, uri: Uri, xmlBytes: ByteArray): Boolean {
        return try {
            val resolver = context.contentResolver
            val pfd = openTruncatingOrWriteDescriptor(resolver, uri)
            if (pfd != null) {
                writeViaFileDescriptor(pfd, xmlBytes)
            } else {
                writeViaOutputStream(resolver, uri, xmlBytes)
            }
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: UnsupportedOperationException) {
            false
        }
    }

    private fun openTruncatingOrWriteDescriptor(
        resolver: android.content.ContentResolver,
        uri: Uri
    ): android.os.ParcelFileDescriptor? {
        val truncating = try {
            resolver.openFileDescriptor(uri, "wt")
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }
        return truncating ?: resolver.openFileDescriptor(uri, "w")
    }

    private fun writeViaFileDescriptor(
        pfd: android.os.ParcelFileDescriptor,
        xmlBytes: ByteArray
    ): Boolean {
        pfd.use { descriptor ->
            FileOutputStream(descriptor.fileDescriptor).use { out ->
                out.write(xmlBytes)
                runCatching { out.channel.truncate(xmlBytes.size.toLong()) }
                out.flush()
                runCatching { descriptor.fileDescriptor.sync() }
            }
        }
        return true
    }

    private fun writeViaOutputStream(
        resolver: android.content.ContentResolver,
        uri: Uri,
        xmlBytes: ByteArray
    ): Boolean {
        val truncating = try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }
        val stream = truncating ?: resolver.openOutputStream(uri) ?: return false
        stream.use { out ->
            out.write(xmlBytes)
            out.flush()
        }
        return true
    }

    private fun verifyWrittenKeyx(
        context: Context,
        uri: Uri,
        expectedMaterial: ByteArray
    ): Boolean {
        val parsed = VaultKeyfileParser.parseUri(context, uri, DEFAULT_KEYX_FILENAME)
        return if (parsed is VaultKeyfileParser.KeyfileParseResult.Success) {
            try {
                parsed.isKeyx && MessageDigest.isEqual(parsed.material, expectedMaterial)
            } finally {
                parsed.wipe()
            }
        } else {
            false
        }
    }
}
