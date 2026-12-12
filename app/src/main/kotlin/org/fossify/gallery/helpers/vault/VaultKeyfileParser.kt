package org.fossify.gallery.helpers.vault

import android.content.Context
import android.net.Uri
import org.w3c.dom.Element
import org.xml.sax.SAXException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException

private const val MAX_KEYX_XML_BYTES = 64 * 1024
private const val STREAM_BUFFER_BYTES = 64 * 1024
private const val PROBE_BYTES = 512
private const val HASH_PREFIX_BYTES = 4
private const val KEYX_VERSION = "2.0"
private const val HEX_RADIX = 16
private const val UTF8_BOM_0 = 0xEF.toByte()
private const val UTF8_BOM_1 = 0xBB.toByte()
private const val UTF8_BOM_2 = 0xBF.toByte()
private const val UTF8_BOM_LEN = 3

/**
 * Parses KeePass 2.x XML v2.0 `.keyx` files (ADR 0012 O5-A) and hashes arbitrary user-selected
 * files with streaming 64 KiB chunked SHA-256 to normalize any keyfile into 32 bytes.
 */
object VaultKeyfileParser {
    const val KEYFILE_MATERIAL_BYTES = 32
    const val SMALL_FILE_WARNING_THRESHOLD_BYTES = 32L

    sealed class KeyfileParseResult {
        class Success(
            val material: ByteArray,
            val byteLength: Long,
            val isKeyx: Boolean
        ) : KeyfileParseResult() {
            fun wipe() {
                material.fill(0)
            }
        }

        object EmptyFile : KeyfileParseResult()

        data class ParseError(val reason: String) : KeyfileParseResult()
    }

    fun parseUri(context: Context, uri: Uri, displayName: String? = null): KeyfileParseResult {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parseStream(stream, displayName)
            } ?: KeyfileParseResult.ParseError("Unable to open keyfile stream")
        } catch (e: IOException) {
            KeyfileParseResult.ParseError(e.message ?: "Unable to read keyfile")
        } catch (e: SecurityException) {
            KeyfileParseResult.ParseError(e.message ?: "Permission denied reading keyfile")
        } catch (e: IllegalArgumentException) {
            KeyfileParseResult.ParseError(e.message ?: "Invalid keyfile URI")
        } catch (e: UnsupportedOperationException) {
            KeyfileParseResult.ParseError(e.message ?: "Unsupported keyfile URI")
        }
    }

    fun parseStream(input: InputStream, fileNameHint: String? = null): KeyfileParseResult {
        val probe = ByteArray(PROBE_BYTES)
        var probeLen = 0
        while (probeLen < PROBE_BYTES) {
            val n = input.read(probe, probeLen, PROBE_BYTES - probeLen)
            if (n < 0) break
            probeLen += n
        }
        if (probeLen == 0) {
            return KeyfileParseResult.EmptyFile
        }

        val isKeyxExt = fileNameHint?.endsWith(".keyx", ignoreCase = true) == true
        val looksLikeKeyx = isKeyxExt || containsKeyFileHeader(probe, probeLen)
        return if (looksLikeKeyx) {
            parseKeyxXmlStream(probe, probeLen, input)
        } else {
            hashArbitraryStream(probe, probeLen, input)
        }
    }
}

private fun hasUtf8Bom(probe: ByteArray, probeLen: Int): Boolean {
    if (probeLen < UTF8_BOM_LEN) return false
    return probe[0] == UTF8_BOM_0 && probe[1] == UTF8_BOM_1 && probe[2] == UTF8_BOM_2
}

private fun containsKeyFileHeader(probe: ByteArray, probeLen: Int): Boolean {
    val start = if (hasUtf8Bom(probe, probeLen)) UTF8_BOM_LEN else 0
    val text = String(probe, start, probeLen - start, Charsets.UTF_8).trimStart()
    return text.startsWith("<") && text.contains("<KeyFile")
}

private fun parseKeyxXmlStream(
    probe: ByteArray,
    probeLen: Int,
    rest: InputStream
): VaultKeyfileParser.KeyfileParseResult {
    val out = ByteArrayOutputStream(probeLen)
    out.write(probe, 0, probeLen)
    val buf = ByteArray(STREAM_BUFFER_BYTES)
    var total = probeLen
    var exceeded = false
    var readCount = rest.read(buf)
    while (readCount >= 0 && !exceeded) {
        total += readCount
        if (total > MAX_KEYX_XML_BYTES) {
            exceeded = true
        } else {
            out.write(buf, 0, readCount)
            readCount = rest.read(buf)
        }
    }
    buf.fill(0)
    val xmlBytes = out.toByteArray()
    return try {
        if (exceeded) {
            VaultKeyfileParser.KeyfileParseResult.ParseError("Keyfile exceeds 64 KiB XML ceiling")
        } else {
            parseKeyxXmlBytes(xmlBytes, total.toLong())
        }
    } finally {
        xmlBytes.fill(0)
    }
}

