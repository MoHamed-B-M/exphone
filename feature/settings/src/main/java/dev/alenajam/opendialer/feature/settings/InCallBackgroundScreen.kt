package dev.alenajam.opendialer.feature.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.PickVisualMediaRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ScallopedCircleShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val BACKGROUND_FILE_NAME = "in_call_background.jpg"
private const val MIN_BLUR_DP = 0f
private const val MAX_BLUR_DP = 32f
private const val MIN_DIM = 0f
private const val MAX_DIM = 0.8f

/**
 * Bottom-sheet that lets the user customize the incoming and active call screen background.
 *
 * Persisted via [SharedPreferenceHelper] so the [InCallBackground] composable in the call
 * screens can read it and render the chosen image with blur and dim.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InCallBackgroundSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    val coroutineScope = rememberCoroutineScope()

    var useContactImage by remember {
        mutableStateOf(SharedPreferenceHelper.isInCallBackgroundUseContactImage(context))
    }
    var customBlur by remember {
        mutableStateOf(SharedPreferenceHelper.getInCallBackgroundBlur(context))
    }
    var customDim by remember {
        mutableStateOf(SharedPreferenceHelper.getInCallBackgroundDim(context))
    }
    var imagePath by remember {
        mutableStateOf(SharedPreferenceHelper.getInCallBackgroundImagePath(context))
    }

    // Local copy so delegated mutable state can be smart-cast.
    val currentImagePath = imagePath
    val hasCustomImage = currentImagePath != null && currentImagePath.isNotEmpty()

    // System photo picker for selecting a custom background image.
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { selectedUri ->
            coroutineScope.launch {
                val savedPath = context.copyPickedImageToInternalStorage(selectedUri)
                if (savedPath != null) {
                    imagePath = savedPath
                    SharedPreferenceHelper.setInCallBackgroundImagePath(context, savedPath)
                }
            }
        }
    }

    LaunchedEffect(useContactImage, customBlur, customDim, imagePath) {
        SharedPreferenceHelper.setInCallBackgroundUseContactImage(context, useContactImage)
        SharedPreferenceHelper.setInCallBackgroundBlur(context, customBlur)
        SharedPreferenceHelper.setInCallBackgroundDim(context, customDim)
        SharedPreferenceHelper.setInCallBackgroundImagePath(context, imagePath)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            // Header
            Text(
                text = stringResource(R.string.in_call_background),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.in_call_background_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Live preview card
            InCallBackgroundPreview(
                useContactImage = useContactImage,
                blurDp = customBlur,
                dim = customDim,
                imagePath = imagePath,
                context = context,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Use contact image toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.in_call_background_use_contact_image),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = useContactImage,
                    onCheckedChange = { useContactImage = it },
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Custom background image
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.in_call_background_custom_image),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.in_call_background_custom_image_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hasCustomImage) {
                    ExpressiveIconButton(
                        onClick = {
                            imagePath = null
                            SharedPreferenceHelper.setInCallBackgroundImagePath(context, null)
                        },
                    ) {
                        AppIcon(
                            icon = icons.close,
                            contentDescription = stringResource(R.string.in_call_background_remove_image),
                        )
                    }
                } else {
                    ExpressiveIconButton(
                        onClick = { pickImageLauncher.launch(PickVisualMediaRequest.ImageOnly) },
                    ) {
                        AppIcon(
                            icon = icons.person,
                            contentDescription = stringResource(R.string.in_call_background_custom_image),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // Blur slider (0–32 dp)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.in_call_background_blur),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${customBlur.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.in_call_background_blur_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = customBlur,
                    onValueChange = { customBlur = it.coerceIn(MIN_BLUR_DP, MAX_BLUR_DP) },
                    valueRange = 0f..32f,
                    steps = 32,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f),
                        thumbColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }

            // Dim slider (0–80%)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.in_call_background_dim),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(customDim * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.in_call_background_dim_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = customDim * 100f,
                    onValueChange = { customDim = (it / 100f).coerceIn(MIN_DIM, MAX_DIM) },
                    valueRange = 0f..80f,
                    steps = 32,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f),
                        thumbColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        BackHandler { onDismiss() }
    }
}

/** Live mini call-screen preview showing how the background will look. */
@Composable
private fun InCallBackgroundPreview(
    useContactImage: Boolean,
    blurDp: Float,
    dim: Float,
    imagePath: String?,
    context: Context,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    // Use local copy to avoid smart-cast issues with delegated property.
    val resolvedPath = imagePath
    val previewImageUri: Uri? = if (resolvedPath != null && resolvedPath.isNotEmpty()) {
        Uri.fromFile(java.io.File(resolvedPath))
    } else {
        null
    }

    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .size(320.dp),
        shape = RoundedCornerShape(24.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // Background layer: image with blur + dim overlay.
            if (previewImageUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(previewImageUri)
                        .build(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(blurDp.dp),
                )
                // Dim overlay drawn on top of the blurred image.
                Surface(
                    color = Color.Black.copy(alpha = dim),
                    modifier = Modifier.fillMaxSize(),
                ) {
                }
            } else {
                // Default theme surface background.
                Surface(
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.fillMaxSize(),
                ) {
                }
            }

            // Foreground call UI (miniature): scalloped avatar, caller info, timer.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(40.dp))
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(ScallopedCircleShape(lobes = 20, amplitude = 0.05f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        icon = icons.person,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Jordan Avery",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "+1 (555) 000-0000",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "0:42",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

/**
 * Copies a picked image URI into internal app storage (`context.filesDir`) so it never
 * breaks if external permissions or URIs expire. Runs off the main thread.
 */
private suspend fun Context.copyPickedImageToInternalStorage(uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        val destFile = java.io.File(filesDir, BACKGROUND_FILE_NAME)
        destFile.outputStream().use { out ->
            contentResolver.openInputStream(uri)?.use { input ->
                input.copyTo(out)
            }
        }
        destFile.absolutePath
    }
}
