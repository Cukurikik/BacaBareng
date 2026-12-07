package bacabareng.data.sync

/**
 * Supplies the writing device's installation id for `updated_by` and sync
 * op_ids (§4.7.1/§4.7.2). Null (or blank) means "unknown writer":
 * repositories write updated_by NULL and skip the outbox row instead of
 * inventing an id (R10). Provided by the app module from
 * BasePreferences.installationId; the data module never sees preferences.
 */
fun interface SyncDeviceIdProvider {
    fun deviceId(): String?
}
