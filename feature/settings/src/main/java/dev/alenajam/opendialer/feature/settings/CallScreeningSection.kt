package dev.alenajam.opendialer.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.alenajam.opendialer.core.common.DefaultPhoneManager
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class CallScreeningSettingsState(
    val blockedNumbers: List<String> = emptyList(),
    val spamNumbers: List<String> = emptyList(),
    val blockUnknownCallers: Boolean = false,
    val isCallScreeningRoleHeld: Boolean = false,
    val canRequestCallScreeningRole: Boolean = false,
)

@HiltViewModel
class CallScreeningSettingsViewModel @Inject constructor(
    private val preferences: CallScreeningPreferences,
    private val defaultPhoneManager: DefaultPhoneManager,
) : ViewModel() {
    private val _state = MutableStateFlow(readState())
    val state: StateFlow<CallScreeningSettingsState> = _state.asStateFlow()

    fun refresh() {
        _state.value = readState()
    }

    fun setBlockUnknownCallers(enabled: Boolean) {
        preferences.setBlockUnknownCallersEnabled(enabled)
        refresh()
    }

    fun unblock(number: String) {
        preferences.removeBlocked(number)
        refresh()
    }

    fun removeSpam(number: String) {
        preferences.removeSpam(number)
        refresh()
    }

    /** Intent that asks the platform for the screening role, or null when unavailable. */
    fun createRoleRequestIntent() = defaultPhoneManager.createRequestCallScreeningRoleIntent()

    private fun readState() = CallScreeningSettingsState(
        blockedNumbers = preferences.blockedNumbers().sorted(),
        spamNumbers = preferences.spamNumbers().sorted(),
        blockUnknownCallers = preferences.isBlockUnknownCallersEnabled(),
        isCallScreeningRoleHeld = defaultPhoneManager.isCallScreeningRoleHeld(),
        canRequestCallScreeningRole =
            defaultPhoneManager.createRequestCallScreeningRoleIntent() != null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallScreeningBottomSheet(
    onDismissRequest: () -> Unit,
    viewModel: CallScreeningSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val icons = LocalAppIcons.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { viewModel.refresh() }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon(
                    icon = icons.block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.call_screening),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            if (!state.isCallScreeningRoleHeld && state.canRequestCallScreeningRole) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.call_screening_role_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.call_screening_role_description,
                                stringResource(R.string.app_name),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpressiveTextButton(
                            onClick = {
                                viewModel.createRoleRequestIntent()?.let(roleLauncher::launch)
                            }
                        ) {
                            Text(stringResource(R.string.call_screening_role_action))
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                onClick = { viewModel.setBlockUnknownCallers(!state.blockUnknownCallers) },
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.block_unknown_callers),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.block_unknown_callers_description),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Switch(
                        checked = state.blockUnknownCallers,
                        onCheckedChange = viewModel::setBlockUnknownCallers,
                    )
                }
            }

            ScreeningNumberSection(
                title = stringResource(R.string.blocked_numbers),
                emptyMessage = stringResource(R.string.no_blocked_numbers),
                numbers = state.blockedNumbers,
                actionLabel = stringResource(R.string.unblock_number),
                onAction = viewModel::unblock,
            )
            ScreeningNumberSection(
                title = stringResource(R.string.spam_numbers),
                emptyMessage = stringResource(R.string.no_spam_numbers),
                numbers = state.spamNumbers,
                actionLabel = stringResource(R.string.remove_spam),
                onAction = viewModel::removeSpam,
            )
        }
    }
}

@Composable
private fun ScreeningNumberSection(
    title: String,
    emptyMessage: String,
    numbers: List<String>,
    actionLabel: String,
    onAction: (String) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
    if (numbers.isEmpty()) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        return
    }
    numbers.forEach { number ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ExpressiveTextButton(onClick = { onAction(number) }) {
                    Text(actionLabel)
                }
            }
        }
    }
}
