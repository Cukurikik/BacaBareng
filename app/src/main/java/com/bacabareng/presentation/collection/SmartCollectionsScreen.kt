package com.bacabareng.presentation.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Delete
import bacabareng.icons.materialsymbols.rounded.Edit
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.pluralStringResource
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.collection.SmartCollectionsScreenState
import com.bacabareng.presentation.category.components.CategoryFloatingActionButton
import com.bacabareng.presentation.components.AppBar

@Composable
fun SmartCollectionsScreen(
    state: SmartCollectionsScreenState.Success,
    onClickCreate: () -> Unit,
    onClickRule: (CollectionRule) -> Unit,
    onClickEdit: (CollectionRule) -> Unit,
    onClickDelete: (CollectionRule) -> Unit,
    navigateUp: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.smart_collections),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            CategoryFloatingActionButton(
                lazyListState = lazyListState,
                onCreate = onClickCreate,
            )
        },
    ) { paddingValues ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.smart_collection_empty,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = paddingValues +
                topSmallPaddingValues +
                PaddingValues(horizontal = MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            items(
                items = state.rules,
                key = { rule -> rule.id },
                contentType = { "smart_collection" },
            ) { rule ->
                SmartCollectionListItem(
                    rule = rule,
                    onClick = { onClickRule(rule) },
                    onClickEdit = { onClickEdit(rule) },
                    onClickDelete = { onClickDelete(rule) },
                )
            }
        }
    }
}

@Composable
private fun SmartCollectionListItem(
    rule: CollectionRule,
    onClick: () -> Unit,
    onClickEdit: () -> Unit,
    onClickDelete: () -> Unit,
) {
    val definition = CollectionRuleParser.parse(rule.ruleJson)
    val conditionCount = (definition?.all?.size ?: 0) + (definition?.any?.size ?: 0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = MaterialTheme.padding.small,
                vertical = MaterialTheme.padding.small,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = rule.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = if (definition == null) {
                    stringResource(MR.strings.smart_collection_rule_invalid_short)
                } else if (conditionCount == 0) {
                    stringResource(MR.strings.smart_collection_whole_library)
                } else {
                    pluralStringResource(
                        MR.plurals.num_smart_collection_conditions,
                        count = conditionCount,
                        conditionCount,
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (definition == null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        IconButton(onClick = onClickEdit) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Edit,
                contentDescription = stringResource(MR.strings.action_edit),
            )
        }
        IconButton(onClick = onClickDelete) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Delete,
                contentDescription = stringResource(MR.strings.action_delete),
            )
        }
    }
}
