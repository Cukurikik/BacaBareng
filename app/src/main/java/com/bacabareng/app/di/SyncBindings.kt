package bacabareng.app.di

import bacabareng.data.sync.SyncDeviceIdProvider
import com.bacabareng.domain.base.BasePreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * Sync bindings (F07). Kept apart from AppBindings so the sync device id
 * does not share a file with unrelated providers.
 */
@ContributesTo(AppScope::class)
@BindingContainer
object SyncBindings {

    /**
     * Device id for sync `updated_by` / op_ids (§4.7): the installation id,
     * read lazily on every call so a value set by InstallationIdMigration
     * after graph creation is still picked up. Blank reads as unknown
     * (null) rather than an empty-string writer id.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun providesSyncDeviceIdProvider(basePreferences: BasePreferences): SyncDeviceIdProvider =
        SyncDeviceIdProvider { basePreferences.installationId.get().takeIf { it.isNotBlank() } }
}
