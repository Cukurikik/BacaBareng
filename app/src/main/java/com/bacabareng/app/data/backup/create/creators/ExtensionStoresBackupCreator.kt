package com.bacabareng.app.data.backup.create.creators

import bacabareng.domain.extension.interactor.GetExtensionStores
import com.bacabareng.app.data.backup.models.BackupExtensionStore
import com.bacabareng.app.data.backup.models.backupExtensionStoreMapper
import dev.zacsweers.metro.Inject

@Inject
class ExtensionStoresBackupCreator(
    private val getExtensionStores: GetExtensionStores,
) {

    suspend operator fun invoke(): List<BackupExtensionStore> {
        return getExtensionStores.get()
            .map(backupExtensionStoreMapper)
    }
}
