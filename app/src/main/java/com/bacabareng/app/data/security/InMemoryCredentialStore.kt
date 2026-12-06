package com.bacabareng.app.data.security

/**
 * In-memory [CredentialStore] for JVM unit tests and for adapters under test.
 * Values live only in this process and are gone when the instance is dropped —
 * never use it for real credentials on device; that is
 * [EncryptedCredentialStore]'s job.
 */
class InMemoryCredentialStore : CredentialStore {

    private val values = mutableMapOf<String, String>()

    override fun put(key: CredentialKey, value: String) {
        values[key.raw] = value
    }

    override fun get(key: CredentialKey): String? {
        return values[key.raw]
    }

    override fun remove(key: CredentialKey) {
        values.remove(key.raw)
    }

    override fun clearAll() {
        values.clear()
    }
}
