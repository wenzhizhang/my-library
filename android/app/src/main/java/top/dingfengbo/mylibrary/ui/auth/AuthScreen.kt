package top.dingfengbo.mylibrary.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.AuthRepository
import top.dingfengbo.mylibrary.theme.OverlayElevation
import top.dingfengbo.mylibrary.theme.SheetCornerRadius
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassNotice
import top.dingfengbo.mylibrary.ui.common.GlassSegmentedControl
import top.dingfengbo.mylibrary.ui.common.GlassSpinner
import top.dingfengbo.mylibrary.ui.common.GlassTextField
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.errorMessage
import top.dingfengbo.mylibrary.ui.common.glassSurface

/** Bottom sheet that slides up over the welcome page when the reader chooses to sign in. */
@Composable
fun AuthSheetOverlay(
    visible: Boolean,
    repository: AuthRepository,
    expired: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = viewModel { AuthViewModel(repository) },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val palette = glassPalette()
    val scrimInteraction = remember { MutableInteractionSource() }
    val dismissIfIdle = { if (!ui.submitting) onDismiss() }
    BackHandler(enabled = visible && !ui.submitting, onBack = dismissIfIdle)

    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.matchParentSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.scrim)
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = dismissIfIdle,
                    )
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter =
                slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(160)),
            exit =
                slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).imePadding(),
        ) {
            AuthFormSheet(
                ui = ui,
                expired = expired,
                onModeChange = viewModel::onModeChange,
                onUsernameChange = viewModel::onUsernameChange,
                onPasswordChange = viewModel::onPasswordChange,
                onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                onSubmit = viewModel::submit,
            )
        }
    }
}

@Composable
private fun AuthFormSheet(
    ui: AuthUiState,
    expired: Boolean,
    onModeChange: (AuthMode) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val mismatchSupport: (@Composable () -> Unit)? =
        if (ui.passwordMismatch) {
            { Text(stringResource(R.string.auth_password_mismatch)) }
        } else {
            null
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .glassSurface(
                    shape =
                        RoundedCornerShape(
                            topStart = SheetCornerRadius,
                            topEnd = SheetCornerRadius,
                        ),
                    tone = GlassTone.Strong,
                    elevation = OverlayElevation,
                    solidity = 0.95f,
                )
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(top = Spacing.sm, bottom = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
        )
        Spacer(Modifier.height(Spacing.md))
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.auth_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.auth_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        GlassSegmentedControl(
            options = listOf(AuthMode.Login, AuthMode.Register),
            selected = ui.mode,
            onSelect = onModeChange,
            label = { mode ->
                stringResource(
                    if (mode == AuthMode.Login) R.string.auth_login_tab
                    else R.string.auth_register_tab
                )
            },
        )

        if (expired) {
            Spacer(Modifier.height(Spacing.md))
            GlassNotice(color = MaterialTheme.colorScheme.error) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = stringResource(R.string.auth_expired),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        GlassTextField(
            value = ui.username,
            onValueChange = onUsernameChange,
            label = stringResource(R.string.auth_username),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(Spacing.md))

        GlassTextField(
            value = ui.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.auth_password),
            singleLine = true,
            visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (ui.mode == AuthMode.Login) ImeAction.Done else ImeAction.Next,
                ),
            trailingIcon = {
                TextButton(
                    onClick = { passwordVisible = !passwordVisible },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 34.dp),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (passwordVisible) R.string.auth_hide_password
                                else R.string.auth_show_password
                            ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        androidx.compose.animation.AnimatedVisibility(
            visible = ui.mode == AuthMode.Register,
            enter = fadeIn(tween(200)) + expandVertically(tween(250)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200)),
        ) {
            Column {
                Spacer(Modifier.height(Spacing.md))
                GlassTextField(
                    value = ui.confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = stringResource(R.string.auth_confirm_password),
                    singleLine = true,
                    isError = ui.passwordMismatch,
                    supportingText = mismatchSupport,
                    visualTransformation =
                        if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        errorMessage(ui.error)?.let { message ->
            Spacer(Modifier.height(Spacing.md))
            GlassNotice(color = MaterialTheme.colorScheme.error) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        GlassButton(
            onClick = onSubmit,
            enabled = ui.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (ui.submitting) {
                GlassSpinner(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
            } else {
                Text(
                    stringResource(
                        if (ui.mode == AuthMode.Login) R.string.auth_login_action
                        else R.string.auth_register_action
                    )
                )
            }
        }
    }
}
