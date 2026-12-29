package top.dingfengbo.mylibrary.ui.assistant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.model.AssistantCandidate
import top.dingfengbo.mylibrary.data.model.AssistantDraft
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.books.BookCover
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassIconButton
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTextField
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.glassSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantDraftCard(
    draft: AssistantDraft,
    candidates: List<AssistantCandidate>,
    committing: Boolean,
    onFieldChange: (String, String) -> Unit,
    onCommit: (String?) -> Unit,
    onCancel: () -> Unit,
    onChooseCandidate: (Int) -> Unit,
    onFillMissing: () -> Unit,
    onManual: (String) -> Unit,
    onOpenBook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMore by rememberSaveable { mutableStateOf(false) }
    val isUpdate = draft.isUpdate
    val isbn = draft.fieldText("isbn").ifBlank { draft.isbn }
    val coverSourceKey = draft.sources["thumb_image"]
    val coverSource = if (coverSourceKey != null) assistantSourceLabel(coverSourceKey) else null
    val summary = draft.fieldText("summary")
    val missingText = joinedFieldLabels(draft.missing)
    val conflictsText = joinedFieldLabels(draft.conflicts)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            BookCover(
                path = draft.fieldText("thumb_image"),
                modifier = Modifier.width(64.dp).height(88.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(
                            if (isUpdate) R.string.assistant_draft_update_title
                            else R.string.assistant_draft_title
                        ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isbn.isNotBlank()) {
                    Text(
                        text = isbn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (coverSource != null) {
                    Text(
                        text = coverSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            GlassIconButton(onClick = onCancel, enabled = !committing, size = 38.dp) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.assistant_draft_cancel),
                )
            }
        }

        DraftField(draft, "title_cn", committing, onFieldChange)
        DraftField(draft, "author_names", committing, onFieldChange)
        DraftField(draft, "publisher_name", committing, onFieldChange)
        DraftField(draft, "publish_date", committing, onFieldChange)
        DraftField(draft, "pages", committing, onFieldChange, numeric = true)
        DraftField(draft, "price", committing, onFieldChange, numeric = true)
        DraftField(draft, "binding_type", committing, onFieldChange)
        DraftField(draft, "isbn", committing, onFieldChange)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showMore = !showMore }
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.assistant_draft_more_fields),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector =
                    if (showMore) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        if (showMore) {
            DraftField(draft, "purchase_price", committing, onFieldChange, numeric = true)
            DraftField(draft, "purchase_date", committing, onFieldChange)
            DraftField(draft, "purchase_store", committing, onFieldChange)
            DraftField(draft, "read_state", committing, onFieldChange)
            DraftField(draft, "edition", committing, onFieldChange)
            DraftField(draft, "printing_info", committing, onFieldChange)
            DraftField(draft, "printed_number", committing, onFieldChange, numeric = true)
            DraftField(draft, "book_count", committing, onFieldChange, numeric = true)
            DraftField(draft, "paper_type", committing, onFieldChange)
            DraftField(draft, "compose_type", committing, onFieldChange)
            DraftField(draft, "bookshelf_name", committing, onFieldChange)
            DraftField(draft, "category_path", committing, onFieldChange)
            DraftField(draft, "brand_name", committing, onFieldChange)
            DraftField(draft, "book_series_name", committing, onFieldChange)
            DraftField(draft, "link", committing, onFieldChange)
        }

        if (isUpdate && draft.diff.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(12.dp), tone = GlassTone.Soft, elevation = 0.dp)
                    .padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.assistant_draft_diff),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                draft.diff.forEach { row ->
                    Column {
                        Text(
                            text = assistantFieldLabel(row.field),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Text(
                                text = row.current.ifBlank { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "→",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = row.value.ifBlank { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (summary.isNotBlank()) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (missingText.isNotBlank()) {
            Text(
                text = "${stringResource(R.string.assistant_draft_missing)}: $missingText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (conflictsText.isNotBlank()) {
            Text(
                text = "${stringResource(R.string.assistant_draft_conflict)}: $conflictsText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (draft.message.isNotBlank()) {
            Text(
                text = draft.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (candidates.isNotEmpty()) {
            AssistantCandidateList(
                candidates = candidates,
                enabled = !committing,
                onSelect = onChooseCandidate,
            )
        }

        val existing = draft.existing
        if (existing != null) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = "${stringResource(R.string.assistant_draft_existing_title)}：${existing.displayTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (existing.bookId != null) {
                        GlassOutlinedButton(
                            onClick = { onOpenBook(existing.bookId) },
                            enabled = !committing,
                        ) {
                            Text(stringResource(R.string.assistant_draft_view_existing))
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    GlassButton(onClick = { onCommit("update") }, enabled = !committing) {
                        Text(stringResource(R.string.assistant_draft_update_existing))
                    }
                    GlassOutlinedButton(onClick = { onCommit("add") }, enabled = !committing) {
                        Text(stringResource(R.string.assistant_draft_add_another))
                    }
                    GlassOutlinedButton(onClick = { onCommit("abandon") }, enabled = !committing) {
                        Text(stringResource(R.string.assistant_draft_abandon))
                    }
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                GlassButton(
                    onClick = { onCommit(null) },
                    enabled = !committing && draft.canCommit,
                ) {
                    Text(
                        if (committing) {
                            stringResource(R.string.assistant_draft_saving)
                        } else {
                            stringResource(
                                if (isUpdate) R.string.assistant_draft_update_confirm
                                else R.string.assistant_draft_confirm
                            )
                        }
                    )
                }
                GlassOutlinedButton(onClick = onCancel, enabled = !committing) {
                    Text(stringResource(R.string.assistant_draft_cancel))
                }
                if (isUpdate) {
                    GlassOutlinedButton(onClick = onFillMissing, enabled = !committing) {
                        Text(stringResource(R.string.assistant_draft_fill_missing))
                    }
                }
                if (draft.lookupFailed || !draft.hasTitle) {
                    GlassOutlinedButton(
                        onClick = { onManual(draft.isbn) },
                        enabled = !committing,
                    ) {
                        Text(stringResource(R.string.assistant_draft_manual))
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftField(
    draft: AssistantDraft,
    field: String,
    committing: Boolean,
    onFieldChange: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
) {
    val label = assistantFieldLabel(field)
    val changedLabel = stringResource(R.string.assistant_draft_changed)
    val displayLabel =
        buildString {
            append(label)
            if (field in draft.missing) append(" *")
            if (draft.isUpdate && field in draft.fields) append(" · ").append(changedLabel)
        }
    val sourceKey = draft.sources[field]
    val sourceText = if (sourceKey != null) assistantSourceLabel(sourceKey) else null
    GlassTextField(
        value = draft.fieldInputValue(field),
        onValueChange = { value -> onFieldChange(field, value) },
        modifier = modifier.fillMaxWidth(),
        label = displayLabel,
        enabled = !committing,
        singleLine = true,
        keyboardOptions =
            if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal)
            else KeyboardOptions.Default,
        supportingText = sourceText?.let { text -> { Text(text) } },
    )
}

@Composable
private fun joinedFieldLabels(fields: List<String>): String {
    val parts = ArrayList<String>(fields.size)
    for (field in fields) parts.add(assistantFieldLabel(field))
    return parts.joinToString(" / ")
}

@Composable
internal fun assistantFieldLabel(field: String): String =
    when (field) {
        "title_cn" -> stringResource(R.string.form_title_cn)
        "title" -> stringResource(R.string.form_title_original)
        "isbn" -> stringResource(R.string.book_detail_field_isbn)
        "author_names" -> stringResource(R.string.form_authors)
        "publisher_name" -> stringResource(R.string.book_detail_field_publisher)
        "publish_date" -> stringResource(R.string.book_detail_field_publish_date)
        "pages" -> stringResource(R.string.book_detail_field_pages)
        "price" -> stringResource(R.string.book_detail_field_price)
        "binding_type" -> stringResource(R.string.book_detail_field_binding)
        "translator" -> stringResource(R.string.book_detail_field_translator)
        "language" -> stringResource(R.string.book_detail_field_language)
        "summary" -> stringResource(R.string.form_summary)
        "introduction" -> stringResource(R.string.form_introduction)
        "catalog" -> stringResource(R.string.book_detail_field_catalog)
        "thumb_image" -> stringResource(R.string.form_thumb)
        "douban_score" -> stringResource(R.string.book_detail_field_douban)
        "tags" -> stringResource(R.string.form_tags)
        "purchase_price" -> stringResource(R.string.book_detail_field_purchase_price)
        "purchase_date" -> stringResource(R.string.book_detail_field_purchase_date)
        "purchase_store" -> stringResource(R.string.book_detail_field_purchase_store)
        "read_state" -> stringResource(R.string.book_detail_field_read_state)
        "bookshelf_name" -> stringResource(R.string.book_detail_field_bookshelf)
        "category_path" -> stringResource(R.string.book_detail_field_category)
        "brand_name" -> stringResource(R.string.book_detail_field_brand)
        "book_series_name" -> stringResource(R.string.book_detail_field_series)
        "paper_type" -> stringResource(R.string.book_detail_field_paper)
        "compose_type" -> stringResource(R.string.form_compose)
        "book_count" -> stringResource(R.string.form_book_count)
        "edition" -> stringResource(R.string.book_detail_field_edition)
        "printing_info" -> stringResource(R.string.book_detail_field_printing)
        "printed_number" -> stringResource(R.string.book_detail_field_printing_count)
        "registered" -> stringResource(R.string.form_registered)
        "in_wish" -> stringResource(R.string.form_in_wish)
        "link" -> stringResource(R.string.book_detail_field_link)
        else -> field
    }

@Composable
private fun assistantSourceLabel(source: String): String =
    when (source) {
        "douban" -> stringResource(R.string.assistant_source_douban)
        "dangdang" -> stringResource(R.string.assistant_source_dangdang)
        "user" -> stringResource(R.string.assistant_source_user)
        "foreign" -> stringResource(R.string.assistant_source_foreign)
        else -> source
    }
