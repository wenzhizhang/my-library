package top.dingfengbo.mylibrary

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.LibraryEvents.ListRequest
import top.dingfengbo.mylibrary.data.auth.Session
import top.dingfengbo.mylibrary.data.auth.SessionState
import top.dingfengbo.mylibrary.data.model.AssistantPageContext
import top.dingfengbo.mylibrary.data.model.CatalogEntity
import top.dingfengbo.mylibrary.data.model.assistantContextKind
import top.dingfengbo.mylibrary.theme.BottomBarBottomGap
import top.dingfengbo.mylibrary.theme.BottomBarHeight
import top.dingfengbo.mylibrary.theme.RaisedElevation
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette
import top.dingfengbo.mylibrary.ui.assistant.AssistantOverlay
import top.dingfengbo.mylibrary.ui.assistant.AssistantPanelState
import top.dingfengbo.mylibrary.ui.common.GlassLoadingOrb
import top.dingfengbo.mylibrary.ui.common.GlassMenuDialog
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.LiquidDiscBackdrop
import top.dingfengbo.mylibrary.ui.common.LiquidRingBackdrop
import top.dingfengbo.mylibrary.ui.common.LiquidFlowBackdrop
import top.dingfengbo.mylibrary.ui.common.LiquidFlowHandle
import top.dingfengbo.mylibrary.ui.common.liquidFlowAccent
import top.dingfengbo.mylibrary.ui.common.liquidSmooth
import top.dingfengbo.mylibrary.ui.common.rememberLiquidFlow
import top.dingfengbo.mylibrary.ui.common.glassSurface
import top.dingfengbo.mylibrary.ui.common.liquidGlassSurface
import top.dingfengbo.mylibrary.ui.auth.AuthSheetOverlay
import top.dingfengbo.mylibrary.ui.books.BookDetailScreen
import top.dingfengbo.mylibrary.ui.books.BookFormScreen
import top.dingfengbo.mylibrary.ui.books.BookListScreen
import top.dingfengbo.mylibrary.ui.books.CardMorphContainer
import top.dingfengbo.mylibrary.ui.books.CardMorphOrigin
import top.dingfengbo.mylibrary.ui.books.CardMorphMillis
import top.dingfengbo.mylibrary.ui.books.CardMorphPhase
import top.dingfengbo.mylibrary.ui.books.CardMorphState
import top.dingfengbo.mylibrary.ui.books.IsbnBatchScanScreen
import top.dingfengbo.mylibrary.ui.books.IsbnScanScreen
import top.dingfengbo.mylibrary.ui.catalog.CatalogDetailScreen
import top.dingfengbo.mylibrary.ui.catalog.CatalogListScreen
import top.dingfengbo.mylibrary.ui.collections.CollectionDetailScreen
import top.dingfengbo.mylibrary.ui.collections.CollectionListScreen
import top.dingfengbo.mylibrary.ui.plans.PlanDetailScreen
import top.dingfengbo.mylibrary.ui.export.ExportScreen
import top.dingfengbo.mylibrary.ui.home.HomeScreen
import top.dingfengbo.mylibrary.ui.plans.PlanListScreen
import top.dingfengbo.mylibrary.ui.stats.StatsScreen
import top.dingfengbo.mylibrary.ui.settings.SettingsScreen

/**
 * Top-level gate: the whole app follows [SessionState].
 *
 * Signed out — including "the token expired while you were using it" — still lands on the welcome
 * page, which offers a sign-in button that slides the auth form up from the bottom. The books shell
 * stays behind the session because this backend answers reads with the shared demo.db when no valid
 * token is sent.
 */
@Composable
fun AppNavigation(container: AppContainer, backgroundUrl: String? = null) {
    val sessionState by container.sessionManager.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // The entries' ViewModelStores live in a ViewModel, so a configuration change keeps the screens'
    // state. They must not outlive the session: this empties them as soon as the signed-in branch is
    // left, which is how every ending arrives — sign-out, token expiry, a rejected token.
    val entryStores = viewModel { NavEntryStores() }
    val assistantStore = viewModel { AssistantSessionStore() }
    val signedIn = sessionState is SessionState.LoggedIn
    DisposableEffect(signedIn) {
        if (!signedIn) {
            entryStores.viewModelStore.clear()
            assistantStore.viewModelStore.clear()
        }
        onDispose { }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        scope.launch {
            container.sessionManager.restore()
            container.authRepository.verifySession()
        }
    }

    // A transparent background (the active picture) matches no ColorScheme slot, so Material3 cannot
    // pick the matching on-colour and page-level text falls back to LocalContentColor's black default
    // — unreadable over a dark blurred photo. Name it here: Surface publishes it to everything that
    // does not set its own colour; cards, bars and text fields already do.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        when (val state = sessionState) {
            SessionState.Unknown ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GlassLoadingOrb() }

            is SessionState.LoggedOut ->
                LoggedOutHome(container = container, expired = state.expired)

            is SessionState.LoggedIn ->
                MainNavigation(container, state.session, entryStores, assistantStore, backgroundUrl)
        }
    }
}

