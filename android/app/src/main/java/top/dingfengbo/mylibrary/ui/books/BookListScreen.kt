package top.dingfengbo.mylibrary.ui.books

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.LibraryEvents.ListRequest
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.SearchField
import top.dingfengbo.mylibrary.api.models.BookCard
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.MediaUrls
import top.dingfengbo.mylibrary.data.model.CatalogEntity
import top.dingfengbo.mylibrary.data.model.BookScope
import top.dingfengbo.mylibrary.data.model.BookSort
import top.dingfengbo.mylibrary.data.model.BookSortOrder
import top.dingfengbo.mylibrary.theme.CardCornerRadius
import top.dingfengbo.mylibrary.theme.NumericTextStyle
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.common.BookListSkeleton
import top.dingfengbo.mylibrary.ui.common.EmptyState
import top.dingfengbo.mylibrary.ui.common.ErrorState
import top.dingfengbo.mylibrary.ui.common.GlassBottomSheet
import top.dingfengbo.mylibrary.ui.common.GlassFilterChip
import top.dingfengbo.mylibrary.ui.common.GlassSegmentedControl
import top.dingfengbo.mylibrary.ui.common.GlassSheetItem
import top.dingfengbo.mylibrary.ui.common.GlassIconButton
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.glassSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookListScreen(
    container: AppContainer,
    onOpenBook: (Int, CardMorphOrigin) -> Unit,
    onCreateBook: () -> Unit,
    onOpenCatalog: (CatalogEntity) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookListViewModel = viewModel {
        BookListViewModel(container.bookRepository, container.libraryEvents)
    },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    var catalogMenu by remember { mutableStateOf(false) }
    // Search is a mode the button below opens, not a fixture at the top of the list.
    var searchActive by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val density = LocalDensity.current
    val cardCornerPx = with(density) { CardCornerRadius.toPx() }
    val leaveSearch = {
        searchActive = false
        viewModel.onSearchTextChange("")
    }

    // The back gesture leaves search before it leaves the screen, which is where a reader expects it.
    BackHandler(enabled = searchActive) { leaveSearch() }

    // The bar's quick actions can ask for search from anywhere, so the ask arrives as a request: the
    // list is not composed at all while the reader is on another tab.
    LaunchedEffect(Unit) {
        container.libraryEvents.listRequest.collect { request ->
            when (request) {
                // Search means the whole library: only the All listing takes a query.
                ListRequest.Search -> {
                    if (ui.scope != BookScope.All) viewModel.onScopeChange(BookScope.All)
                    searchActive = true
                }

                is ListRequest.ShowScope -> {
                    searchActive = false
                    viewModel.onScopeChange(request.scope)
                }

                null -> return@collect
            }
            container.libraryEvents.consumeListRequest()
        }
    }

    // Prefetch the next page a screenful before the end. The view model decides whether more exist,
    // so this closure never needs to read a stale list size.
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last -> viewModel.onListScrolledTo(last) }
    }

    Scaffold(
        // The bar's own NavigationBar owns the bottom inset and this screen is one of its roots, so
        // taking the system insets here as well would pad the list a second time.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = { Text(stringResource(ui.scope.titleRes)) },
                navigationIcon = {
                    // Two ways back out of this bar: out of search, or out of one of the listings.
                    // The listings are switched from Mine now, so a listing the reader is standing in
                    // needs a way back to the whole library that is not the system back gesture.
                    when {
                        searchActive -> GlassIconButton(onClick = leaveSearch) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.common_back),
                            )
                        }

                        ui.scope != BookScope.All -> GlassIconButton(
                            onClick = { viewModel.onScopeChange(BookScope.All) },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.books_scope_all),
                            )
                        }
                    }
                },
                actions = {
                    GlassIconButton(onClick = { catalogMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = stringResource(R.string.catalog_menu),
                        )
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (searchActive && ui.supportsFilters) {
                SearchField(
                    query = ui.searchText,
                    onQueryChange = viewModel::onSearchTextChange,
                    hintRes = R.string.books_search_hint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .focusRequester(searchFocus),
                )
                LaunchedEffect(searchActive) { searchFocus.requestFocus() }
            }

            Spacer(Modifier.height(Spacing.sm))

            // The sort control takes the whole row. Sharing it with the two buttons below wrapped
            // "Added" and "Series" onto two lines on a 320dp screen.
            GlassSegmentedControl(
                options = BookSort.entries,
                selected = ui.query.sort,
                onSelect = viewModel::onSortChange,
                onReselect = viewModel::onSortChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
                label = { sort -> stringResource(sort.labelRes) },
                trailing = { sort ->
                    if (sort == ui.query.sort) {
                        val ascending = ui.query.order == BookSortOrder.Ascending
                        Icon(
                            imageVector = if (ascending) Icons.Default.KeyboardArrowUp
                            else Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(
                                if (ascending) R.string.books_sort_ascending
                                else R.string.books_sort_descending
                            ),
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = pluralStringResource(R.plurals.books_count, ui.totalBooks, ui.totalBooks),
                    // Tabular figures, so the count does not jitter as it changes.
                    style = MaterialTheme.typography.labelSmall + NumericTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(vertical = Spacing.xs),
                )
                // The list/grid switch belongs with the other "how am I looking at this" choices,
                // not in the bar of destinations.
                GlassFilterChip(selected = false, onClick = viewModel::onToggleView) {
                    Text(
                        text = stringResource(if (ui.grid) R.string.books_view_list else R.string.books_view_grid),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (ui.supportsFilters) {
                    GlassFilterChip(
                        selected = ui.query.hasFilters,
                        onClick = { viewModel.onFilterSheetOpenChange(true) },
                    ) {
                        Text(
                            text =
                                if (ui.query.hasFilters) {
                                    stringResource(R.string.books_filter_active, ui.query.filterCount)
                                } else {
                                    stringResource(R.string.books_filter)
                                },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            // A failure that arrives while rows are already on screen used to be one line of text at
            // the very end of the list, where nobody scrolls. It stands above them now.
            if (ui.error != null && ui.books.isNotEmpty()) {
                ErrorState(
                    message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
                    onRetry = viewModel::reload,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PullToRefreshBox(
                // The view model's own load drives the indicator: a refresh of rows already on
                // screen. The first page shows the skeleton instead — see ListStatus.
                isRefreshing = ui.loading && ui.books.isNotEmpty(),
                onRefresh = viewModel::reload,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                if (ui.books.isEmpty()) {
                    // Nothing to scroll yet: the skeleton, empty and error states sit outside the
                    // grid so they keep the screen's own gutter instead of the grid's.
                    // Scrollable here, where the state is the whole content area: on a short screen
                    // the state is taller than the space under the controls, and a state the reader
                    // cannot reach is not a state.
                    ListStatus(
                        ui = ui,
                        onRetry = viewModel::reload,
                        onCreateBook = onCreateBook,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = if (ui.grid) GridCells.Adaptive(minSize = 112.dp) else GridCells.Fixed(1),
                        state = gridState,
                        contentPadding = PaddingValues(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(ui.books, key = { it.id ?: 0 }) { book ->
                            val bounds = remember(book.id) { CardBounds() }
                            val open = {
                                val id = book.id
                                if (id != null) {
                                    onOpenBook(
                                        id,
                                        CardMorphOrigin(
                                            bookId = id,
                                            bounds = bounds.rect,
                                            cornerRadiusPx = cardCornerPx,
                                            card = book,
                                            layout =
                                                if (ui.grid) CardMorphLayout.Grid
                                                else CardMorphLayout.Row,
                                        ),
                                    )
                                }
                            }
                            val cardModifier = Modifier
                                .animateItem()
                                .onGloballyPositioned { bounds.rect = it.boundsInRoot() }
                            if (ui.grid) {
                                BookGridItem(book = book, onClick = open, modifier = cardModifier)
                            } else {
                                BookRowItem(book = book, onClick = open, modifier = cardModifier)
                            }
                        }

                        if (ui.loadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                // A load-more spinner stays inline and small: the rows above it are
                                // still the point of the screen.
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    GlassSpinner(Modifier.size(Spacing.xl), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (ui.filterSheetOpen) {
        BookFilterSheet(
            initial = ui.query,
            onApply = viewModel::onApplyFilters,
            onDismiss = { viewModel.onFilterSheetOpenChange(false) },
        )
    }

    if (catalogMenu) {
        GlassBottomSheet(onDismissRequest = { catalogMenu = false }) {
            Column(
                Modifier.fillMaxWidth().padding(top = Spacing.xs, bottom = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                GlassSheetItem(
                    label = stringResource(R.string.collections_title),
                    onClick = {
                        catalogMenu = false
                        onOpenCollections()
                    },
                )
                GlassSheetItem(
                    label = stringResource(R.string.plans_title),
                    onClick = {
                        catalogMenu = false
                        onOpenPlans()
                    },
                )
                CatalogEntity.entries.forEach { entity ->
                    GlassSheetItem(
                        label = stringResource(entity.titleRes),
                        onClick = {
                            catalogMenu = false
                            onOpenCatalog(entity)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ListStatus(
    ui: BookListUiState,
    onRetry: () -> Unit,
    onCreateBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        // The first page: a skeleton in the shape of the rows about to arrive, so nothing jumps.
        ui.loading && ui.books.isEmpty() -> BookListSkeleton(modifier)

        ui.error != null && ui.books.isEmpty() -> ErrorState(
            message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
            onRetry = onRetry,
            modifier = modifier,
        )

        ui.showEmpty -> {
            // Nothing is narrowing the list: the reader is looking at an empty shelf, so the hint
            // has to be about adding to it rather than about searching.
            val idle = ui.searchText.isBlank() && !ui.query.hasFilters
            EmptyState(
                icon = when {
                    !idle -> Icons.Default.Search
                    ui.scope == BookScope.Wishlist -> Icons.Default.Favorite
                    else -> Icons.AutoMirrored.Filled.List
                },
                title = stringResource(R.string.books_empty),
                hint = stringResource(if (idle) R.string.books_empty_hint_plain else R.string.books_empty_hint),
                actionLabel = if (idle && ui.scope == BookScope.All) stringResource(R.string.books_add_new) else null,
                onAction = if (idle && ui.scope == BookScope.All) onCreateBook else null,
                modifier = modifier,
            )
        }
    }
}

@Composable
internal fun BookRowItem(book: BookCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BookRowContent(
        book = book,
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape = MaterialTheme.shapes.large, tone = GlassTone.Regular, elevation = 10.dp)
            .clickable(onClick = onClick),
    )
}

@Composable
internal fun BookRowContent(book: BookCard, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book.thumbImage, Modifier.size(60.dp))
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            BookTitles(book)
        }
    }
}

@Composable
internal fun BookGridItem(book: BookCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BookGridContent(
        book = book,
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape = MaterialTheme.shapes.large, tone = GlassTone.Regular, elevation = 10.dp)
            .clickable(onClick = onClick),
    )
}

@Composable
internal fun BookGridContent(book: BookCard, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(Spacing.sm)) {
        BookCover(book.thumbImage, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(Spacing.sm))
        BookTitles(book, compact = true)
    }
}

internal class CardBounds {
    var rect: Rect = Rect.Zero
}

@Composable
internal fun BookTitles(book: BookCard, compact: Boolean = false) {
    Text(
        text = book.displayTitle(),
        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    val authors = book.authors.orEmpty().joinToString(", ")
    if (authors.isNotEmpty()) {
        Text(
            text = authors,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (!compact) {
        val meta = listOfNotNull(book.isbn, book.publisher?.name).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                // Tabular figures for the ISBN: a column of digits reads as a column only when the
                // figures line up.
                style = MaterialTheme.typography.labelSmall + NumericTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Chinese title when there is one, matching the web list. */
internal fun BookCard.displayTitle(): String =
    titleCn?.takeIf { it.isNotBlank() } ?: title.orEmpty()

/**
 * A cover, whole and on its own.
 *
 * These files are square canvases holding a cut-out cover: measured across the shared library, a
 * quarter to a half of every canvas is fully transparent. So the container is square, the image is
 * fitted inside it at its own proportions, and nothing is painted behind it - any fill here shows
 * up as a panel around every cut-out, and clipping to a corner shaves artwork that runs to the
 * canvas edge. [modifier] sizes the container; callers pass a square.
 */
@Composable
internal fun BookCover(path: String?, modifier: Modifier = Modifier) {
    val url = MediaUrls.image(path)
    if (url == null) {
        // A book with no cover still needs its column on screen, and unlike a cut-out this one is a
        // shape the app draws, so it gets the surface fill and the corner.
        Box(modifier.clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceVariant))
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    }
}

internal val BookScope.titleRes: Int
    get() = when (this) {
        BookScope.All -> R.string.books_scope_all
        BookScope.Wishlist -> R.string.books_scope_wishlist
        BookScope.Archived -> R.string.books_scope_archived
    }

internal val BookSort.labelRes: Int
    get() = when (this) {
        BookSort.Title -> R.string.books_sort_title
        BookSort.CreatedAt -> R.string.books_sort_created
        BookSort.Series -> R.string.books_sort_series
    }
