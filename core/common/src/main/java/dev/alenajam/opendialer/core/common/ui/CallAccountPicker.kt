package dev.alenajam.opendialer.core.common.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.R
import dev.alenajam.opendialer.core.common.telecom.CallAccount

@Composable
fun CallAccountPicker(
    accounts: List<CallAccount>,
    onAccountSelected: (CallAccount) -> Unit,
    onDismiss: () -> Unit,
    rememberedAccount: CallAccount? = null,
    alwaysUse: Boolean = false,
    onAlwaysUseChanged: ((Boolean) -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_sim_card)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                accounts.forEach { account ->
                    val number = account.number?.takeIf { it.isNotBlank() }
                    val isRemembered = rememberedAccount?.handle == account.handle
                    ExpressiveTextButton(
                        onClick = { onAccountSelected(account) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (number == null) {
                                    simAccountLabel(account)
                                } else {
                                    stringResource(
                                        R.string.sim_account_with_number,
                                        simAccountLabel(account),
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
                            if (isRemembered) {
                                Text(
                                    text = stringResource(R.string.sim_last_used),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                if (onAlwaysUseChanged != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onAlwaysUseChanged(!alwaysUse) }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    ) {
                        Checkbox(
                            checked = alwaysUse,
                            onCheckedChange = onAlwaysUseChanged,
                        )
                        Text(
                            text = stringResource(R.string.sim_always_use_for_number),
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
