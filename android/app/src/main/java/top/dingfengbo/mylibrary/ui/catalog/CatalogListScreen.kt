package top.dingfengbo.mylibrary.ui.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.model.CatalogEntity
import top.dingfengbo.mylibrary.data.model.EntityEdit
import top.dingfengbo.mylibrary.data.model.NamedRef
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.common.AppBackButton
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.BookListSkeleton
import top.dingfengbo.mylibrary.ui.common.EmptyState
import top.dingfengbo.mylibrary.ui.common.ErrorState
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.ui.common.ListRevealState
import top.dingfengbo.mylibrary.ui.common.ModelGrid
import top.dingfengbo.mylibrary.ui.common.ModelGridCard
import top.dingfengbo.mylibrary.ui.common.ModelRowCard
import top.dingfengbo.mylibrary.ui.common.ModelViewToggle
import top.dingfengbo.mylibrary.ui.common.SearchField
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.listReveal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogListScreen(
    container: AppContainer,
    entity: CatalogEntity,
    onOpenEntity: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogListViewModel = viewModel {
        CatalogListViewModel(container.catalogRepository, container.libraryEvents, entity)
    },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    var creating by remember { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val reveal = remember(ui.grid) { ListRevealState() }
    val leaveSearch = {
        searchActive = false
        viewModel.onQueryChange("")
    }

    BackHandler(enabled = searchActive) { leaveSearch() }

    LaunchedEffect(Unit) {
        container.libraryEvents.searchRequests.collect { searchActive = true }
    }

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { viewModel.onScrolledTo(it) }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        // The bottom bar owns the bottom inset for every list that shows it.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = { Text(stringResource(entity.titleRes)) },
                navigationIcon = {
                    AppBackButton(onClick = if (searchActive) leaveSearch else onBack)
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (searchActive) {
                SearchField(
                    query = ui.query,
                    onQueryChange = viewModel::onQueryChange,
                    hintRes = R.string.catalog_search_hint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                        .focusRequester(searchFocus),
                )
                LaunchedEffect(searchActive) { searchFocus.requestFocus() }
            }
            ModelViewToggle(
                grid = ui.grid,
                onToggle = viewModel::onToggleView,
                createLabel = stringResource(R.string.catalog_add),
                onCreate = { creating = true },
            )

            if (ui.error != null && ui.rows.isNotEmpty()) {
                ErrorState(
                    message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
                    onRetry = viewModel::reload,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // The pull indicator is the refresh state of a list that already has rows: a first page in
            // flight has nothing to pull on and shows the skeleton instead, so the two never overlap.
            PullToRefreshBox(
                isRefreshing = ui.loading && ui.rows.isNotEmpty(),
                onRefresh = viewModel::reload,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                if (ui.rows.isEmpty()) {
                    CatalogListStatus(
                        ui = ui,
                        entity = entity,
                        onRetry = viewModel::reload,
                        onClearQuery = { viewModel.onQueryChange("") },
                        onCreate = { creating = true },
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                } else {
                    ModelGrid(
                        grid = ui.grid,
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(ui.rows, key = { it.id }) { row ->
                            CatalogCard(
                                entity = entity,
                                row = row,
                                grid = ui.grid,
                                onClick = { onOpenEntity(row.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .then(
                                        if (ui.grid) Modifier
                                        else Modifier.listReveal(row.id, reveal)
                                    ),
                            )
                        }

                        if (ui.loadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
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

    if (creating) {
        CatalogEditDialog(
            entity = entity,
            // Same field set as editing: `*Creation` and `*Update` accept the same attributes.
            attributes = entity.editable,
            initial = EntityEdit(),
            loadChoices = container.catalogRepository::attributeChoices,
            onSave = { edit ->
                container.catalogRepository.create(entity, edit)
                    .map { }
                    .onSuccess { container.libraryEvents.bump() }
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun CatalogListStatus(
    ui: CatalogListUiState,
    entity: CatalogEntity,
    onRetry: () -> Unit,
    onClearQuery: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        ui.loading && ui.rows.isEmpty() -> BookListSkeleton(modifier = modifier)

        ui.error != null -> ErrorState(
            message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
            onRetry = onRetry,
            modifier = modifier,
        )

        ui.showEmpty -> if (ui.query.isNotBlank()) {
            // A filtered list that is empty is a different dead end from a catalog with nothing in
            // it: the way out is the query, not the create button.
            EmptyState(
                icon = Icons.Default.Search,
                title = stringResource(R.string.catalog_no_match),
                actionLabel = stringResource(R.string.common_clear),
                onAction = onClearQuery,
                modifier = modifier,
            )
        } else {
            EmptyState(
                icon = entity.markerIcon,
                title = stringResource(R.string.catalog_empty),
                actionLabel = stringResource(R.string.catalog_add),
                onAction = onCreate,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun CatalogCard(
    entity: CatalogEntity,
    row: NamedRef,
    grid: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (grid) {
        ModelGridCard(
            icon = entity.markerIcon,
            title = row.label,
            detail = row.detail,
            onClick = onClick,
            modifier = modifier,
            image = row.image,
        )
    } else {
        ModelRowCard(
            icon = entity.markerIcon,
            title = row.label,
            detail = row.detail,
            onClick = onClick,
            modifier = modifier,
            image = row.image,
        )
    }
}
