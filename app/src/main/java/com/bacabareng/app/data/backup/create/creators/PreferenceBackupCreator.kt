package com.bacabareng.app.data.backup.create.creators

import bacabareng.core.common.preference.Preference
import bacabareng.core.common.preference.PreferenceStore
import bacabareng.domain.source.service.SourceManager
import com.bacabareng.app.data.backup.models.BackupPreference
import com.bacabareng.app.data.backup.models.BackupSourcePreferences
import com.bacabareng.app.data.backup.models.BooleanPreferenceValue
import com.bacabareng.app.data.backup.models.FloatPreferenceValue
import com.bacabareng.app.data.backup.models.IntPreferenceValue
import com.bacabareng.app.data.backup.models.LongPreferenceValue
import com.bacabareng.app.data.backup.models.StringPreferenceValue
import com.bacabareng.app.data.backup.models.StringSetPreferenceValue
import com.bacabareng.app.source.ConfigurableSource
import com.bacabareng.app.source.preferenceKey
import com.bacabareng.app.source.sourcePreferences
import dev.zacsweers.metro.Inject

@Inject
class PreferenceBackupCreator(
    private val sourceManager: SourceManager,
    private val preferenceStore: PreferenceStore,
) {

    fun createApp(includePrivatePreferences: Boolean): List<BackupPreference> {
        return preferenceStore.getAll().toBackupPreferences()
            .withPrivatePreferences(includePrivatePreferences)
    }

    suspend fun createSource(includePrivatePreferences: Boolean): List<BackupSourcePreferences> {
        return sourceManager.getAll()
            .filterIsInstance<ConfigurableSource>()
            .map {
                BackupSourcePreferences(
                    it.preferenceKey(),
                    it.sourcePreferences().all.toBackupPreferences()
                        .withPrivatePreferences(includePrivatePreferences),
                )
            }
            .filter { it.prefs.isNotEmpty() }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, *>.toBackupPreferences(): List<BackupPreference> {
        return this
            .filterKeys { !Preference.isAppState(it) }
            .mapNotNull { (key, value) ->
                when (value) {
                    is Int -> BackupPreference(key, IntPreferenceValue(value))
                    is Long -> BackupPreference(key, LongPreferenceValue(value))
                    is Float -> BackupPreference(key, FloatPreferenceValue(value))
                    is String -> BackupPreference(key, StringPreferenceValue(value))
                    is Boolean -> BackupPreference(key, BooleanPreferenceValue(value))
                    is Set<*> -> (value as? Set<String>)?.let {
                        BackupPreference(key, StringSetPreferenceValue(it))
                    }
                    else -> null
                }
            }
    }

    private fun List<BackupPreference>.withPrivatePreferences(include: Boolean): List<BackupPreference> {
        // S5 (SEC-05): credential keys are never backed up, even when the user opts into
        // private settings. The `__PRIVATE_` prefix alone is not enough: with
        // include=true every private key would be exported, tokens included.
        val withoutCredentials = filterNot { isCredentialKey(it.key) }
        return if (include) {
            withoutCredentials
        } else {
            withoutCredentials.filter { !Preference.isPrivate(it.key) }
        }
    }

    companion object {

        /**
         * Legacy tracker credential keys (TrackPreferences): the OAuth JSON
         * (`track_token_<trackerId>`, access + refresh token) and the access token
         * copied into the password column (`pref_mangasync_password_<trackerId>`).
         * Both live under the `__PRIVATE_` prefix (Preference.PRIVATE_PREFIX).
         * New Stage 4 credentials live in EncryptedCredentialStore, a separate file
         * the PreferenceStore backup never reads, so they need no entry here.
         */
        fun isCredentialKey(key: String): Boolean {
            val unprefixed = key.removePrefix(Preference.PRIVATE_PREFIX)
            return unprefixed.startsWith("track_token_") ||
                unprefixed.startsWith("pref_mangasync_password_")
        }
    }
}