@Composable
private fun LoggedOutHome(container: AppContainer, expired: Boolean) {
    var showAuth by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            session = null,
            onLogin = { showAuth = true },
            modifier = Modifier.fillMaxSize(),
        )
        AuthSheetOverlay(
            visible = showAuth,
            repository = container.authRepository,
            expired = expired,
            onDismiss = { showAuth = false },
        )
    }
}

@Composable
private fun MainNavigation(
    container: AppContainer,
    session: Session,
    entryStores: NavEntryStores,
    assistantStore: AssistantSessionStore,
    backgroundUrl: String?,
) {
    val backStack = rememberNavBackStack(Home)
    val current = backStack.lastOrNull()
    val selectedRoot = rootKeyFor(current)
    val morph = remember { CardMorphState() }
    var booksMenuOpen by remember { mutableStateOf(false) }
    var menuFadeTarget by remember { mutableStateOf<String?>(null) }
    var assistantPanel by rememberSaveable { mutableStateOf(AssistantPanelState.Hidden) }
    var assistantClosing by remember { mutableStateOf(false) }
    val assistantFade = remember { Animatable(1f) }
    LaunchedEffect(assistantClosing) {
        if (!assistantClosing) {
            assistantFade.snapTo(1f)
            return@LaunchedEffect
        }
        assistantFade.animateTo(
            targetValue = 0f,
            animationSpec = tween(AssistantCloseFadeMillis, easing = FastOutSlowInEasing),
        )
        if (assistantClosing) {
            assistantPanel = AssistantPanelState.Hidden
            assistantStore.viewModelStore.clear()
            assistantClosing = false
            assistantFade.snapTo(1f)
        }
    }
    val assistantPageContext: AssistantPageContext? =
        when (val key = current) {
            is BookDetail -> AssistantPageContext("book", key.bookId)
            is CatalogDetail ->
                key.entity.assistantContextKind()?.let { AssistantPageContext(it, key.entityId) }
            else -> null
        }
    val openAssistant: () -> Unit = {
        assistantClosing = false
        assistantPanel = AssistantPanelState.Expanded
    }
    val closeAssistant: () -> Unit = { assistantClosing = true }
    val booksMenuTargets = remember {
        buildList<NavKey> {
            add(CollectionList)
            add(PlanList)
            CatalogEntity.entries.forEach { add(CatalogList(it)) }
        }
    }
    LaunchedEffect(current, menuFadeTarget) {
        val target = menuFadeTarget ?: return@LaunchedEffect
        if (current?.toString() != target) return@LaunchedEffect
        delay(MenuPageMillis + 120L)
        if (menuFadeTarget == target) menuFadeTarget = null
    }
    // The bar stays for the roots and for every model list opened from them, including the model
    // pages behind the Books long-press menu.
    val showBottomBar = BottomDestinations.any { it.key == selectedRoot } && !morph.isAnimating
    val switchRoot: (NavKey) -> Unit = { key ->
        // The bar's entries are roots: drop what the library pushed before pushing the choice, so
        // hopping between tabs cannot grow a stack.
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (key != Home) backStack.add(key)
    }
    // Switching tabs sends a drop of the selected glass across the bar; the page only starts its
    // own transition once the drop reaches the midpoint, so the two motions read as one gesture.
    val tabFlow = rememberLiquidFlow<NavKey>(
        durationMillis = TabFlowMillis,
        current = selectedRoot,
        onCommit = switchRoot,
    )
    val selectTab: (NavKey) -> Unit = { key ->
        if (key == selectedRoot) {
            // A model page inherits the Books tab; tapping it again returns to the book list root.
            if (current != key) switchRoot(key)
        } else if (tabFlow.flow?.to != key) {
            tabFlow.start(from = selectedRoot ?: key, to = key)
        }
    }
    val leaveDetail: () -> Unit = leave@{
        if (morph.phase == CardMorphPhase.Leaving) return@leave
        val top = backStack.lastOrNull()
        val origin = morph.origin
        if (top is BookDetail && origin?.bookId == top.bookId) morph.requestLeave()
        backStack.removeLastOrNull()
    }
    val openFromCard: (Int, CardMorphOrigin) -> Unit = { bookId, origin ->
        if (!morph.isAnimating) {
            morph.begin(origin)
            backStack.add(BookDetail(bookId))
        }
    }
    val openFromBooksMenu: (NavKey) -> Unit = { target ->
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (backStack.lastOrNull() != BookList) backStack.add(BookList)
        backStack.add(target)
    }

    val layoutDirection = LocalLayoutDirection.current
    Scaffold(
        containerColor = Color.Transparent,
        // The bars below handle the system insets themselves: AppTopBar pads for the status bar and
        // the floating bottom capsule pads for the gesture bar. Leaving this scaffold's default insets
        // on would apply the status bar a second time.
        contentWindowInsets = WindowInsets(0),
        // The bar is for the three places you can live in. Everything else is a task pushed on top
        // of one of them, and those keep their own Back instead of offering a lateral escape.
        bottomBar = {
            if (showBottomBar) {
                LibraryBottomBar(
                    selectedRoot = selectedRoot,
                    flow = tabFlow,
                    onSelectTab = selectTab,
                    onScan = {
                        backStack.add(IsbnBatchScan)
                    },
                    onSearch = {
                        when (current) {
                            // A model list searches itself instead of jumping back to the books.
                            is CatalogList, is CollectionList, is PlanList ->
                                container.libraryEvents.requestSearch()
                            else -> {
                                // Search lives in the book list. If the reader is elsewhere, bring
                                // that entry up first so it is composed when the request lands.
                                if (backStack.lastOrNull() != BookList) {
                                    while (backStack.size > 1) backStack.removeLastOrNull()
                                    backStack.add(BookList)
                                }
                                container.libraryEvents.requestList(ListRequest.Search)
                            }
                        }
                    },
                    onAssistant = openAssistant,
                    onBooksLongClick = { booksMenuOpen = true },
                )
            }
        },
    ) { innerPadding ->
        val bottomContentPadding =
            (innerPadding.calculateBottomPadding() -
                    if (showBottomBar) QuickActionOverhang else 0.dp)
                .coerceAtLeast(0.dp)
        Box(Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = { leaveDetail() },
                // Navigation3 renders entries with no motion at all, which reads as a cut between
                // screens. These specs are the whole motion budget: a short fade with a slight drift,
                // except for the card-to-page morph, which keeps both scenes still so the detail
                // container itself is the only thing moving.
                transitionSpec = {
                    // Navigation 3 scenes expose the entry's contentKey (defaulting to the route's
                    // toString()) as their key, not the NavKey instance itself.
                    val origin = morph.origin
                    val fromTab = rootTabIndex(initialState.key)
                    val toTab = rootTabIndex(targetState.key)
                    val fadeTarget = menuFadeTarget
                    if (fadeTarget != null && targetState.key == fadeTarget) {
                        menuFanMotion()
                    } else if (origin != null && targetState.key == BookDetail(origin.bookId).toString()) {
                        cardMorphMotion()
                    } else if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
                        tabMotion(towardRight = toTab > fromTab)
                    } else {
                        forwardMotion()
                    }
                },
                popTransitionSpec = {
                    val origin = morph.origin
                    val fromTab = rootTabIndex(initialState.key)
                    val toTab = rootTabIndex(targetState.key)
                    val fadeTarget = menuFadeTarget
                    if (fadeTarget != null && targetState.key == fadeTarget) {
                        menuFanMotion()
                    } else if (origin != null && initialState.key == BookDetail(origin.bookId).toString()) {
                        cardMorphMotion()
                    } else if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
                        tabMotion(towardRight = toTab > fromTab)
                    } else {
                        backMotion()
                    }
                },
                // Without these decorators every entry shares the activity's ViewModelStore, so a screen's
                // viewModel { } would hand back the instance created for a *different* entry — opening
                // "add book" after viewing a book reused the edit screen's state (wrong title, prefilled
                // fields, and save would have overwritten the book that was open before).
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        // Fills `entryStores`, which the session's end empties — see NavEntryStores.
                        rememberViewModelStoreNavEntryDecorator(entryStores),
                    ),
                modifier = Modifier.padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = bottomContentPadding,
                ),
                entryProvider =
                    entryProvider {
                        entry<Home> {
                            HomeScreen(session = session)
                        }
                        entry<BookList> {
                            BookListScreen(
                                container = container,
                                onOpenBook = openFromCard,
                                onCreateBook = { backStack.add(BookForm()) },
                            )
                        }
                        entry<BookDetail> { key ->
                            val origin = morph.originFor(key.bookId)
                            val detail: @Composable () -> Unit = {
                                BookDetailScreen(
                                    container = container,
                                    bookId = key.bookId,
                                    onBack = leaveDetail,
                                    onEdit = { bookId -> backStack.add(BookForm(bookId)) },
                                    onOpenBook = openFromCard,
                                    onOpenEntity = { entity, entityId ->
                                        backStack.add(CatalogDetail(entity, entityId))
                                    },
                                    onAskAssistant = { _ -> openAssistant() },
                                )
                            }
                            if (origin != null && morph.phase != CardMorphPhase.None) {
                                CardMorphContainer(
                                    origin = origin,
                                    phase = morph.phase,
                                    backgroundUrl = backgroundUrl,
                                    onExpanded = morph::markOpen,
                                    onCollapsed = { morph.finishLeave(origin) },
                                ) {
                                    detail()
                                }
                            } else {
                                detail()
                            }
                        }
                        entry<BookForm> { key ->
                            BookFormScreen(
                                container = container,
                                bookId = key.bookId,
                                onOpenScanner = { backStack.add(IsbnScan) },
                                onFinished = { backStack.removeLastOrNull() },
                                onBack = { backStack.removeLastOrNull() },
                            )
                        }
                        entry<IsbnScan> {
                            IsbnScanScreen(
                                onScanned = { code ->
                                    // The form stays alive and picks the code up from the hand-off.
                                    container.scanHandoff.publish(code)
                                    backStack.removeLastOrNull()
                                },
                                onBack = { backStack.removeLastOrNull() },
                            )
                        }
                        entry<IsbnBatchScan> {
                            IsbnBatchScanScreen(
                                container = container,
                                onManualEntry = { backStack.add(BookForm()) },
                                onBack = { backStack.removeLastOrNull() },
                            )
                        }
                        entry<CatalogList> { key ->
                            FanSlideIn(enabled = menuFadeTarget == key.toString()) {
                                CatalogListScreen(
                                    container = container,
                                    entity = key.entity,
                                    onOpenEntity = { entityId -> backStack.add(CatalogDetail(key.entity, entityId)) },
                                    onBack = { backStack.removeLastOrNull() },
                                )
                            }
                        }
                        entry<CatalogDetail> { key ->
                            CatalogDetailScreen(
                                container = container,
                                entity = key.entity,
                                entityId = key.entityId,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenBook = openFromCard,
                                onAskAssistant = { _ -> openAssistant() },
                            )
                        }
                        entry<CollectionList> { key ->
                            FanSlideIn(enabled = menuFadeTarget == key.toString()) {
                                CollectionListScreen(
                                    container = container,
                                    onOpenCollection = { id -> backStack.add(CollectionDetail(id)) },
                                    onBack = { backStack.removeLastOrNull() },
                                )
                            }
                        }
                        entry<CollectionDetail> { key ->
                            CollectionDetailScreen(
                                container = container,
                                collectionId = key.collectionId,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenBook = openFromCard,
                            )
                        }
                        entry<PlanList> { key ->
                            FanSlideIn(enabled = menuFadeTarget == key.toString()) {
                                PlanListScreen(
                                    container = container,
                                    onOpenPlan = { id -> backStack.add(PlanDetail(id)) },
                                    onBack = { backStack.removeLastOrNull() },
                                )
                            }
                        }
                        entry<PlanDetail> { key ->
                            PlanDetailScreen(
                                container = container,
                                planId = key.planId,
                                onBack = { backStack.removeLastOrNull() },
                                onOpenBook = openFromCard,
                            )
                        }
                        entry<Stats> {
                            StatsScreen(container = container, onBack = { backStack.removeLastOrNull() })
                        }
                        entry<Export> {
                            ExportScreen(container = container, onBack = { backStack.removeLastOrNull() })
                        }
                        entry<Settings> {
                            SettingsScreen(
                                container = container,
                                session = session,
                                serverUrl = BuildConfig.BASE_URL,
                                onSignOut = { container.sessionManager.signOut() },
                                onOpenStats = { backStack.add(Stats) },
                                onShowScope = { scope ->
                                    // A listing is the book list showing one shelf, so go there and ask it.
                                    while (backStack.size > 1) backStack.removeLastOrNull()
                                    if (backStack.lastOrNull() != BookList) backStack.add(BookList)
                                    container.libraryEvents.requestList(ListRequest.ShowScope(scope))
                                },
                                onOpenExport = { backStack.add(Export) },
                            )
                        }
                    },
            )
            if (assistantPanel != AssistantPanelState.Hidden) {
                val density = LocalDensity.current
                val imeVisible = WindowInsets.ime.getBottom(density) > 0
                CompositionLocalProvider(LocalViewModelStoreOwner provides assistantStore) {
                    AssistantOverlay(
                        container = container,
                        pageContext = assistantPageContext,
                        state = assistantPanel,
                        onExpand = openAssistant,
                        onCollapse = { assistantPanel = AssistantPanelState.Collapsed },
                        onClose = closeAssistant,
                        onOpenBook = { bookId ->
                            assistantPanel = AssistantPanelState.Collapsed
                            backStack.add(BookDetail(bookId))
                        },
                        onManualEntry = { isbn ->
                            closeAssistant()
                            if (isbn.isNotBlank()) container.scanHandoff.publish(isbn)
                            backStack.add(BookForm())
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = assistantFade.value }
                            .padding(bottom = if (imeVisible) 0.dp else bottomContentPadding)
                            .then(
                                if (!imeVisible && !showBottomBar) Modifier.navigationBarsPadding()
                                else Modifier
                            )
                            .imePadding(),
                    )
                }
            }
        }
    }

    if (booksMenuOpen) {
        val labels =
            listOf(
                stringResource(R.string.collections_title),
                stringResource(R.string.plans_title),
            ) + CatalogEntity.entries.map { stringResource(it.titleRes) }
        GlassMenuDialog(
            labels = labels,
            onDismissRequest = { booksMenuOpen = false },
            onSelect = { index ->
                val target = booksMenuTargets[index]
                menuFadeTarget = target.toString()
                openFromBooksMenu(target)
            },
        )
    }
}

