package com.bacabareng.app.data.backup.create.creators

import dev.zacsweers.metro.Inject
import com.bacabareng.app.data.backup.models.BackupExtensionStore
import com.bacabareng.app.data.backup.models.backupExtensionStoreMapper
import bacabareng.domain.extension.interactor.GetExtensionStores

@Inject
class ExtensionStoresBackupCreator(
    private val getExtensionStores: GetExtensionStores,
) {

    suspend operator fun invoke(): List<BackupExtensionStore> {
        return getExtensionStores.get()
            .map(backupExtensionStoreMapper)
    }
}
