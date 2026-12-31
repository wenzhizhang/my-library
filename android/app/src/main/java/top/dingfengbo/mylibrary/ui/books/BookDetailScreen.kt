package top.dingfengbo.mylibrary.ui.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.ui.common.AppBackButton
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.BorderlessIconButton
import top.dingfengbo.mylibrary.api.models.BookCard
import top.dingfengbo.mylibrary.api.models.BookResponse
import top.dingfengbo.mylibrary.api.models.BookResponseAuthorsInner
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.model.CatalogEntity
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
import top.dingfengbo.mylibrary.ui.common.GlassNotice
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTag
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.glassSurface
import top.dingfengbo.mylibrary.ui.common.rememberHaptics

private val DetailChevronSize = 20.dp

private val DetailLinkMinHeight = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    container: AppContainer,
    bookId: Int,
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    onOpenBook: (Int, CardMorphOrigin) -> Unit,
    onOpenEntity: (CatalogEntity, Int) -> Unit,
    onAskAssistant: ((Int) -> Unit)? = null,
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
                        text = ui.book?.displayTitle() ?: stringResource(R.string.book_detail_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppBackButton(onClick = onBack)
                },
                actions = {
                    if (ui.book != null) {
                        if (onAskAssistant != null) {
                            BorderlessIconButton(onClick = { onAskAssistant(bookId) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_assistant),
                                    contentDescription = stringResource(R.string.assistant_open),
                                )
                            }
                        }
                        BorderlessIconButton(onClick = { onEdit(bookId) }) {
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
                onOpenEntity = onOpenEntity,
                onCopyIsbn = copyIsbn,
                contentPadding = padding,
            )
        }
    }

    if (confirmingDelete) {
        val title = ui.book?.displayTitle().orEmpty()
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
    onOpenEntity: (CatalogEntity, Int) -> Unit,
    onCopyIsbn: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    var scoreRevealPlayed by remember(book.id) { mutableStateOf(false) }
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BookCover(book.thumbImage, Modifier.size(120.dp))
                        Spacer(Modifier.height(Spacing.sm))
                        DoubanScoreRing(
                            score = book.doubanScore,
                            animate = !scoreRevealPlayed,
                            onAnimationFinished = { scoreRevealPlayed = true },
                        )
                    }
                    Spacer(Modifier.width(Spacing.lg))
                    Column(Modifier.weight(1f)) {
                        val displayTitle = book.displayTitle()
                        val chineseTitle = book.titleCn?.takeIf { it.isNotBlank() }
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (chineseTitle != null && book.title != chineseTitle) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val authors = book.authors.orEmpty()
                            .filter { !it.name.isNullOrBlank() }
                        if (authors.isNotEmpty()) {
                            Spacer(Modifier.height(Spacing.sm))
                            AuthorLinks(
                                authors = authors,
                                onOpenAuthor = { authorId ->
                                    onOpenEntity(CatalogEntity.Author, authorId)
                                },
                            )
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
                    DetailEntry(R.string.book_detail_field_isbn, book.isbn),
                    DetailEntry(
                        labelRes = R.string.book_detail_field_publisher,
                        value = book.publisher?.name,
                        onClick = book.publisher?.id?.let { id ->
                            { onOpenEntity(CatalogEntity.Publisher, id) }
                        },
                    ),
                    DetailEntry(R.string.book_detail_field_publish_date, book.publishDate.asDate()),
                    DetailEntry(
                        labelRes = R.string.book_detail_field_brand,
                        value = book.brand?.name,
                        onClick = book.brand?.id?.let { id ->
                            { onOpenEntity(CatalogEntity.Brand, id) }
                        },
                    ),
                    DetailEntry(
                        labelRes = R.string.book_detail_field_series,
                        value = book.bookSeries?.name,
                        onClick = book.bookSeries?.id?.let { id ->
                            { onOpenEntity(CatalogEntity.Series, id) }
                        },
                    ),
                    DetailEntry(R.string.book_detail_field_binding, book.bindingType),
                    DetailEntry(R.string.book_detail_field_paper, book.paperType),
                    DetailEntry(R.string.book_detail_field_pages, book.pages?.toString()),
                    DetailEntry(R.string.book_detail_field_language, book.language),
                    DetailEntry(R.string.book_detail_field_edition, book.edition),
                    DetailEntry(R.string.book_detail_field_printing, book.printingInfo),
                    DetailEntry(R.string.book_detail_field_printing_count, book.printedNumber?.toString()),
                    DetailEntry(R.string.book_detail_field_price, book.price?.toPlainString()),
                ),
                onCopyIsbn = onCopyIsbn,
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_purchase,
                entries = listOf(
                    DetailEntry(R.string.book_detail_field_purchase_price, book.purchasePrice?.toPlainString()),
                    DetailEntry(R.string.book_detail_field_purchase_date, book.purchaseDate.asDate()),
                    DetailEntry(R.string.book_detail_field_purchase_store, book.purchaseStore),
                ),
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_shelf,
                entries = listOf(
                    book.category?.let { category ->
                        DetailEntry(
                            labelRes = R.string.book_detail_field_category,
                            value = category.path,
                            onClick = { onOpenEntity(CatalogEntity.Category, category.id) },
                        )
                    },
                    DetailEntry(
                        labelRes = R.string.book_detail_field_bookshelf,
                        value = book.bookshelf?.name,
                        onClick = book.bookshelf?.id?.let { id ->
                            { onOpenEntity(CatalogEntity.Bookshelf, id) }
                        },
                    ),
                    DetailEntry(R.string.book_detail_field_tags, book.tags.orEmpty().joinToString(", ")),
                ).filterNotNull(),
            )
        }

        item {
            DetailSection(
                titleRes = R.string.book_detail_section_content,
                entries = listOf(
                    DetailEntry(R.string.book_detail_field_summary, book.summary),
                    DetailEntry(R.string.book_detail_field_introduction, book.introduction),
                    DetailEntry(R.string.book_detail_field_catalog, book.catalog),
                ),
                stacked = true,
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

private fun BookResponse.displayTitle(): String =
    titleCn?.takeIf { it.isNotBlank() } ?: title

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
    SectionTitle(titleRes, Modifier.fillMaxWidth().padding(top = Spacing.lg, bottom = Spacing.xs))
}

@Composable
private fun SectionTitle(titleRes: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

@Composable
private fun LinkChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(DetailChevronSize),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthorLinks(
    authors: List<BookResponseAuthorsInner>,
    onOpenAuthor: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        authors.forEach { author ->
            val authorId = author.id
            val name = author.name.orEmpty()
            if (authorId != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = DetailLinkMinHeight)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { onOpenAuthor(authorId) }
                        .padding(horizontal = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Spacing.lg),
                    )
                }
            } else {
                Text(name, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private data class DetailEntry(
    val labelRes: Int,
    val value: String?,
    val onClick: (() -> Unit)? = null,
)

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
    entries: List<DetailEntry>,
    stacked: Boolean = false,
    onCopyIsbn: ((String) -> Unit)? = null,
) {
    val visible = entries.filter { !it.value.isNullOrBlank() }
    if (visible.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = Spacing.lg)) {
        SectionTitle(
            titleRes,
            Modifier.padding(start = Spacing.xs, bottom = Spacing.xs),
        )
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tone = GlassTone.Regular,
            elevation = 8.dp,
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs),
        ) {
            visible.forEach { field ->
                DetailRow(
                    labelRes = field.labelRes,
                    value = field.value,
                    onClick = field.onClick,
                    onCopy = if (field.labelRes == R.string.book_detail_field_isbn) onCopyIsbn else null,
                    stacked = stacked,
                )
            }
        }
    }
}

