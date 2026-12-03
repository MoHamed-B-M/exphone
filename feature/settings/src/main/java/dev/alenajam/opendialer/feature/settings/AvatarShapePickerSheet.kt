package dev.alenajam.opendialer.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.getAvatarShape
import dev.alenajam.opendialer.core.common.setAvatarShape
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.contactAvatarShape

/**
 * Bottom-sheet picker that lets the user choose the contact avatar clip shape.
 * Each option shows a live preview clipped to its shape, and the choice is persisted
 * immediately so every avatar on screen updates through [LocalContactAvatarShape].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarShapePickerSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedShape by remember {
        mutableStateOf(context.getAvatarShape())
    }
    val icons = LocalAppIcons.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.contact_avatar_shape_picker_title),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.contact_avatar_shape_description),
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(20.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items<ContactAvatarShape>(
                    items = ContactAvatarShape.entries,
                    key = { it.name },
                ) { shape ->
                    AvatarShapeRow(
                        shape = shape,
                        selected = shape == selectedShape,
                        onClick = {
                            selectedShape = shape
                            context.setAvatarShape(shape)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarShapeRow(
    shape: ContactAvatarShape,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val label = when (shape) {
        ContactAvatarShape.CIRCLE -> R.string.avatar_shape_circle
        ContactAvatarShape.SQUIRCLE -> R.string.avatar_shape_squircle
        ContactAvatarShape.SCALLOPED -> R.string.avatar_shape_scalloped
        ContactAvatarShape.CLOVER -> R.string.avatar_shape_clover
        ContactAvatarShape.PILL -> R.string.avatar_shape_pill
        ContactAvatarShape.GEM -> R.string.avatar_shape_gem
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
            } else {
                androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).contactAvatarShape(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "A",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                    ),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(label),
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = shape.description.orEmpty(),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (selected) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Check,
                    contentDescription = stringResource(R.string.avatar_shape_selected),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
