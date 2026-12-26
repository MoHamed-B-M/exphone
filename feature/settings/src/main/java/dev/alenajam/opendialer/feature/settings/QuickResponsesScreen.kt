package dev.alenajam.opendialer.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.copy
import dev.alenajam.opendialer.core.common.ui.AppAlertDialog
import dev.alenajam.opendialer.core.common.ui.AppCard
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppTextField
import dev.alenajam.opendialer.core.common.ui.AppTopAppBar
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton

@Composable
fun QuickResponsesScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var responses by remember { mutableStateOf(SharedPreferenceHelper.getQuickResponses(context)) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.customize_quick_responses),
                navigationIcon = {
                    ExpressiveIconButton(onClick = onNavigateBack) {
                        AppIcon(LocalAppIcons.current.arrowLeft, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding.copy(top = padding.calculateTopPadding() + 16.dp, start = 16.dp, end = 16.dp))
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            responses.forEachIndexed { index, response ->
                QuickResponseRow(
                    response = response,
                    onClick = { editingIndex = index },
                    shape = RoundedCornerShape(
                        topStart = if (index == 0) 20.dp else 2.dp,
                        topEnd = if (index == 0) 20.dp else 2.dp,
                        bottomStart = if (index == responses.lastIndex) 20.dp else 2.dp,
                        bottomEnd = if (index == responses.lastIndex) 20.dp else 2.dp
                    )
                )
            }
        }
    }

    editingIndex?.let { index ->
        EditQuickResponseDialog(
            initialResponse = responses[index],
            onDismiss = { editingIndex = null },
            onSave = { editedResponse ->
                val updatedResponses = responses.toMutableList().apply {
                    this[index] = editedResponse
                }
                responses = updatedResponses
                SharedPreferenceHelper.saveQuickResponses(context, updatedResponses)
                editingIndex = null
            }
        )
    }
}

@Composable
private fun QuickResponseRow(
    response: String,
    onClick: () -> Unit,
    shape: RoundedCornerShape
) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        onClick = onClick,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                response,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            AppIcon(
                LocalAppIcons.current.edit,
                contentDescription = stringResource(R.string.edit_quick_response)
            )
        }
    }
}

@Composable
private fun EditQuickResponseDialog(
    initialResponse: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var response by remember(initialResponse) { mutableStateOf(initialResponse) }
    val trimmedResponse = response.trim()

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.edit_quick_response),
        text = {
            AppTextField(
                value = response,
                onValueChange = { response = it },
                label = stringResource(R.string.quick_response),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = { onSave(trimmedResponse) },
                enabled = trimmedResponse.isNotEmpty()
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