/** One entry of the bottom bar: a place to live, its glyph, and the label it has always had. */
private data class BottomDestination(val key: NavKey, val icon: ImageVector, val labelRes: Int)

private val BottomDestinations =
    listOf(
        BottomDestination(Home, Icons.Default.Home, R.string.home_title),
        BottomDestination(BookList, Icons.AutoMirrored.Filled.List, R.string.books_title),
        // Settings holds the account, statistics, export and sign-out, so the bar calls it Mine.
        BottomDestination(Settings, Icons.Default.Person, R.string.mine_title),
    )

private const val TabFlowMillis = 384

/** Headroom above the bar's glass capsule for the top quick-action droplet to expand into. */
private val QuickActionOverhang = 64.dp

/** Extra clearance under the bar while the full ring is open, keeping it above the system nav bar. */
private val QuickActionLift = 22.dp

@Composable
private fun LibraryBottomBar(
    selectedRoot: NavKey?,
    flow: LiquidFlowHandle<NavKey>,
    onSelectTab: (NavKey) -> Unit,
    onScan: () -> Unit,
    onSearch: () -> Unit,
    onAssistant: () -> Unit,
    onBooksLongClick: () -> Unit,
) {
    val palette = glassPalette()
    val shape = CircleShape
    // Collapsing is tied to the tab: stepping away from a bar and coming back should start closed.
    var expanded by remember(selectedRoot) { mutableStateOf(false) }
    val transition = updateTransition(targetState = expanded, label = "quick actions")
    val progress by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = 0.55f, stiffness = 90f)
            } else {
                spring(dampingRatio = 0.55f, stiffness = 120f)
            }
        },
        label = "quick actions expansion",
    ) { open -> if (open) 1f else 0f }
    val settle = progress.coerceIn(0f, 1f)
    // The plus only takes on the accent while its quick actions are open; closed it is clear glass.
    val highlight = liquidSmooth(0.04f, 0.6f, settle)
    val plusContentColor = lerp(MaterialTheme.colorScheme.onSurface, palette.onAccent, highlight)

    val activeFlow = flow.flow
    val flowValue = flow.progress
    val flowing = flow.flowing
    val compact = LocalConfiguration.current.screenWidthDp < 360
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (compact) 6.dp else 12.dp)
            .padding(top = QuickActionOverhang + BottomBarBottomGap, bottom = BottomBarBottomGap + QuickActionLift * settle),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(BottomBarHeight),
        ) {
            val barInset = if (compact) 4.dp else 8.dp
            val contentWidth = maxWidth - barInset * 2
            val tabWidth = 48.dp
            val plusWidth = 52.dp
            // Closed, the four icons share the bar evenly: every gap and both outer margins match.
            val gap = (contentWidth - tabWidth * 3 - plusWidth) / 5
            val homeCenter = gap + tabWidth / 2
            val booksCenter = homeCenter + tabWidth / 2 + gap + tabWidth / 2
            val plusCenter = booksCenter + tabWidth / 2 + gap + plusWidth / 2
            val mineCenter = plusCenter + plusWidth / 2 + gap + tabWidth / 2
            val closedCenters = listOf(homeCenter, booksCenter, mineCenter)
            // Open, the tabs move to the bar edges and the plus shifts to sit exactly halfway
            // between Books and Mine, so both sides get the same breathing room around the ring.
            val outerMargin = 4.dp
            val tabGap = 6.dp
            val innerGap = 3.dp
            val outerGap = 3.dp
            val ringToTabGap = 3.dp
            val ringClearance = outerGap + ringToTabGap
            val homeOpenCenter = outerMargin + tabWidth / 2
            val booksOpenCenter = homeOpenCenter + tabWidth + tabGap
            val mineOpenCenter = contentWidth - outerMargin - tabWidth / 2
            val ringCenterOpen = (booksOpenCenter + mineOpenCenter) / 2
            val ringInnerFinal = 22.dp + innerGap
            // Leaves room for the 30dp action buttons inside the band with a little padding.
            val ringDesiredOuter = ringInnerFinal + 38.dp
            val ringRoomLeft =
                ringCenterOpen - (booksOpenCenter + tabWidth / 2) - ringClearance
            val ringRoomRight =
                (mineOpenCenter - tabWidth / 2) - ringCenterOpen - ringClearance
            val ringOuterTarget =
                minOf(ringDesiredOuter, ringRoomLeft, ringRoomRight)
                    .coerceAtLeast(ringInnerFinal + 24.dp)
            val openCenters = listOf(homeOpenCenter, booksOpenCenter, mineOpenCenter)
            val tabCenters = closedCenters.indices.map { index ->
                val closed = closedCenters[index].value
                val open = openCenters[index].value
                (closed + (open - closed) * settle).dp
            }
            val tabXs = tabCenters.map { it - tabWidth / 2 }
            val plusX = plusCenter + (ringCenterOpen - plusCenter) * settle
            val plusRadius = 26.dp + (22.dp - 26.dp) * liquidSmooth(0.05f, 0.7f, settle)
            val plusIconScale = plusRadius.value / 26f
            val plusRotation = progress.coerceIn(0f, 1.05f) * 45f
            val ringInner = plusRadius + innerGap
            val ringReveal = liquidSmooth(0.1f, 0.72f, settle)
            val ringOuter =
                ringInner + (ringOuterTarget - ringInner).coerceAtLeast(0.dp) * ringReveal
            val ringMid = (ringInner + ringOuter) / 2
            val holeReveal = liquidSmooth(0f, 0.35f, settle)
            val cutoutRadius = (ringOuterTarget + outerGap) * holeReveal
            val cutoutCenterX = plusX + barInset
            val ringThickness = (ringOuterTarget - ringInnerFinal).coerceAtLeast(0.dp)
            val sideSize = minOf(30.dp, (ringThickness - 4.dp).coerceAtLeast(22.dp))
            val actionTravel = progress.coerceIn(0f, 1.08f)
            val actionOffset = ringMid * actionTravel
            val sideIconProgress = liquidSmooth(0.02f, 0.24f, settle)
            val sideIconScale = 0.35f + 0.65f * actionTravel
            val clusterHalf = 92.dp
            val clusterHeight = 176.dp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        if (cutoutRadius > 0.01.dp) {
                            val cx = cutoutCenterX.toPx()
                            val cy = size.height / 2f
                            val radius = cutoutRadius.toPx()
                            val hole =
                                Path().apply {
                                    addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                                }
                            clipPath(hole, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    },
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .glassSurface(shape = shape, tone = GlassTone.Field, elevation = RaisedElevation),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = barInset, vertical = 8.dp),
            ) {
                BottomDestinations.forEachIndexed { index, destination ->
                    TabDisc(
                        accent = !flowing && selectedRoot == destination.key,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = tabXs[index]),
                    )
                }
                if (activeFlow != null) {
                    val centerByKey = BottomDestinations.indices.associate { index ->
                        BottomDestinations[index].key to tabCenters[index]
                    }
                    val fromCenter = centerByKey[activeFlow.from]
                    val toCenter = centerByKey[activeFlow.to]
                    if (fromCenter != null && toCenter != null) {
                        LiquidFlowBackdrop(
                            fromX = fromCenter - contentWidth / 2,
                            toX = toCenter - contentWidth / 2,
                            progress = flowValue,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                BottomDestinations.forEachIndexed { index, destination ->
                    TabButton(
                        selected = selectedRoot == destination.key,
                        accent = liquidFlowAccent(destination.key, selectedRoot, activeFlow, flowValue),
                        icon = destination.icon,
                        label = stringResource(destination.labelRes),
                        onClick = {
                            if (expanded) expanded = false
                            onSelectTab(destination.key)
                        },
                        onLongClick = if (destination.key == BookList) {
                            {
                                if (expanded) expanded = false
                                onBooksLongClick()
                            }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = tabXs[index]),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = plusX - clusterHalf)
                        .width(clusterHalf * 2)
                        .height(clusterHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    LiquidRingBackdrop(
                        innerRadius = ringInner,
                        outerRadius = ringOuter,
                        modifier = Modifier.matchParentSize(),
                    )
                    LiquidDiscBackdrop(
                        radius = plusRadius,
                        modifier = Modifier.matchParentSize(),
                        accent = highlight,
                    )
                    if (sideIconProgress > 0.01f) {
                        CenterSideAction(
                            label = stringResource(R.string.scan_title),
                            diameter = sideSize,
                            enabled = expanded,
                            onClick = {
                                expanded = false
                                onScan()
                            },
                            modifier = Modifier
                                .offset(x = -actionOffset)
                                .graphicsLayer {
                                    alpha = sideIconProgress
                                    scaleX = sideIconScale
                                    scaleY = sideIconScale
                                },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qr_scan),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        CenterSideAction(
                            label = stringResource(R.string.common_search),
                            diameter = sideSize,
                            enabled = expanded,
                            onClick = {
                                expanded = false
                                onSearch()
                            },
                            modifier = Modifier
                                .offset(x = actionOffset)
                                .graphicsLayer {
                                    alpha = sideIconProgress
                                    scaleX = sideIconScale
                                    scaleY = sideIconScale
                                },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        CenterSideAction(
                            label = stringResource(R.string.assistant_open),
                            diameter = sideSize,
                            enabled = expanded,
                            onClick = {
                                expanded = false
                                onAssistant()
                            },
                            modifier = Modifier
                                .offset(y = -actionOffset)
                                .graphicsLayer {
                                    alpha = sideIconProgress
                                    scaleX = sideIconScale
                                    scaleY = sideIconScale
                                },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_assistant),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { expanded = !expanded },
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides plusContentColor) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(
                                    if (expanded) R.string.common_close
                                    else R.string.common_quick_actions
                                ),
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = plusIconScale
                                        scaleY = plusIconScale
                                        rotationZ = plusRotation
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One of the actions sitting on the ring: clear glass until pressed, then accented. */
@Composable
private fun CenterSideAction(
    label: String,
    diameter: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val palette = glassPalette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(120),
        label = "ring action highlight",
    )
    Box(
        modifier = modifier
            .size(diameter)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        LiquidDiscBackdrop(
            radius = diameter / 2,
            modifier = Modifier.matchParentSize(),
            accent = highlight,
        )
        CompositionLocalProvider(
            LocalContentColor provides
                lerp(MaterialTheme.colorScheme.onSurface, palette.onAccent, highlight),
        ) {
            icon()
        }
    }
}

@Composable
private fun TabDisc(accent: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(48.dp)
            .liquidGlassSurface(
                shape = CircleShape,
                accent = accent,
                elevation = if (accent) 12.dp else 8.dp,
            ),
    )
}

@Composable
private fun TabButton(
    selected: Boolean,
    accent: Float,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val palette = glassPalette()
    val idleColor = MaterialTheme.colorScheme.onSurface
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .combinedClickable(
                role = Role.Tab,
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.catalog_menu) else null,
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                },
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides
                lerp(idleColor, palette.onAccent, accent.coerceIn(0f, 1f))
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

private fun rootTabIndex(key: Any?): Int =
    BottomDestinations.indexOfFirst { it.key.toString() == key }

/** The tab a route belongs to: model lists opened from Books keep the Books tab active. */
private fun rootKeyFor(key: NavKey?): NavKey? =
    when (key) {
        is CatalogList, is CollectionList, is PlanList -> BookList
        else -> key
    }

// 520ms of decelerating travel: the new screen crosses the whole width so the reader can see where
// it came from, and the old one steps aside by a quarter instead of being yanked off the edge. The
// fade is shorter than the slide on purpose - a fade as slow as the travel leaves both screens
// ghosting over each other, which is the opposite of smooth.
private const val ScreenMotionMillis = 520
private const val FadeMotionMillis = 340
private const val MenuPageMillis = 880
private const val MenuFadeMillis = 320
private const val AssistantCloseFadeMillis = 750

private val screenSlide = tween<IntOffset>(ScreenMotionMillis, easing = FastOutSlowInEasing)

private val screenStepAside = tween<IntOffset>(ScreenMotionMillis, easing = FastOutSlowInEasing)

private val screenFade = tween<Float>(FadeMotionMillis)

// Model pages open like a fan blade: the new page swings in from the bottom-end pivot while the
// old one folds back toward the same corner.
private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.menuFanMotion(): ContentTransform =
    fadeIn(tween(MenuFadeMillis, easing = FastOutSlowInEasing)) togetherWith
        (fadeOut(tween(MenuFadeMillis, easing = FastOutSlowInEasing)) +
            scaleOut(
                animationSpec = tween(MenuFadeMillis, easing = FastOutSlowInEasing),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 1f),
            ))

/** Slides a freshly opened model page in along a short arc around its bottom-end corner. */
@Composable
private fun FanSlideIn(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enabled) {
            progress.animateTo(1f, tween(MenuPageMillis, easing = FastOutSlowInEasing))
        }
    }
    Box(modifier.fillMaxSize().clipToBounds()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val remaining = 1f - progress.value
                    transformOrigin = TransformOrigin(1f, 1f)
                    rotationZ = remaining * 12f
                    translationX = remaining * size.width * 0.18f
                    translationY = remaining * size.height * 0.05f
                    val scale = 0.94f + 0.06f * progress.value
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            content()
        }
    }
}