/** [onCopy] is non-null only for the ISBN; linked fields navigate to their model detail page. */
@Composable
private fun DetailRow(
    labelRes: Int,
    value: String?,
    onClick: (() -> Unit)? = null,
    onCopy: ((String) -> Unit)? = null,
    stacked: Boolean = false,
) {
    if (value.isNullOrBlank()) return
    val interactionModifier = when {
        onClick != null ->
            Modifier
                .heightIn(min = DetailLinkMinHeight)
                .clickable(role = Role.Button, onClick = onClick)
        onCopy != null ->
            Modifier.combinedClickable(onClick = { onCopy(value) }, onLongClick = { onCopy(value) })
        else -> Modifier
    }
    val valueStyle = if (labelRes == R.string.book_detail_field_isbn) {
        // The ISBN is an identifier: monospace, like a UUID or the server URL.
        MaterialTheme.typography.bodyMedium + IdentifierTextStyle
    } else {
        MaterialTheme.typography.bodyMedium
    }
    val valueColor = if (onClick != null) MaterialTheme.colorScheme.primary else Color.Unspecified

    if (stacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(interactionModifier)
                .padding(vertical = Spacing.sm),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (onClick != null) LinkChevron()
            }
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = value,
                style = valueStyle,
                color = valueColor,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(interactionModifier)
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(88.dp),
            )
            Text(
                text = value,
                style = valueStyle,
                color = valueColor,
                modifier = Modifier.weight(1f),
            )
            if (onClick != null) LinkChevron()
        }
    }
}

/** The backend sends naive timestamps (`2006-01-01T00:00:00`); only the date matters here. */
private fun String?.asDate(): String? = this?.takeIf { it.isNotBlank() }?.take(10)
