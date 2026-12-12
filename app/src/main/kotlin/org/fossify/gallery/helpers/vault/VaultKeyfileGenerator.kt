package org.fossify.gallery.helpers.vault

import android.content.Context
import android.net.Uri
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
        return try {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(generated.xmlBytes)
                out.flush()
                true
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }
}
