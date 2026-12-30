package top.dingfengbo.mylibrary.ui.assistant

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.AppContainer
import top.dingfengbo.mylibrary.data.model.AssistantPageContext
import top.dingfengbo.mylibrary.theme.CardCornerRadius
import top.dingfengbo.mylibrary.theme.CardElevation
import top.dingfengbo.mylibrary.theme.OverlayCornerRadius
import top.dingfengbo.mylibrary.theme.OverlayElevation
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.ui.common.BorderlessIconButton
import top.dingfengbo.mylibrary.ui.common.GlassBottomSheet
import top.dingfengbo.mylibrary.ui.common.GlassIconButton
import top.dingfengbo.mylibrary.ui.common.GlassNotice
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTextField
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.glassSurface

enum class AssistantPanelState { Hidden, Expanded, Collapsed }

/**
 * Ali floats over the current page instead of taking a route of its own: the expanded panel sits in
 * the lower-right corner, and collapsing it leaves a small tab docked to the right edge. The
 * conversation ViewModel lives in the caller-owned store, so collapsing keeps every turn intact.
 */
@Composable
fun AssistantOverlay(
    container: AppContainer,
    pageContext: AssistantPageContext?,
    state: AssistantPanelState,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onClose: () -> Unit,
    onOpenBook: (Int) -> Unit,
    onManualEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantViewModel = viewModel {
        AssistantViewModel(container.assistantRepository, container.libraryEvents, pageContext)
    },
) {
    if (state == AssistantPanelState.Hidden) return
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val fox = rememberSleepingFox()
    val collapsed = state == AssistantPanelState.Collapsed
    val focusManager = LocalFocusManager.current
    val summonPop = remember(state) {
        Animatable(if (state == AssistantPanelState.Expanded) 0f else 1f)
    }

    LaunchedEffect(state) {
        if (state == AssistantPanelState.Expanded) {
            summonPop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 320f))
        }
    }

    LaunchedEffect(pageContext) { viewModel.updatePageContext(pageContext) }

    BackHandler(enabled = !collapsed) {
        focusManager.clearFocus()
        onCollapse()
    }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.BottomEnd) {
        val panelWidth =
            (maxWidth * 0.92f)
                .coerceAtMost(380.dp)
                .coerceAtLeast(minOf(280.dp, maxWidth))
        val panelHeight =
            (maxHeight * 0.68f)
                .coerceAtMost(560.dp)
                .coerceAtLeast(minOf(360.dp, maxHeight))
        AnimatedContent(
            targetState = collapsed,
            transitionSpec = {
                if (targetState) {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 5 }) togetherWith
                        (fadeOut(tween(130)) +
                            scaleOut(
                                tween(180, easing = FastOutSlowInEasing),
                                targetScale = 0.86f,
                                transformOrigin = TransformOrigin(1f, 1f),
                            ) +
                            slideOutHorizontally(tween(180)) { it / 5 })
                } else {
                    (fadeIn(tween(180)) +
                        scaleIn(
                            tween(220, easing = FastOutSlowInEasing),
                            initialScale = 0.86f,
                            transformOrigin = TransformOrigin(1f, 1f),
                        ) +
                        slideInHorizontally(tween(220)) { it / 5 }) togetherWith
                        (fadeOut(tween(130)) + slideOutHorizontally(tween(180)) { it / 5 })
                } using SizeTransform(clip = false)
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (collapsed) 0.dp else Spacing.md,
                    bottom = if (collapsed) 4.dp else Spacing.sm,
                ),
            label = "assistant dock",
        ) { isCollapsed ->
            if (isCollapsed) {
                CollapsedAssistantTab(sleeping = fox.sleeping, onClick = onExpand)
            } else {
                Box(
                    Modifier.graphicsLayer {
                        val p = summonPop.value
                        val settled = p.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(1f, 1f)
                        val scale = 0.72f + 0.28f * p
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - settled) * 56.dp.toPx()
                        alpha = (p / 0.35f).coerceIn(0f, 1f)
                    }
                ) {
                    ExpandedAssistantDialog(
                        ui = ui,
                        viewModel = viewModel,
                        fox = fox,
                        width = panelWidth,
                        height = panelHeight,
                        onCollapse = {
                            focusManager.clearFocus()
                            onCollapse()
                        },
                        onClose = {
                            focusManager.clearFocus()
                            onClose()
                        },
                        onOpenBook = { bookId ->
                            focusManager.clearFocus()
                            onOpenBook(bookId)
                        },
                        onManualEntry = { isbn ->
                            focusManager.clearFocus()
                            onManualEntry(isbn)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedAssistantTab(
    sleeping: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val expandLabel = stringResource(R.string.assistant_expand)
    Box(
        modifier = modifier
            .width(40.dp)
            .height(62.dp)
            .glassSurface(
                shape =
                    RoundedCornerShape(
                        topStart = CardCornerRadius,
                        topEnd = 0.dp,
                        bottomEnd = 0.dp,
                        bottomStart = CardCornerRadius,
                    ),
                tone = GlassTone.Strong,
                elevation = CardElevation,
                solidity = 0.9f,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = expandLabel },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            AssistantMascot(sleeping = sleeping, size = 30.dp)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun ExpandedAssistantDialog(
    ui: AssistantUiState,
    viewModel: AssistantViewModel,
    fox: SleepingFoxState,
    width: Dp,
    height: Dp,
    onCollapse: () -> Unit,
    onClose: () -> Unit,
    onOpenBook: (Int) -> Unit,
    onManualEntry: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val moreRequest = stringResource(R.string.assistant_more_request)

    LaunchedEffect(ui.messages.size, ui.loading) {
        val itemCount =
            (if (ui.messages.isEmpty()) 1 else ui.messages.size) + if (ui.loading) 1 else 0
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    val draftPendingLabel =
        ui.draft?.let { draft ->
            val title = draft.displayTitle
            if (title.isBlank()) {
                stringResource(R.string.assistant_draft_pending_generic)
            } else {
                stringResource(R.string.assistant_draft_pending, title)
            }
        }
    val handleOpenBook: (Int) -> Unit = { bookId ->
        viewModel.setDraftSheetOpen(false)
        focusManager.clearFocus()
        onOpenBook(bookId)
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = Modifier
                .width(width)
                .height(height)
                .glassSurface(
                    shape = RoundedCornerShape(OverlayCornerRadius),
                    tone = GlassTone.Strong,
                    elevation = OverlayElevation,
                    solidity = 0.95f,
                )
                // The panel floats over a live page, so taps on its blank areas must not reach it.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                        }
                    }
                },
        ) {
            AssistantDialogHeader(
                sleeping = fox.sleeping,
                hasConversation = ui.messages.isNotEmpty() || ui.draft != null,
                onNewChat = {
                    fox.touch()
                    viewModel.reset()
                },
                onCollapse = onCollapse,
                onClose = onClose,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f))
            val context = ui.pageContext
            if (context != null) {
                PageContextBanner(
                    context = context,
                    pending = ui.pageContextPending,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (ui.messages.isEmpty()) {
                    item(key = "empty") {
                        AssistantEmptyState(
                            onExample = {
                                fox.touch()
                                viewModel.onInputChange(it)
                            }
                        )
                    }
                }
                itemsIndexed(ui.messages, key = { index, _ -> "message-$index" }) { _, message ->
                    AssistantMessageItem(
                        message = message,
                        onOpenBook = handleOpenBook,
                        onQuote = {
                            fox.touch()
                            viewModel.quoteBook(it)
                        },
                        onMore = {
                            fox.touch()
                            viewModel.submit(moreRequest)
                        },
                    )
                }
                if (ui.loading) {
                    item(key = "loading") { AssistantLoadingBubble() }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f))
            AssistantComposer(
                ui = ui,
                draftPendingLabel = draftPendingLabel,
                onDraftClick = {
                    fox.touch()
                    viewModel.setDraftSheetOpen(true)
                },
                onInputChange = {
                    fox.touch()
                    viewModel.onInputChange(it)
                },
                onSubmit = {
                    fox.touch()
                    viewModel.submit()
                },
                onChooseCandidate = {
                    fox.touch()
                    viewModel.chooseCandidate(it)
                },
                onClearQuote = {
                    fox.touch()
                    viewModel.clearQuote()
                },
            )
        }

        val draft = ui.draft
        if (draft != null && ui.draftSheetOpen) {
            GlassBottomSheet(onDismissRequest = { viewModel.setDraftSheetOpen(false) }) {
                Column(Modifier.fillMaxWidth()) {
                    AssistantDraftCard(
                        draft = draft,
                        candidates = ui.candidates,
                        committing = ui.committing,
                        onFieldChange = { field, value ->
                            fox.touch()
                            viewModel.updateDraftField(field, value)
                        },
                        onCommit = { choice ->
                            fox.touch()
                            viewModel.commitDraft(choice)
                        },
                        onCancel = {
                            fox.touch()
                            viewModel.cancelDraft()
                        },
                        onChooseCandidate = {
                            fox.touch()
                            viewModel.chooseCandidate(it)
                        },
                        onFillMissing = {
                            fox.touch()
                            viewModel.fillMissing()
                        },
                        onManual = { isbn ->
                            viewModel.setDraftSheetOpen(false)
                            focusManager.clearFocus()
                            onManualEntry(isbn)
                        },
                        onOpenBook = handleOpenBook,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantDialogHeader(
    sleeping: Boolean,
    hasConversation: Boolean,
    onNewChat: () -> Unit,
    onCollapse: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.md, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.assistant_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = Spacing.sm),
        )
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onNewChat,
            enabled = hasConversation,
            contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 0.dp),
        ) {
            Text(
                text = stringResource(R.string.assistant_new_chat),
                style = MaterialTheme.typography.labelLarge,
                color =
                    if (hasConversation) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
        BorderlessIconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.assistant_collapse),
                modifier = Modifier.size(24.dp),
            )
        }
        BorderlessIconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.assistant_close),
                modifier = Modifier.size(22.dp),
            )
        }
        AssistantMascot(
            sleeping = sleeping,
            size = 42.dp,
            modifier = Modifier.padding(start = Spacing.xs),
        )
    }
}

@Composable
private fun PageContextBanner(
    context: AssistantPageContext,
    pending: Boolean,
    modifier: Modifier = Modifier,
) {
    val type = stringResource(pageContextLabelRes(context.kind))
    val text =
        stringResource(
            if (pending) R.string.assistant_page_aware else R.string.assistant_page_aware_used,
            type,
        )
    GlassNotice(modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun pageContextLabelRes(kind: String): Int =
    when (kind) {
        "book" -> R.string.assistant_page_book
        "author" -> R.string.assistant_page_author
        "publisher" -> R.string.assistant_page_publisher
        "series" -> R.string.assistant_page_series
        "brand" -> R.string.assistant_page_brand
        else -> R.string.assistant_page_book
    }

@Composable
private fun AssistantComposer(
    ui: AssistantUiState,
    draftPendingLabel: String?,
    onDraftClick: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onChooseCandidate: (Int) -> Unit,
    onClearQuote: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (draftPendingLabel != null) {
            GlassOutlinedButton(onClick = onDraftClick, modifier = Modifier.fillMaxWidth()) {
                Text(draftPendingLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (ui.draft == null && ui.candidates.isNotEmpty()) {
            AssistantCandidateList(
                candidates = ui.candidates,
                enabled = !ui.loading,
                onSelect = onChooseCandidate,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val quoted = ui.quotedBook
        if (quoted != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = CircleShape, tone = GlassTone.Soft, elevation = 0.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.assistant_quoted_title, quoted.displayTitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(onClick = onClearQuote, size = 36.dp) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.assistant_remove_quote),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            GlassTextField(
                value = ui.input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = stringResource(R.string.assistant_placeholder),
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmit() }),
            )
            GlassIconButton(
                onClick = onSubmit,
                enabled = ui.canSend,
                size = 48.dp,
                modifier = Modifier.padding(bottom = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.assistant_send),
                )
            }
        }
        Text(
            text = stringResource(R.string.assistant_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
