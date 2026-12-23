package io.github.agaruppa.minislauncher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R

/**
 * Shown when a swipe up on Home asks for Recents while the accessibility service that performs
 * the system gesture is not enabled. Offers to turn the service on, to fall back to search, or
 * to be left alone (the caller remembers the "Cancel" for the rest of the launch).
 */
@Composable
fun RecentsUnavailableDialog(
    onOpenSettings: () -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recents_unavailable_title)) },
        text = { Text(stringResource(R.string.recents_unavailable_body)) },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSearch) {
                    Text(stringResource(R.string.recents_unavailable_search))
                }
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.recents_unavailable_open_settings))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
