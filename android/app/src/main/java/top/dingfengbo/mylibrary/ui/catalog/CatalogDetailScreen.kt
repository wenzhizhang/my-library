package top.dingfengbo.mylibrary.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import top.dingfengbo.mylibrary.ui.books.CardMorphOrigin
import top.dingfengbo.mylibrary.ui.books.CardMorphLayout
import top.dingfengbo.mylibrary.ui.books.CardBounds
import top.dingfengbo.mylibrary.theme.CardCornerRadius
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.ui.common.AppBackButton
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.BorderlessIconButton
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.model.CatalogEntity
import top.dingfengbo.mylibrary.data.model.EntityAttribute
import top.dingfengbo.mylibrary.data.model.EntityDetail
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.books.BookCover
import top.dingfengbo.mylibrary.ui.books.BookRowItem
import top.dingfengbo.mylibrary.ui.common.BookListSkeleton
import top.dingfengbo.mylibrary.ui.common.DetailSkeleton
import top.dingfengbo.mylibrary.ui.common.EmptyState
import top.dingfengbo.mylibrary.ui.common.ErrorState
import top.dingfengbo.mylibrary.ui.common.GlassAlertDialog
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassButtonTone
import top.dingfengbo.mylibrary.ui.common.GlassCard
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.ListRevealState
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.listReveal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogDetailScreen(
    container: AppContainer,
    entity: CatalogEntity,
    entityId: Int,
    onBack: () -> Unit,
    onOpenBook: (Int, CardMorphOrigin) -> Unit,
    onAskAssistant: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: CatalogDetailViewModel = viewModel {
        CatalogDetailViewModel(container.catalogRepository, container.libraryEvents, entity, entityId)
    },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val cardCornerPx = with(LocalDensity.current) { CardCornerRadius.toPx() }
    var confirmingDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val reveal = remember { ListRevealState() }

    LaunchedEffect(ui.deleted) {
        if (ui.deleted) onBack()
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { viewModel.onBooksScrolledTo(it) }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            AppTopBar(
                title = {
                    Text(
                        text = ui.detail?.title ?: stringResource(entity.titleRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppBackButton(onClick = onBack)
                },
                actions = {
                    if (ui.detail != null) {
                        if (onAskAssistant != null) {
                            BorderlessIconButton(onClick = { onAskAssistant(entityId) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_assistant),
                                    contentDescription = stringResource(R.string.assistant_open),
                                )
                            }
                        }
                        BorderlessIconButton(onClick = { viewModel.onEditingChange(true) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.catalog_edit),
                            )
                        }
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        val detail = ui.detail
        when {
            ui.loading && detail == null ->
                DetailSkeleton(Modifier.fillMaxSize().padding(padding))

            detail == null -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                ErrorState(
                    message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
                    onRetry = viewModel::load,
                )
            }

            else -> {
                val showHeader =
                    entity != CatalogEntity.Category &&
                        entity != CatalogEntity.Bookshelf &&
                        entity != CatalogEntity.Series
                val intro = detail.attributes[EntityAttribute.Intro]?.trim().orEmpty()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    if (showHeader) {
                        item {
                            CatalogHeaderCard(
                                entity = entity,
                                detail = detail,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (intro.isNotEmpty()) {
                        item {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (showHeader) Spacing.md else 0.dp),
                                tone = GlassTone.Regular,
                                elevation = 8.dp,
                            ) {
                                Text(intro, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (ui.booksTotal > 0) {
                                stringResource(R.string.catalog_related_books_count, ui.booksTotal)
                            } else {
                                stringResource(R.string.catalog_related_books)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = if (showHeader || intro.isNotEmpty()) Spacing.lg else Spacing.xs,
                                ),
                        )
                    }

                // The book list's own row, so a book looks the same wherever it is listed.
                items(ui.books, key = { it.id ?: 0 }) { book ->
                    val bounds = remember(book.id) { CardBounds() }
                    BookRowItem(
                        book = book,
                        onClick = {
                            val id = book.id
                            if (id != null) {
                                onOpenBook(
                                    id,
                                    CardMorphOrigin(
                                        bookId = id,
                                        bounds = bounds.rect,
                                        cornerRadiusPx = cardCornerPx,
                                        card = book,
                                        layout = CardMorphLayout.Row,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier
                            .onGloballyPositioned { bounds.rect = it.boundsInRoot() }
                            .listReveal(book.id ?: 0, reveal),
                    )
                }

                item {
                    when {
                        // A failed page is not "no books": the count above came from the entity itself.
                        ui.booksError != null -> ErrorState(
                            message = errorMessage(ui.booksError) ?: stringResource(R.string.error_unknown),
                            onRetry = viewModel::retryBooks,
                        )

                        ui.booksLoading && ui.books.isEmpty() -> BookListSkeleton(rows = 3)

                        ui.books.isEmpty() -> EmptyState(
                            icon = Icons.Default.Menu,
                            title = stringResource(R.string.catalog_no_books),
                        )

                        ui.booksLoadingMore -> Row(
                            Modifier.fillMaxWidth().padding(Spacing.sm),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            GlassSpinner(Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                }

                item {
                    Column(Modifier.fillMaxWidth().padding(top = Spacing.lg, bottom = Spacing.lg)) {
                        if (ui.actionError != null) {
                            ErrorState(
                                message = errorMessage(ui.actionError) ?: stringResource(R.string.error_unknown),
                            )
                            Spacer(Modifier.height(Spacing.sm))
                        }
                        GlassOutlinedButton(
                            onClick = { confirmingDelete = true },
                            enabled = !ui.saving,
                            contentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(Spacing.sm))
                            Text(stringResource(R.string.catalog_delete))
                        }
                    }
                }
                }
            }
        }
    }

    val detail = ui.detail
    if (ui.editing && detail != null) {
        CatalogEditDialog(
            entity = entity,
            attributes = entity.editable,
            initial = detail.edit,
            onSave = { edit -> viewModel.save(edit) },
            onDismiss = { viewModel.onEditingChange(false) },
            loadChoices = container.catalogRepository::attributeChoices,
        )
    }

    if (confirmingDelete) {
        GlassAlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.catalog_delete_confirm_title, detail?.title.orEmpty())) },
            text = { Text(stringResource(R.string.catalog_delete_confirm_message)) },
            confirmButton = {
                GlassButton(
                    tone = GlassButtonTone.Danger,
                    onClick = {
                        confirmingDelete = false
                        viewModel.delete()
                    },
                ) { Text(stringResource(R.string.catalog_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun CatalogHeaderCard(
    entity: CatalogEntity,
    detail: EntityDetail,
    modifier: Modifier = Modifier,
) {
    val photo = detail.photo?.trim()?.takeIf { it.isNotEmpty() }
    GlassCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        tone = GlassTone.Strong,
        elevation = 16.dp,
        contentPadding = PaddingValues(Spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (photo != null) {
                BookCover(path = photo, modifier = Modifier.size(96.dp))
                Spacer(Modifier.width(Spacing.lg))
            }
            Column(Modifier.weight(1f)) {
                when (entity) {
                    CatalogEntity.Author -> AuthorHeading(detail)
                    CatalogEntity.Publisher,
                    CatalogEntity.Brand -> FitSingleLineText(
                        text = detail.title.trim(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CatalogEntity.Category,
                    CatalogEntity.Bookshelf,
                    CatalogEntity.Series -> Unit
                }
            }
        }
    }
}

@Composable
private fun AuthorHeading(detail: EntityDetail) {
    val originalName = detail.attributes[EntityAttribute.Name]?.trim().orEmpty()
        .ifBlank { detail.title.trim() }
    val chineseName = detail.attributes[EntityAttribute.NameCn]?.trim().orEmpty()
    val primaryName = chineseName.ifBlank { originalName }
    val secondaryName = originalName.takeIf {
        chineseName.isNotBlank() && chineseName != originalName && it.isNotBlank()
    }
    val nationality = nationalityLine(detail)
    Column(Modifier.fillMaxWidth()) {
        if (primaryName.isNotBlank()) {
            FitSingleLineText(
                text = primaryName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (secondaryName != null) {
            Spacer(Modifier.height(Spacing.xs))
            FitSingleLineText(
                text = secondaryName,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (nationality != null) {
            if (primaryName.isNotBlank()) Spacer(Modifier.height(Spacing.xs))
            Text(
                text = nationality,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun nationalityLine(detail: EntityDetail): String? {
    val nation = detail.attributes[EntityAttribute.Nation]?.trim().orEmpty()
    if (nation.isBlank()) return null
    if (!isChinaNation(nation)) return nation
    val dynasty = detail.attributes[EntityAttribute.Dynasty]?.trim().orEmpty()
    return if (dynasty.isEmpty()) {
        stringResource(R.string.author_nation_china)
    } else {
        stringResource(R.string.author_nation_china_with_dynasty, dynasty)
    }
}

private fun isChinaNation(nation: String): Boolean =
    ChinaNationAliases.any { nation.equals(it, ignoreCase = true) }

// The backend may store the nationality as Simplified/Traditional Chinese or English.
private val ChinaNationAliases = setOf("中国", "中國", "china")

@Composable
private fun FitSingleLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    minFontSizeSp: Float = 11f,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val maxWidthPx = constraints.maxWidth
        val fittedFontSizeSp = remember(measurer, text, maxWidthPx, style, minFontSizeSp) {
            val maxFontSizeSp = style.fontSize.value
            val floor = minFontSizeSp.coerceAtMost(maxFontSizeSp)
            if (maxWidthPx <= 0 || maxWidthPx == Constraints.Infinity) {
                maxFontSizeSp
            } else {
                var low = floor
                var high = maxFontSizeSp
                repeat(8) {
                    val mid = (low + high) / 2f
                    val measuredWidth =
                        measurer.measure(
                            text = AnnotatedString(text),
                            style = style.copy(
                                fontSize = mid.sp,
                                lineHeight = TextUnit.Unspecified,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        ).size.width
                    if (measuredWidth <= maxWidthPx) low = mid else high = mid
                }
                low
            }
        }
        Text(
            text = text,
            style = style.copy(fontSize = fittedFontSizeSp.sp, lineHeight = TextUnit.Unspecified),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
