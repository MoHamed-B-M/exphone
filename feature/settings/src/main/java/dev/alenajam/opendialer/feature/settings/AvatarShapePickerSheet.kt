package dev.alenajam.opendialer.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.ui.AvatarShapeGridPicker
import dev.alenajam.opendialer.core.common.ui.AvatarShapeLivePreview
import dev.alenajam.opendialer.core.common.ui.AvatarShapeStore
import dev.alenajam.opendialer.core.common.ui.animateSettingsEntrance
import dev.alenajam.opendialer.core.common.ui.rememberContactAvatarShape
import kotlinx.coroutines.launch

/**
 * Bottom-sheet picker that lets the user choose the contact avatar clip shape with a pinned live
 * top preview above the scrollable 3-column grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarShapePickerSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedShape = rememberContactAvatarShape(context)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.contact_avatar_shape_picker_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.contact_avatar_shape_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
            AvatarShapeLivePreview(
                selectedShape = selectedShape,
                modifier = Modifier.animateSettingsEntrance(delayMillis = 0),
            )
            Spacer(modifier = Modifier.height(16.dp))
            AvatarShapeGridPicker(
                selectedShape = selectedShape,
                showLivePreview = false,
                onShapeSelected = { shape ->
                    scope.launch { AvatarShapeStore.setShape(context, shape) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .animateSettingsEntrance(delayMillis = 50),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
