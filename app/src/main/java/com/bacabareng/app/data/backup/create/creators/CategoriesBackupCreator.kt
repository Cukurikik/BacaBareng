package com.bacabareng.app.data.backup.create.creators

import dev.zacsweers.metro.Inject
import com.bacabareng.app.data.backup.models.BackupCategory
import com.bacabareng.app.data.backup.models.backupCategoryMapper
import bacabareng.domain.category.interactor.GetCategories
import bacabareng.domain.category.model.Category

@Inject
class CategoriesBackupCreator(
    private val getCategories: GetCategories,
) {

    suspend operator fun invoke(): List<BackupCategory> {
        return getCategories.await()
            .filterNot(Category::isSystemCategory)
            .map(backupCategoryMapper)
    }
}
