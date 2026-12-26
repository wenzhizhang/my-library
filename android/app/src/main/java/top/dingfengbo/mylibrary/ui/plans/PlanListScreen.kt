package top.dingfengbo.mylibrary.ui.plans

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.api.models.ReadingPlanSummary
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.theme.NumericTextStyle
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.common.AppBackButton
import top.dingfengbo.mylibrary.ui.common.AppTopBar
import top.dingfengbo.mylibrary.ui.common.BookListSkeleton
import top.dingfengbo.mylibrary.ui.common.DialogField
import top.dingfengbo.mylibrary.ui.common.EmptyState
import top.dingfengbo.mylibrary.ui.common.ErrorState
import top.dingfengbo.mylibrary.ui.common.GlassProgressBar
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.ui.common.ListRevealState
import top.dingfengbo.mylibrary.ui.common.ModelGrid
import top.dingfengbo.mylibrary.ui.common.ModelGridCard
import top.dingfengbo.mylibrary.ui.common.ModelRowCard
import top.dingfengbo.mylibrary.ui.common.ModelViewToggle
import top.dingfengbo.mylibrary.ui.common.SearchField
import top.dingfengbo.mylibrary.ui.common.TextFieldsDialog
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.listReveal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanListScreen(
    container: AppContainer,
    onOpenPlan: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlanListViewModel = viewModel {
        PlanListViewModel(container.readingPlanRepository, container.libraryEvents)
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
                title = { Text(stringResource(R.string.plans_title)) },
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
                createLabel = stringResource(R.string.plans_create),
                onCreate = { creating = true },
            )

            if (ui.error != null && ui.items.isNotEmpty()) {
                ErrorState(
                    message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
                    onRetry = viewModel::reload,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // The list is the only thing the gesture has to reach, so the refresh box wraps it and
            // nothing else — the empty state is a list item, so it stays pullable too.
            PullToRefreshBox(
                isRefreshing = ui.refreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                if (ui.items.isEmpty()) {
                    PlanListStatus(
                        ui = ui,
                        onRetry = viewModel::reload,
                        onCreate = { creating = true },
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                } else {
                    ModelGrid(
                        grid = ui.grid,
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(ui.items, key = { it.id ?: 0 }) { plan ->
                            val key = plan.id ?: 0
                            PlanCard(
                                plan = plan,
                                grid = ui.grid,
                                onClick = { plan.id?.let(onOpenPlan) },
                                modifier = Modifier
                                    .animateItem()
                                    .then(
                                        if (ui.grid) Modifier
                                        else Modifier.listReveal(key, reveal)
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
        TextFieldsDialog(
            titleRes = R.string.plans_create,
            fields = listOf(
                DialogField(R.string.attr_name),
                DialogField(R.string.attr_intro, multiline = true),
                DialogField(R.string.plans_start_date, date = true),
                DialogField(R.string.plans_end_date, date = true),
            ),
            onSave = { values ->
                container.readingPlanRepository.create(
                    name = values[0],
                    intro = values.getOrElse(1) { "" },
                    startDate = values.getOrElse(2) { "" },
                    endDate = values.getOrElse(3) { "" },
                ).map { }.onSuccess { container.libraryEvents.bump() }
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun PlanListStatus(
    ui: PlanListUiState,
    onRetry: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        // The failure comes first. A reset load that failed keeps the previous query's rows, and
        // without a retry here the list would look refreshed.
        ui.error != null -> ErrorState(
            message = errorMessage(ui.error) ?: stringResource(R.string.error_unknown),
            onRetry = onRetry,
            modifier = modifier,
        )

        ui.loading && ui.items.isEmpty() -> BookListSkeleton(modifier = modifier)

        ui.showEmpty -> EmptyState(
            icon = Icons.Default.DateRange,
            title = stringResource(R.string.catalog_empty),
            hint = stringResource(R.string.plans_empty_hint),
            actionLabel = stringResource(R.string.plans_create),
            onAction = onCreate,
            modifier = modifier,
        )
    }
}

@Composable
private fun PlanCard(
    plan: ReadingPlanSummary,
    grid: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percentText = plan.progress?.let { "${it.toPlainString()}%" }
    val fraction = plan.progress?.toFloat()?.div(100f)?.coerceIn(0f, 1f)
    val dates = listOfNotNull(plan.startDate?.take(10), plan.endDate?.take(10)).joinToString(" – ")
    val books = plan.totalBooks?.let { pluralStringResource(R.plurals.books_count, it, it) }
    val detail = listOfNotNull(
        if (grid) percentText else null,
        books,
        dates.takeIf { it.isNotBlank() },
    ).joinToString(" · ").takeIf { it.isNotEmpty() }
    val enabled = plan.id != null

    if (grid) {
        ModelGridCard(
            icon = Icons.Default.DateRange,
            title = plan.name.orEmpty(),
            detail = detail,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            extras = if (fraction != null) {
                {
                    Spacer(Modifier.height(Spacing.xs))
                    GlassProgressBar(progress = fraction, modifier = Modifier.fillMaxWidth())
                }
            } else {
                null
            },
        )
    } else {
        ModelRowCard(
            icon = Icons.Default.DateRange,
            title = plan.name.orEmpty(),
            detail = detail,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            extras = if (fraction != null && percentText != null) {
                {
                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassProgressBar(progress = fraction, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(Spacing.sm))
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.labelSmall.merge(NumericTextStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}
