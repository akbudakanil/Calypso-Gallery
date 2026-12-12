package org.fossify.gallery.helpers

private const val MIN_SECRET_LENGTH = 4

/**
 * Pure credential-length policy for ADR 0012 D1 (revised, Phase 3.5): the
 * 4-character floor applies only while no keyfile is included in the attempt.
 * Kept free of Android/UI dependencies so setup, unlock, and Settings removal
 * flows share exactly one definition and JVM tests can pin it down directly.
 */
internal object VaultCredentialPolicy {

    /**
     * With a keyfile included, any length (including empty, i.e. keyfile-only)
     * may be submitted and the composite KDF decides; without one, secrets
     * shorter than [minLength] stay blocked.
     */
    fun isSecretLengthAllowed(
        length: Int,
        hasKeyfile: Boolean,
        minLength: Int = MIN_SECRET_LENGTH
    ): Boolean {
        return hasKeyfile || length >= minLength
    }

    /**
     * Last-factor guard for keyfile removal: a vault whose secret is shorter
     * than the floor must first raise the secret to at least [MIN_SECRET_LENGTH]
     * characters before the keyfile may be removed. Replacement (rotation) is
     * never guarded by this rule.
     */
    fun canRemoveKeyfile(secretLength: Int): Boolean {
        return secretLength >= MIN_SECRET_LENGTH
    }

    /**
     * Weak-secret warning policy: preserved exactly as before for every non-empty
     * secret, independent of the length gate (a 1-3 character secret normally
     * evaluates as weak and still warns). The single exception is the empty
     * secret with a keyfile included, which gets the dedicated no-password
     * warning instead of this one.
     */
    fun shouldShowWeakSecretWarning(
        secretLength: Int,
        hasKeyfile: Boolean,
        isWeak: Boolean,
    ): Boolean {
        if (!isWeak) return false
        return !(hasKeyfile && secretLength == 0)
    }
}
