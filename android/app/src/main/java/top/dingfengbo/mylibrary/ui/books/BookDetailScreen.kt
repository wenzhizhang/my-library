package top.dingfengbo.mylibrary.ui.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.api.models.BookCard
import top.dingfengbo.mylibrary.api.models.BookResponse
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.theme.IdentifierTextStyle
import top.dingfengbo.mylibrary.theme.MediumCornerRadius
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.statusColors
import top.dingfengbo.mylibrary.ui.common.DetailLoadError
import top.dingfengbo.mylibrary.ui.common.DetailSkeleton
import top.dingfengbo.mylibrary.ui.common.GlassAlertDialog
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassButtonTone
import top.dingfengbo.mylibrary.ui.common.GlassCard
import top.dingfengbo.mylibrary.ui.common.GlassIconButton
import top.dingfengbo.mylibrary.ui.common.GlassNotice
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTag
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.glassSurface
import top.dingfengbo.mylibrary.ui.common.rememberHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    container: AppContainer,
    bookId: Int,
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    onOpenBook: (Int, CardMorphOrigin) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookDetailViewModel = viewModel {
        BookDetailViewModel(container.bookRepository, container.libraryEvents, bookId)
    },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var confirmingDelete by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val haptics = rememberHaptics()
    val isbnCopied = stringResource(R.string.book_detail_isbn_copied)

    // The book is gone: leaving is the only sensible thing left to do.
    LaunchedEffect(ui.deleted) {
        if (ui.deleted) onBack()
    }

    // One copy path for the ISBN: the clipboard, a tick you can feel, and a line that says the copy
    // happened — a silent clipboard write on a long press is indistinguishable from nothing.
    val copyIsbn: (String) -> Unit = { isbn ->
        clipboard.setText(AnnotatedString(isbn))
        haptics.confirm()
        scope.launch { snackbarHostState.showSnackbar(isbnCopied) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = {
                    Text(
                        text = ui.book?.let { it.titleCn.ifBlank { it.title } }
                            ?: stringResource(R.string.book_detail_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                        )
                    }
                },
                actions = {
                    if (ui.book != null) {
                        GlassIconButton(onClick = { onEdit(bookId) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.book_detail_edit),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { padding ->
        when {
            ui.loading && ui.book == null -> DetailSkeleton(Modifier.fillMaxSize().padding(padding))

            ui.book == null -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                // The shared detail-load failure, so a book that will not load looks like a
                // collection that will not load.
                DetailLoadError(error = ui.error, onRetry = viewModel::load)
            }

            else -> BookDetailContent(
                book = ui.book!!,
                archived = ui.archived,
                working = ui.working,
                actionError = ui.actionError,
                similar = ui.similar,
                onArchive = viewModel::archive,
                onDelete = { confirmingDelete = true },
                onOpenBook = onOpenBook,
                onCopyIsbn = copyIsbn,
                contentPadding = padding,
            )
        }
    }

    if (confirmingDelete) {
        val title = ui.book?.let { it.titleCn.ifBlank { it.title } }.orEmpty()
        GlassAlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.book_detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.book_detail_delete_confirm_message, title)) },
            confirmButton = {
                GlassButton(
                    tone = GlassButtonTone.Danger,
                    onClick = {
                        confirmingDelete = false
                        viewModel.delete()
                    },
                ) { Text(stringResource(R.string.book_detail_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
internal fun SimilarBookContent(
    card: BookCard,
    sharedCount: Int?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(Spacing.xs)) {
        BookCover(card.thumbImage, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = card.titleCn?.takeIf { it.isNotBlank() } ?: card.title.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        sharedCount?.let { count ->
            Text(
                text = stringResource(R.string.book_detail_shared_tags, count),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BookDetailContent(
    book: BookResponse,
    archived: Boolean,
    working: Boolean,
    actionError: Throwable?,
    similar: List<top.dingfengbo.mylibrary.data.model.SimilarBookHit>,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenBook: (Int, CardMorphOrigin) -> Unit,
    onCopyIsbn: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                tone = GlassTone.Strong,
                elevation = 16.dp,
                contentPadding = PaddingValues(Spacing.lg),
            ) {
                Row(Modifier.fillMaxWidth()) {
                BookCover(book.thumbImage, Modifier.size(120.dp))
                Spacer(Modifier.width(Spacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = book.titleCn.ifBlank { book.title },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (book.title.isNotBlank() && book.title != book.titleCn) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val authors = book.authors.orEmpty()
                        .mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
                        .joinToString(", ")
                    if (authors.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.sm))
                        Text(authors, style = MaterialTheme.typography.bodyMedium)
                    }
                    val translator = book.translator
                    if (!translator.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.book_detail_field_translator) + " " + translator,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                }
            }
        }

        item { StatusChips(book = book, archived = archived) }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_publishing,
                entries = listOf(
                    R.string.book_detail_field_isbn to book.isbn,
                    R.string.book_detail_field_publisher to book.publisher?.name,
                    R.string.book_detail_field_publish_date to book.publishDate.asDate(),
                    R.string.book_detail_field_brand to book.brand?.name,
                    R.string.book_detail_field_series to book.bookSeries?.name,
                    R.string.book_detail_field_binding to book.bindingType,
                    R.string.book_detail_field_paper to book.paperType,
                    R.string.book_detail_field_pages to book.pages?.toString(),
                    R.string.book_detail_field_language to book.language,
                    R.string.book_detail_field_edition to book.edition,
                    R.string.book_detail_field_printing to book.printingInfo,
                    R.string.book_detail_field_printing_count to book.printedNumber?.toString(),
                    R.string.book_detail_field_price to book.price?.toPlainString(),
                ),
                onCopyIsbn = onCopyIsbn,
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_purchase,
                entries = listOf(
                    R.string.book_detail_field_purchase_price to book.purchasePrice?.toPlainString(),
                    R.string.book_detail_field_purchase_date to book.purchaseDate.asDate(),
                    R.string.book_detail_field_purchase_store to book.purchaseStore,
                    R.string.book_detail_field_link to book.link,
                ),
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_shelf,
                entries = listOf(
                    R.string.book_detail_field_category to book.category?.path,
                    R.string.book_detail_field_bookshelf to book.bookshelf?.name,
                    R.string.book_detail_field_tags to book.tags.orEmpty().joinToString(", "),
                ),
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_content,
                entries = listOf(
                    R.string.book_detail_field_douban to book.doubanScore?.toPlainString(),
                    R.string.book_detail_field_summary to book.summary,
                    R.string.book_detail_field_introduction to book.introduction,
                    R.string.book_detail_field_catalog to book.catalog,
                ),
            )
        }

        if (similar.isNotEmpty()) {
            item { SectionHeader(R.string.book_detail_similar) }
            item {
                val cornerPx = with(LocalDensity.current) { MediumCornerRadius.toPx() }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(similar, key = { it.id ?: 0 }) { hit ->
                        val bounds = remember(hit.id) { CardBounds() }
                        val card = BookCard(
                            id = hit.id,
                            title = hit.title,
                            titleCn = hit.titleCn,
                            thumbImage = hit.thumbImage,
                        )
                        Column(
                            Modifier
                                .width(98.dp)
                                .onGloballyPositioned { bounds.rect = it.boundsInRoot() }
                                .glassSurface(
                                    shape = MaterialTheme.shapes.medium,
                                    tone = GlassTone.Regular,
                                    elevation = 8.dp,
                                )
                                .clickable(enabled = hit.id != null) {
                                    hit.id?.let { id ->
                                        onOpenBook(
                                            id,
                                            CardMorphOrigin(
                                                bookId = id,
                                                bounds = bounds.rect,
                                                cornerRadiusPx = cornerPx,
                                                card = card,
                                                layout = CardMorphLayout.Similar,
                                                sharedCount = hit.sharedCount,
                                            ),
                                        )
                                    }
                                }
                        ) {
                            SimilarBookContent(
                                card = card,
                                sharedCount = hit.sharedCount,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(top = Spacing.lg, bottom = Spacing.lg)) {
                if (actionError != null) {
                    GlassNotice(color = MaterialTheme.colorScheme.error) {
                        Text(
                            text = errorMessage(actionError) ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    GlassOutlinedButton(
                        onClick = onArchive,
                        // `archived` is this screen's own flag: the loaded book only stops saying
                        // `archived = false` after a reload, which used to leave the button armed
                        // for a second archive call. A success leaves the button disabled.
                        enabled = !working && !archived && book.archived != true,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.book_detail_archive)) }
                    GlassButton(
                        onClick = onDelete,
                        enabled = !working,
                        tone = GlassButtonTone.Danger,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(stringResource(R.string.book_detail_delete))
                    }
                }
            }
        }
    }
}

/**
 * The book's state as tinted chips: reading progress, wishlist and archive are what the reader
 * scans for, and as plain field rows they read like data instead of status.
 */
@Composable
private fun StatusChips(book: BookResponse, archived: Boolean) {
    val readState = book.readState?.takeIf { it.isNotBlank() }
    val isArchived = archived || book.archived == true
    if (readState == null && book.inWish != true && !isArchived) return

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (readState != null) {
            StatusChip(
                // An unrecognised state shows as the backend sent it, not as a label saying nothing.
                label = ReadState.labelResFor(readState)?.let { stringResource(it) } ?: readState,
                tint = readStateTint(readState),
            )
        }
        if (book.inWish == true) {
            StatusChip(stringResource(R.string.book_detail_field_wish), statusColors().wishlist)
        }
        if (isArchived) {
            StatusChip(stringResource(R.string.book_detail_field_archived), statusColors().archived)
        }
    }
}

@Composable
private fun StatusChip(label: String, tint: Color) {
    GlassTag(text = label, color = tint)
}

/** The reading-state tints from the palette; anything the backend adds reads as "no state yet". */
@Composable
private fun readStateTint(state: String): Color =
    when (state) {
        ReadState.Read.value -> statusColors().read
        ReadState.Reading.value -> statusColors().reading
        ReadState.Unread.value -> statusColors().unread
        ReadState.Abandoned.value -> statusColors().archived
        else -> statusColors().unread
    }

/** A section title with its divider, for sections whose body is not a list of detail rows. */
@Composable
private fun SectionHeader(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.lg, bottom = Spacing.xs),
    )
}

/**
 * One titled block of detail rows.
 *
 * Renders nothing at all when every value is blank: a header over an empty block is noise, and most
 * books have no purchase data at all.
 *
 * @param onCopyIsbn the long-press action for the ISBN row — the one row here that does something.
 */
@Composable
private fun DetailSection(
    titleRes: Int,
    entries: List<Pair<Int, String?>>,
    onCopyIsbn: ((String) -> Unit)? = null,
) {
    val visible = entries.filter { !it.second.isNullOrBlank() }
    if (visible.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = Spacing.lg)) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = Spacing.xs, bottom = Spacing.xs),
        )
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tone = GlassTone.Regular,
            elevation = 8.dp,
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs),
        ) {
            visible.forEach { (labelRes, value) ->
                DetailRow(
                    labelRes = labelRes,
                    value = value,
                    onCopy = if (labelRes == R.string.book_detail_field_isbn) onCopyIsbn else null,
                )
            }
        }
    }
}

/** [onCopy] is non-null only for the ISBN: every other row is data you can only read. */
@Composable
private fun DetailRow(labelRes: Int, value: String?, onCopy: ((String) -> Unit)? = null) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onCopy == null) Modifier
                else Modifier.combinedClickable(onClick = { onCopy(value) }, onLongClick = { onCopy(value) })
            )
            .padding(vertical = Spacing.xs),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(88.dp),
        )
        Text(
            text = value,
            // The ISBN is an identifier: monospace, like a UUID or the server URL.
            style = if (labelRes == R.string.book_detail_field_isbn) {
                MaterialTheme.typography.bodyMedium + IdentifierTextStyle
            } else {
                MaterialTheme.typography.bodyMedium
            },
            modifier = Modifier.weight(1f),
        )
    }
}

/** The backend sends naive timestamps (`2006-01-01T00:00:00`); only the date matters here. */
private fun String?.asDate(): String? = this?.takeIf { it.isNotBlank() }?.take(10)
