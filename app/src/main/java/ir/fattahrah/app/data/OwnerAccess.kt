package ir.fattahrah.app.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local owner gate for management actions in the owner build.
 * This is a practical access barrier, not a substitute for server-side identity
 * verification or protection against a modified/repacked APK.
 */
object OwnerAccess {
    private const val PREFS = "fattahrah_owner_access"
    private const val UNLOCKED = "owner_unlocked"
    private const val ITERATIONS = 310_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BASE64 = "u9lPT/rS4y6Vy/dGFVf+Xg=="
    private const val HASH_BASE64 = "m/LYmiKvHcO8zowYKdOYHbghAbZNPDudLG4U2bOfrls="

    fun isUnlocked(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(UNLOCKED, false)

    fun verifyAndUnlock(context: Context, enteredCode: String): Boolean {
        val code = enteredCode.trim().uppercase()
        if (code.length != 16) return false

        val salt = Base64.decode(SALT_BASE64, Base64.NO_WRAP)
        val expected = Base64.decode(HASH_BASE64, Base64.NO_WRAP)
        val spec = PBEKeySpec(code.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val actual = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        val valid = MessageDigest.isEqual(actual, expected)
        if (valid) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(UNLOCKED, true).apply()
        }
        return valid
    }

    fun lock(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(UNLOCKED, false).apply()
    }
}
