package com.bacabareng.app.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * [CredentialStore] backed by AndroidX Security: values are encrypted with
 * AES256-GCM and the master key lives in the Android Keystore
 * (AES256_GCM, no user authentication required — the store must work for
 * background sync, not only while the user is looking at the screen).
 *
 * The file ([FILE_NAME]) is separate from the default SharedPreferences, so
 * [bacabareng.core.common.preference.PreferenceStore] — and therefore the
 * `.tachibk` backup, which only reads that store — never sees these keys (S5).
 *
 * The encrypted preferences are created lazily so that a device whose Keystore
 * is unavailable fails on the first credential use, not at app start.
 * Creation throws GeneralSecurityException/IOException from
 * `EncryptedSharedPreferences.create`; callers that must survive that
 * (background sync) have to catch it at the call site.
 *
 * Note on the dependency version (security-crypto 1.1.0): Google deprecated the
 * whole `EncryptedSharedPreferences`/`MasterKey` surface in 1.1.0 (sources:
 * "Use SharedPreferences instead" / "Use KeyGenerator with AndroidKeyStore
 * instead"), so this class suppresses that deprecation. 1.1.0 is still used
 * deliberately: it carries the newer Tink (1.8.0 vs 1.0.0's 1.5.0) behind the
 * same behaviour, and the deprecation is contained here — callers only see
 * [CredentialStore], so a future move off this library changes this file
 * alone. Revisit the choice if Google removes the library.
 */
@Suppress("DEPRECATION")
@Inject
@SingleIn(AppScope::class)
class EncryptedCredentialStore(
    context: Context,
) : CredentialStore {

    private val preferences: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    override fun put(key: CredentialKey, value: String) {
        preferences.edit().putString(key.raw, value).apply()
    }

    override fun get(key: CredentialKey): String? {
        return preferences.getString(key.raw, null)
    }

    override fun remove(key: CredentialKey) {
        preferences.edit().remove(key.raw).apply()
    }

    override fun clearAll() {
        preferences.edit().clear().apply()
    }

    companion object {
        internal const val FILE_NAME = "bacabareng_encrypted_credentials"
    }
}