private fun parseKeyxXmlBytes(
    xmlBytes: ByteArray,
    byteLength: Long
): VaultKeyfileParser.KeyfileParseResult {
    val dataElem = extractKeyxDataElement(xmlBytes)
        ?: return VaultKeyfileParser.KeyfileParseResult.ParseError("Invalid or unsupported keyfile XML")
    val hexPayload = dataElem.textContent.orEmpty().filterNot { it.isWhitespace() }
    val keyBytes = decodeHexExact(hexPayload, VaultKeyfileParser.KEYFILE_MATERIAL_BYTES)
        ?: return VaultKeyfileParser.KeyfileParseResult.ParseError("Invalid hex key material")

    val hashAttr = dataElem.getAttribute("Hash").orEmpty().trim()
    if (!verifyKeyxHash(keyBytes, hashAttr)) {
        keyBytes.fill(0)
        return VaultKeyfileParser.KeyfileParseResult.ParseError("Keyfile Hash mismatch")
    }
    return VaultKeyfileParser.KeyfileParseResult.Success(keyBytes, byteLength, isKeyx = true)
}

private fun createSafeXmlFactory(): DocumentBuilderFactory {
    // Android's Harmony/libcore DocumentBuilderFactoryImpl throws UnsupportedOperationException
    // on XInclude/Xerces DTD setters; reject DOCTYPE/ENTITY explicitly and guard each optional setter.
    return DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { isExpandEntityReferences = false }
        runCatching { isXIncludeAware = false }
        runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
    }
}

private fun extractKeyxDataElement(xmlBytes: ByteArray): Element? {
    val rawText = String(xmlBytes, Charsets.UTF_8)
    if (rawText.contains("<!DOCTYPE", ignoreCase = true) ||
        rawText.contains("<!ENTITY", ignoreCase = true)
    ) {
        return null
    }
    val doc = try {
        createSafeXmlFactory().newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
    } catch (_: SAXException) {
        null
    } catch (_: ParserConfigurationException) {
        null
    } catch (_: IOException) {
        null
    } catch (_: UnsupportedOperationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
    val root = doc?.documentElement?.takeIf { it.tagName == "KeyFile" }
    val version = root?.let { firstChildElement(it, "Meta") }
        ?.let { firstChildElement(it, "Version")?.textContent?.trim() }
    return if (version == KEYX_VERSION) {
        firstChildElement(root, "Key")?.let { firstChildElement(it, "Data") }
    } else {
        null
    }
}

private fun verifyKeyxHash(keyBytes: ByteArray, hashAttr: String): Boolean {
    if (hashAttr.isEmpty()) return true
    val expectedPrefix = decodeHexExact(hashAttr, HASH_PREFIX_BYTES) ?: return false
    val actualDigest = MessageDigest.getInstance("SHA-256").digest(keyBytes)
    val actualPrefix = actualDigest.copyOf(HASH_PREFIX_BYTES)
    val matches = MessageDigest.isEqual(actualPrefix, expectedPrefix)
    actualDigest.fill(0)
    actualPrefix.fill(0)
    expectedPrefix.fill(0)
    return matches
}

private fun hashArbitraryStream(
    probe: ByteArray,
    probeLen: Int,
    rest: InputStream
): VaultKeyfileParser.KeyfileParseResult {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(probe, 0, probeLen)
    var totalBytes = probeLen.toLong()
    val buf = ByteArray(STREAM_BUFFER_BYTES)
    return try {
        while (true) {
            val n = rest.read(buf)
            if (n < 0) break
            if (n > 0) {
                digest.update(buf, 0, n)
                totalBytes += n
            }
        }
        VaultKeyfileParser.KeyfileParseResult.Success(digest.digest(), totalBytes, isKeyx = false)
    } catch (e: IOException) {
        VaultKeyfileParser.KeyfileParseResult.ParseError(e.message ?: "Error reading keyfile")
    } finally {
        buf.fill(0)
    }
}

private fun firstChildElement(parent: Element, tagName: String): Element? {
    val children = parent.childNodes
    for (i in 0 until children.length) {
        val node = children.item(i)
        if (node is Element && node.tagName == tagName) {
            return node
        }
    }
    return null
}

private fun decodeHexExact(hex: String, expectedBytes: Int): ByteArray? {
    if (hex.length != expectedBytes * 2) return null
    val out = ByteArray(expectedBytes)
    for (i in 0 until expectedBytes) {
        val hi = Character.digit(hex[i * 2], HEX_RADIX)
        val lo = Character.digit(hex[i * 2 + 1], HEX_RADIX)
        if (hi < 0 || lo < 0) {
            out.fill(0)
            return null
        }
        out[i] = ((hi shl HASH_PREFIX_BYTES) or lo).toByte()
    }
    return out
}