// The morph moves its own container; the scenes themselves stay put for exactly as long as the
// container animation, so both the grid and the detail stay composed underneath and around it.
// A zero-distance slide is treated as no animation and drops the outgoing scene immediately, so
// the scenes hold with practically invisible alpha deltas instead.
private val morphHold = tween<Float>(CardMorphMillis, easing = FastOutSlowInEasing)

private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.cardMorphMotion(): ContentTransform =
    fadeIn(morphHold, initialAlpha = 0.999f) togetherWith fadeOut(morphHold, targetAlpha = 0.999f)

/**
 * Forward motion: the new screen slides in from the right edge across the whole width, and the old
 * one steps a quarter of the way left behind it. That quarter is what makes the pair read as one
 * gesture with a direction rather than as two screens swapping.
 */
private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.forwardMotion(): ContentTransform =
    if (targetState.key is IsbnScan || targetState.key is IsbnBatchScan) {
        // The scanner is a task you finish, not a place you go: it rises from the bottom edge
        // instead of pushing the form sideways.
        (slideInVertically(screenSlide) { it } + fadeIn(screenFade)) togetherWith fadeOut(screenFade)
    } else {
        (slideInHorizontally(screenSlide) { it } + fadeIn(screenFade)) togetherWith
            (slideOutHorizontally(screenStepAside) { -it / 4 } + fadeOut(screenFade))
    }

