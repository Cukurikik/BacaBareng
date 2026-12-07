package com.bacabareng.presentation.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.model.CollectionRulePredicate
import bacabareng.domain.media.model.RuleField
import bacabareng.domain.media.model.RuleOperator
import bacabareng.domain.media.model.RuleValue
import bacabareng.domain.source.model.Source
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Add
import bacabareng.icons.materialsymbols.rounded.Delete
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import com.bacabareng.app.source.model.SManga
import dev.icerock.moko.resources.StringResource

/**
 * A predicate builder for the six evaluable rule fields (05 §4.8).
 * `score` is deliberately not offered: a manga has no user score column —
 * scores live per tracker in `manga_track` and cannot be evaluated in v1.
 */
@Composable
fun SmartCollectionEditorDialog(
    initialName: String,
    initialDefinition: CollectionRuleDefinition?,
    sources: List<Source>,
    isEdit: Boolean,
    onDismissRequest: () -> Unit,
    onSave: (String, CollectionRuleDefinition) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var allDrafts by remember {
        mutableStateOf(initialDefinition?.all?.map { it.toDraft() } ?: emptyList())
    }
    var anyDrafts by remember {
        mutableStateOf(initialDefinition?.any?.map { it.toDraft() } ?: emptyList())
    }

    val allPredicates = allDrafts.mapNotNull { it.toPredicate() }
    val anyPredicates = anyDrafts.mapNotNull { it.toPredicate() }
    val canSave = name.isNotBlank() &&
        allPredicates.size == allDrafts.size &&
        anyPredicates.size == anyDrafts.size

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        name,
                        CollectionRuleDefinition(
                            version = CollectionRuleParser.CURRENT_VERSION,
                            all = allPredicates,
                            any = anyPredicates,
                        ),
                    )
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        title = {
            Text(
                text = stringResource(
                    if (isEdit) MR.strings.smart_collection_edit else MR.strings.smart_collection_create,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(MR.strings.name)) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(MR.strings.smart_collection_condition_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
                PredicateGroup(
                    title = stringResource(MR.strings.smart_collection_group_all),
                    drafts = allDrafts,
                    sources = sources,
                    onDraftsChange = { allDrafts = it },
                )
                PredicateGroup(
                    title = stringResource(MR.strings.smart_collection_group_any),
                    drafts = anyDrafts,
                    sources = sources,
                    onDraftsChange = { anyDrafts = it },
                )
            }
        },
    )
}

@Composable
private fun PredicateGroup(
    title: String,
    drafts: List<PredicateDraft>,
    sources: List<Source>,
    onDraftsChange: (List<PredicateDraft>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        drafts.forEachIndexed { index, draft ->
            PredicateRow(
                draft = draft,
                sources = sources,
                onChange = { changed ->
                    onDraftsChange(drafts.toMutableList().also { it[index] = changed })
                },
                onDelete = {
                    onDraftsChange(drafts.toMutableList().also { it.removeAt(index) })
                },
            )
        }
        TextButton(
            onClick = { onDraftsChange(drafts + PredicateDraft.default(sources)) },
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Add,
                contentDescription = null,
            )
            Text(text = stringResource(MR.strings.smart_collection_add_condition))
        }
    }
}

@Composable
private fun PredicateRow(
    draft: PredicateDraft,
    sources: List<Source>,
    onChange: (PredicateDraft) -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DropdownSelector(
                modifier = Modifier.weight(1f),
                selected = draft.field,
                options = RuleField.entries,
                optionLabel = { stringResource(it.labelRes) },
                onSelect = { field ->
                    onChange(
                        draft.copy(
                            field = field,
                            op = field.allowedOperators().first(),
                            value = field.defaultValue(sources),
                        ),
                    )
                },
            )
            DropdownSelector(
                selected = draft.op,
                options = draft.field.allowedOperators(),
                optionLabel = { it.symbol },
                onSelect = { op -> onChange(draft.copy(op = op)) },
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Delete,
                    contentDescription = stringResource(MR.strings.action_delete),
                )
            }
        }
        PredicateValueEditor(
            draft = draft,
            sources = sources,
            onChange = { onChange(draft.copy(value = it)) },
        )
    }
}

