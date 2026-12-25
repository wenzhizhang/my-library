package top.dingfengbo.mylibrary.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.theme.Spacing

/**
 * Failed detail load: there is no entity to draw, so offer the message and a retry.
 */
@Composable
fun DetailLoadError(error: Throwable?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    ErrorState(
        message = errorMessage(error) ?: stringResource(R.string.error_unknown),
        onRetry = onRetry,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Foot of a collection or plan: the last action failure, then the destructive delete.
 * Lives in its own glass panel so the action reads as part of the page, not as stray text.
 */
@Composable
fun DetailActionFooter(actionError: Throwable?, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        tone = GlassTone.Soft,
        elevation = 8.dp,
        contentPadding = PaddingValues(Spacing.lg),
    ) {
        if (actionError != null) {
            Text(
                text = errorMessage(actionError) ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(Spacing.sm))
        }
        GlassOutlinedButton(
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth(),
            contentColor = MaterialTheme.colorScheme.error,
        ) {
            Icon(Icons.Default.Delete, contentDescription = null)
            Spacer(Modifier.width(Spacing.sm))
            Text(stringResource(R.string.catalog_delete))
        }
    }
}

/**
 * Delete confirmation. The object's name belongs in the body, next to the consequence — a title
 * alone is read past. [message] is built by the caller because the wording is per kind.
 */
@Composable
fun DeleteConfirmDialog(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.catalog_delete)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors =
                    androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
            ) {
                Text(stringResource(R.string.catalog_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
