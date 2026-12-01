package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R
import dev.alenajam.opendialer.core.common.telecom.CallAccount

@Composable
fun CallAccountPicker(
    accounts: List<CallAccount>,
    onAccountSelected: (CallAccount) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_sim_card)) },
        text = {
            Column {
                accounts.forEach { account ->
                    val number = account.number?.takeIf { it.isNotBlank() }
                    ExpressiveTextButton(
                        onClick = { onAccountSelected(account) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (number == null) {
                                    account.label
                                } else {
                                    stringResource(
                                        R.string.sim_account_with_number,
                                        account.label,
                                        number,
                                    )
                                },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (number == null) {
                                Text(
                                    text = stringResource(R.string.sim_no_number),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
