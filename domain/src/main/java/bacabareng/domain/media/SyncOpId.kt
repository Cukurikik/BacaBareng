package bacabareng.domain.media

/**
 * Deterministic sync op_id (§4.7.2):
 * `<device_id>:<entity_kind>:<entity_id>:<new_row_version>`.
 * A blank device id is refused — two devices with an empty id would
 * produce colliding op_ids (R10).
 */
object SyncOpId {

    fun build(deviceId: String, entityKind: String, entityId: Long, newRowVersion: Long): String {
        require(deviceId.isNotBlank()) { "deviceId must not be blank (R10: empty ids collide)" }
        return "$deviceId:$entityKind:$entityId:$newRowVersion"
    }
}
