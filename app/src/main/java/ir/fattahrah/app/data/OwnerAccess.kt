package ir.fattahrah.app.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local owner gate for management actions in the owner build.
 * The owner creates their own code on first use. This is a local barrier,
 * not server-side identity verification or protection against a modified APK.
 */
object OwnerAccess {
    private const val PREFS = "fattahrah_owner_access"
    private const val SALT = "owner_salt"
    private const val HASH = "owner_hash"
    private const val ITERATIONS = 310_000
    private const val KEY_LENGTH_BITS = 256
    @Volatile private var unlocked = false

    fun isConfigured(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return !prefs.getString(SALT, null).isNullOrBlank() &&
            !prefs.getString(HASH, null).isNullOrBlank()
    }

    fun isUnlocked(context: Context): Boolean = unlocked

    fun configure(context: Context, enteredCode: String, confirmation: String): Boolean {
        val code = enteredCode.trim()
        if (code.length !in 8..32 || code != confirmation.trim()) return false
        if (isConfigured(context)) return false

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(code, salt)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        unlocked = true
        return true
    }

    fun verifyAndUnlock(context: Context, enteredCode: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saltText = prefs.getString(SALT, null) ?: return false
        val hashText = prefs.getString(HASH, null) ?: return false
        val salt = runCatching { Base64.decode(saltText, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(hashText, Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = derive(enteredCode.trim(), salt)
        val valid = MessageDigest.isEqual(actual, expected)
        if (valid) unlocked = true
        return valid
    }

    fun lock(context: Context) {
        unlocked = false
    }

    private fun derive(code: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(code.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
