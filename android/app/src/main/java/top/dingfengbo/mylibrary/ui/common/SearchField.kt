package top.dingfengbo.mylibrary.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R

/**
 * The app's one search box: glass capsule, magnifier that says what the field is for, and a clear
 * button, because retyping a query to widen the results is the common move.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hintRes: Int,
    modifier: Modifier = Modifier,
) {
    GlassTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = stringResource(hintRes),
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                GlassIconButton(onClick = { onQueryChange("") }, size = 36.dp) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.common_clear),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = modifier.fillMaxWidth(),
    )
}
