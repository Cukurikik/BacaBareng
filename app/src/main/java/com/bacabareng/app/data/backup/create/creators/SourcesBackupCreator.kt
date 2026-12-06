package com.bacabareng.app.data.backup.create.creators

import dev.zacsweers.metro.Inject
import com.bacabareng.app.data.backup.models.BackupSource
import com.bacabareng.app.source.Source
import bacabareng.domain.source.service.SourceManager

@Inject
class SourcesBackupCreator(
    private val sourceManager: SourceManager,
) {

    suspend operator fun invoke(sourceIds: Set<Long>): List<BackupSource> {
        return sourceIds.map { sourceManager.getOrStub(it).toBackupSource() }
    }
}

private fun Source.toBackupSource() =
    BackupSource(
        name = this.name,
        sourceId = this.id,
    )