@Composable
private fun PredicateValueEditor(
    draft: PredicateDraft,
    sources: List<Source>,
    onChange: (String) -> Unit,
) {
    when (draft.field) {
        RuleField.STATUS -> {
            DropdownSelector(
                modifier = Modifier.fillMaxWidth(),
                selected = draft.value.toLongOrNull() ?: SManga.ONGOING.toLong(),
                options = listOf(
                    SManga.UNKNOWN.toLong(),
                    SManga.ONGOING.toLong(),
                    SManga.COMPLETED.toLong(),
                    SManga.LICENSED.toLong(),
                    SManga.PUBLISHING_FINISHED.toLong(),
                    SManga.CANCELLED.toLong(),
                    SManga.ON_HIATUS.toLong(),
                ),
                optionLabel = { stringResource(it.statusRes) },
                onSelect = { onChange(it.toString()) },
            )
        }
        RuleField.SOURCE -> {
            if (sources.isEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = "",
                        onValueChange = {},
                        label = { Text(text = stringResource(MR.strings.smart_collection_field_source)) },
                        enabled = false,
                        singleLine = true,
                    )
                    Text(
                        text = stringResource(MR.strings.smart_collection_no_sources),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    selected = draft.value.toLongOrNull() ?: sources.first().id,
                    options = sources.map { it.id },
                    optionLabel = { id -> sources.firstOrNull { it.id == id }?.name ?: id.toString() },
                    onSelect = { onChange(it.toString()) },
                )
            }
        }
        RuleField.GENRE -> {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = draft.value,
                onValueChange = onChange,
                label = { Text(text = stringResource(MR.strings.smart_collection_field_genre)) },
                singleLine = true,
            )
        }
        RuleField.FAVORITE -> {
            DropdownSelector(
                modifier = Modifier.fillMaxWidth(),
                selected = draft.value.toBooleanStrictOrNull() ?: true,
                options = listOf(true, false),
                optionLabel = {
                    stringResource(
                        if (it) MR.strings.smart_collection_yes else MR.strings.smart_collection_no,
                    )
                },
                onSelect = { onChange(it.toString()) },
            )
        }
        RuleField.UNREAD -> {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = draft.value,
                onValueChange = onChange,
                label = { Text(text = stringResource(MR.strings.unread)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
        }
        RuleField.UPDATED_RECENTLY -> {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = draft.value,
                onValueChange = onChange,
                label = { Text(text = stringResource(MR.strings.smart_collection_field_updated_recently)) },
                supportingText = { Text(text = stringResource(MR.strings.smart_collection_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
        }
    }
}

@Composable
private fun <T> DropdownSelector(
    selected: T,
    options: List<T>,
    // @Composable: labels are resolved with stringResource at the call
    // sites, which a plain (T) -> String lambda cannot do.
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { expanded = true },
        ) {
            Text(text = optionLabel(selected))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

private data class PredicateDraft(
    val field: RuleField,
    val op: RuleOperator,
    val value: String,
) {

    fun toPredicate(): CollectionRulePredicate? {
        if (op !in field.allowedOperators()) return null
        val parsedValue = when (field) {
            RuleField.STATUS, RuleField.SOURCE -> {
                value.toLongOrNull()?.let { RuleValue.NumberValue(it) }
            }
            RuleField.GENRE -> {
                value.takeIf { it.isNotBlank() }?.let { RuleValue.TextValue(it.trim()) }
            }
            RuleField.FAVORITE -> {
                value.toBooleanStrictOrNull()?.let { RuleValue.BooleanValue(it) }
            }
            RuleField.UNREAD, RuleField.UPDATED_RECENTLY -> {
                value.toLongOrNull()?.takeIf { it >= 0 }?.let { RuleValue.NumberValue(it) }
            }
        } ?: return null
        return CollectionRulePredicate(field = field, op = op, value = parsedValue)
    }

    companion object {
        fun default(sources: List<Source>): PredicateDraft {
            val field = RuleField.STATUS
            return PredicateDraft(
                field = field,
                op = RuleOperator.EQ,
                value = field.defaultValue(sources),
            )
        }
    }
}

private fun CollectionRulePredicate.toDraft(): PredicateDraft {
    val text = when (val parsedValue = value) {
        is RuleValue.NumberValue -> parsedValue.value.toString()
        is RuleValue.TextValue -> parsedValue.value
        is RuleValue.BooleanValue -> parsedValue.value.toString()
    }
    return PredicateDraft(field = field, op = op, value = text)
}

private fun RuleField.allowedOperators(): List<RuleOperator> {
    return when (this) {
        RuleField.STATUS, RuleField.SOURCE, RuleField.GENRE, RuleField.FAVORITE -> {
            listOf(RuleOperator.EQ)
        }
        RuleField.UNREAD -> listOf(RuleOperator.GT, RuleOperator.EQ)
        RuleField.UPDATED_RECENTLY -> listOf(RuleOperator.LE)
    }
}

private fun RuleField.defaultValue(sources: List<Source>): String {
    return when (this) {
        RuleField.STATUS -> SManga.ONGOING.toString()
        RuleField.SOURCE -> sources.firstOrNull()?.id?.toString().orEmpty()
        RuleField.GENRE -> ""
        RuleField.FAVORITE -> "true"
        RuleField.UNREAD -> "0"
        RuleField.UPDATED_RECENTLY -> "7"
    }
}

private val RuleField.labelRes: StringResource
    get() = when (this) {
        RuleField.STATUS -> MR.strings.status
        RuleField.SOURCE -> MR.strings.smart_collection_field_source
        RuleField.GENRE -> MR.strings.smart_collection_field_genre
        RuleField.FAVORITE -> MR.strings.smart_collection_field_favorite
        RuleField.UNREAD -> MR.strings.unread
        RuleField.UPDATED_RECENTLY -> MR.strings.smart_collection_field_updated_recently
    }

private val RuleOperator.symbol: String
    get() = when (this) {
        RuleOperator.EQ -> "="
        RuleOperator.GT -> ">"
        RuleOperator.LE -> "≤"
    }

private val Long.statusRes: StringResource
    get() = when (toInt()) {
        SManga.ONGOING -> MR.strings.ongoing
        SManga.COMPLETED -> MR.strings.completed
        SManga.LICENSED -> MR.strings.licensed
        SManga.PUBLISHING_FINISHED -> MR.strings.publishing_finished
        SManga.CANCELLED -> MR.strings.cancelled
        SManga.ON_HIATUS -> MR.strings.on_hiatus
        else -> MR.strings.unknown_status
    }
