package bacabareng.domain.media

/**
 * Merge / dedup evidence (§3.4). Title alone is only a candidate and is
 * never evidence here — callers must show candidates to the user instead
 * of merging on them.
 */
object MediaMerger {

    /** Minimum confidence for a shared (provider, external_id) to count as proof. */
    const val MIN_SHARED_MAPPING_CONFIDENCE = 0.8

    /**
     * Strong proof (§3.4 rule 1): both sides map to the same
     * (provider, external_id) and both mappings have confidence >= 0.8,
     * or either side is verified.
     */
    fun isSameWorkByMapping(first: List<ExternalId>, second: List<ExternalId>): Boolean {
        return first.any { a ->
            second.any { b ->
                val sameMapping = a.provider == b.provider && a.externalId == b.externalId
                val bothConfident = a.confidence >= MIN_SHARED_MAPPING_CONFIDENCE &&
                    b.confidence >= MIN_SHARED_MAPPING_CONFIDENCE
                val eitherVerified = a.verifiedAt != null || b.verifiedAt != null
                sameMapping && (bothConfident || eitherVerified)
            }
        }
    }
}
