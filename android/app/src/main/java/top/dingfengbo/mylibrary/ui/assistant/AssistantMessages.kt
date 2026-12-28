package top.dingfengbo.mylibrary.ui.assistant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.model.AssistantBook
import top.dingfengbo.mylibrary.data.model.AssistantCandidate
import top.dingfengbo.mylibrary.data.model.AssistantMessage
import top.dingfengbo.mylibrary.data.model.AssistantRole
import top.dingfengbo.mylibrary.data.model.AssistantStatsTable
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.books.BookCover
import top.dingfengbo.mylibrary.ui.common.GlassCard
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.glassSurface

@Composable
internal fun AssistantEmptyState(onExample: (String) -> Unit, modifier: Modifier = Modifier) {
    val examples =
        listOf(
            R.string.assistant_example1,
            R.string.assistant_example2,
            R.string.assistant_example3,
        ).map { stringResource(it) }
    Column(
        modifier = modifier.fillMaxWidth().padding(top = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        GlassCard(
            tone = GlassTone.Soft,
            elevation = 0.dp,
            contentPadding = PaddingValues(Spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.assistant_greeting),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.assistant_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.assistant_empty),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = Spacing.sm),
        )
        examples.forEach { example ->
            GlassOutlinedButton(
                onClick = { onExample(example) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(example, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun AssistantMessageItem(
    message: AssistantMessage,
    onOpenBook: (Int) -> Unit,
    onQuote: (AssistantBook) -> Unit,
    onMore: () -> Unit,
) {
    val content =
        when (val local = message.localText) {
            null -> message.text
            else -> stringResource(local.res, *local.args.toTypedArray())
        }
    val isUser = message.role == AssistantRole.User
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        if (content.isNotEmpty() && !message.isMore) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isUser) 0.86f else 0.92f)
                    .glassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = if (isUser) GlassTone.Strong else GlassTone.Regular,
                        elevation = if (isUser) 6.dp else 4.dp,
                        tint =
                            if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else Color.Unspecified,
                        borderColor =
                            if (message.error) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            else null,
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (message.error) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (!isUser) {
            if (message.rewritten.isNotBlank()) {
                Text(
                    text = stringResource(R.string.assistant_rewritten, message.rewritten),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs, start = Spacing.xs),
                )
            }
            message.statsTable?.takeIf { it.rows.isNotEmpty() }?.let { table ->
                AssistantStatsTable(table, modifier = Modifier.padding(top = Spacing.sm))
            }
            if (showsBookList(message)) {
                AssistantBookList(
                    label =
                        stringResource(
                            if (message.isMore) R.string.assistant_more_books
                            else R.string.assistant_books
                        ),
                    books = message.books,
                    onOpenBook = onOpenBook,
                    onQuote = onQuote,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            if (message.hasMore) {
                GlassOutlinedButton(
                    onClick = onMore,
                    modifier = Modifier.padding(top = Spacing.sm),
                ) {
                    Text(stringResource(R.string.assistant_more_cta))
                }
            }
        }
    }
}

private fun showsBookList(message: AssistantMessage): Boolean =
    message.books.isNotEmpty() && (!message.focused || message.scope == "author")

@Composable
private fun AssistantStatsTable(table: AssistantStatsTable, modifier: Modifier = Modifier) {
    val columnCount = maxOf(table.columns.size, table.rows.maxOfOrNull { it.size } ?: 0)
    if (columnCount == 0) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(12.dp), tone = GlassTone.Soft, elevation = 0.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (table.columns.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                for (index in 0 until columnCount) {
                    Text(
                        text = table.columns.getOrElse(index) { "" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                }
            }
        }
        table.rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                for (index in 0 until columnCount) {
                    Text(
                        text = row.getOrElse(index) { "" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantBookList(
    label: String,
    books: List<AssistantBook>,
    onOpenBook: (Int) -> Unit,
    onQuote: (AssistantBook) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        books.forEach { book ->
            AssistantBookRow(book, onOpenBook, onQuote)
        }
    }
}

@Composable
private fun AssistantBookRow(
    book: AssistantBook,
    onOpenBook: (Int) -> Unit,
    onQuote: (AssistantBook) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(12.dp), tone = GlassTone.Regular, elevation = 6.dp)
            .clickable(role = Role.Button) { onOpenBook(book.bookId) }
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        BookCover(
            path = book.thumbImage,
            modifier = Modifier.width(38.dp).height(52.dp).clip(RoundedCornerShape(6.dp)),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = book.displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (book.authors.isNotEmpty()) {
                Text(
                    text = book.authors.joinToString(" / "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { onQuote(book) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.assistant_quote),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantCandidateList(
    candidates: List<AssistantCandidate>,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (candidates.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = stringResource(R.string.assistant_draft_candidates),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            candidates.forEach { candidate ->
                GlassOutlinedButton(
                    onClick = { onSelect(candidate.bookId) },
                    enabled = enabled,
                ) {
                    Text(candidate.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun AssistantLoadingBubble() {
    Row(
        modifier = Modifier
            .glassSurface(shape = RoundedCornerShape(18.dp), tone = GlassTone.Regular, elevation = 4.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        GlassSpinner(Modifier.size(16.dp), strokeWidth = 2.dp)
        Text(
            text = stringResource(R.string.assistant_thinking),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