/** Tab hops follow the tab order, so the page arrives from the side the drop travelled toward. */
private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.tabMotion(towardRight: Boolean): ContentTransform =
    if (towardRight) {
        (slideInHorizontally(screenSlide) { it } + fadeIn(screenFade)) togetherWith
            (slideOutHorizontally(screenStepAside) { -it / 4 } + fadeOut(screenFade))
    } else {
        (slideInHorizontally(screenSlide) { -it } + fadeIn(screenFade)) togetherWith
            (slideOutHorizontally(screenStepAside) { it / 4 } + fadeOut(screenFade))
    }

/** Back: the same motion mirrored, so going back undoes what going forward did. */
private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.backMotion(): ContentTransform =
    if (initialState.key is IsbnScan || initialState.key is IsbnBatchScan) {
        fadeIn(screenFade) togetherWith
            (slideOutVertically(screenSlide) { it } + fadeOut(screenFade))
    } else {
        (slideInHorizontally(screenStepAside) { -it / 4 } + fadeIn(screenFade)) togetherWith
            (slideOutHorizontally(screenSlide) { it } + fadeOut(screenFade))
    }

/**
 * The ViewModelStores [NavDisplay] fills — one per entry key — held where a session can end without
 * taking the activity down with it.
 *
 * Being a ViewModel is what keeps the screens' state across a configuration change; emptying the store
 * when the session ends is what keeps one account's screens out of the next one's.
 */
private class NavEntryStores : ViewModel(), ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()

    override fun onCleared() = viewModelStore.clear()
}

/** Ali keeps a conversation across collapse/expand and configuration changes, but not across close or sign-out. */
private class AssistantSessionStore : ViewModel(), ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()

    override fun onCleared() = viewModelStore.clear()
}

