package com.bacabareng.app.data.backup.create.creators

import dev.zacsweers.metro.Inject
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
import bacabareng.core.common.preference.Preference
import bacabareng.core.common.preference.PreferenceStore
import bacabareng.domain.source.service.SourceManager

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

    private fun List<BackupPreference>.withPrivatePreferences(include: Boolean) =
        if (include) {
            this
        } else {
            this.filter { !Preference.isPrivate(it.key) }
        }
}
