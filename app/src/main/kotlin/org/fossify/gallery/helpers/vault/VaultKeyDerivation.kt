package org.fossify.gallery.helpers.vault

import com.google.crypto.tink.subtle.Hkdf
import java.security.GeneralSecurityException

/**
 * Anahtar ayrımı (key separation) sözleşmesi.
 *
 * KEK'ten RFC 5869 HKDF-SHA256 ile, amaç ve dosya/ kayıt kimliğine bağlı
 * bağımsız alt anahtarlar türetilir. Kendi KDF'imizi yazmıyoruz; Tink'in
 * standart `Hkdf` sınıfını kullanıyoruz.
 */
object VaultKeyDerivation {

    /** Dosya başlığı (AES-256-GCM) anahtar alanı. */
    private const val DOMAIN_HEADER_KEY = "CalypsoGallery:Header:AES256GCM"

    /** Metadata kaydı (AES-256-GCM) anahtar alanı. */
    private const val DOMAIN_METADATA_KEY = "CalypsoGallery:Metadata:AESGCM"

    /** Biyometrik çift zarf içindeki S_bio mühürleme anahtar alanı (ADR 0012 O1-C). */
    internal const val DOMAIN_BIO_SEAL = "CalypsoGallery:BioSeal:v1"

    /** Önyükleme oturumu başına K_boot + S_bio anahtar sarma alanı (ADR 0012 O1-C). */
    internal const val DOMAIN_BOOT_WRAP = "CalypsoGallery:BootWrap:v1"

    private const val KEY_LENGTH_BYTES = 32
    private const val INT_BYTES = 4
    private const val BYTE_INDEX_2 = 2
    private const val BYTE_INDEX_3 = 3
    private const val SHIFT_24 = 24
    private const val SHIFT_16 = 16
    private const val SHIFT_8 = 8
    private const val BYTE_MASK = 0xff

    private fun deriveSubkey(key: ByteArray, info: String): ByteArray =
        deriveSubkeyBytes(key, info.toByteArray(Charsets.UTF_8))

    private fun deriveSubkeyBytes(key: ByteArray, info: ByteArray): ByteArray = try {
        Hkdf.computeHkdf(
            "HmacSha256",
            key,
            ByteArray(0),
            info,
            KEY_LENGTH_BYTES
        )
    } catch (e: GeneralSecurityException) {
        throw IllegalStateException("HKDF-SHA256 (RFC 5869) unavailable", e)
    }

    /**
     * Dosya başlığı için dosyaya özel anahtar.
     * fileId açık olduğu için okuyucu başlığı çözmeden önce bu anahtarı türetebilir.
     */
    fun deriveFileHeaderKey(kek: ByteArray, fileId: ByteArray): ByteArray =
        deriveSubkey(kek, DOMAIN_HEADER_KEY + "|" + fileId.joinToString("") { "%02x".format(it.toInt() and BYTE_MASK) })

    /** Metadata kaydı için kayda özel anahtar (context aynı zamanda GCM AAD'dir). */
    fun deriveMetadataKey(kek: ByteArray, context: String): ByteArray =
        deriveSubkey(kek, DOMAIN_METADATA_KEY + "|" + context)

    /** VMK'den biyometrik ara giz S_bio mühürleme anahtarını türetir. */
    fun deriveBioSealKey(vmk: ByteArray): ByteArray =
        deriveSubkey(vmk, DOMAIN_BIO_SEAL)

    /** Önyükleme sayacına bağlı domain-separated HKDF info / GCM AAD baytlarını üretir. */
    internal fun bootWrapInfo(bootCount: Int): ByteArray {
        val domainBytes = DOMAIN_BOOT_WRAP.toByteArray(Charsets.UTF_8)
        val info = ByteArray(domainBytes.size + INT_BYTES)
        System.arraycopy(domainBytes, 0, info, 0, domainBytes.size)
        info[domainBytes.size] = ((bootCount ushr SHIFT_24) and BYTE_MASK).toByte()
        info[domainBytes.size + 1] = ((bootCount ushr SHIFT_16) and BYTE_MASK).toByte()
        info[domainBytes.size + BYTE_INDEX_2] = ((bootCount ushr SHIFT_8) and BYTE_MASK).toByte()
        info[domainBytes.size + BYTE_INDEX_3] = (bootCount and BYTE_MASK).toByte()
        return info
    }

    /** S_bio ve önyükleme sayacından (bootCount) önyükleme oturumuna bağlı sarma anahtarını türetir. */
    fun deriveBootWrapKey(sBio: ByteArray, bootCount: Int): ByteArray =
        deriveSubkeyBytes(sBio, bootWrapInfo(bootCount))
}
