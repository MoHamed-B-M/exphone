package dev.alenajam.opendialer.feature.settings

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.CallingCardCapture
import dev.alenajam.opendialer.core.common.CallingCardImageStore
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.phone.PhoneNumbers
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.CallAnswerGreen
import dev.alenajam.opendialer.core.common.ui.CallingCardBackdrop
import dev.alenajam.opendialer.core.common.ui.CallingCardConfig
import dev.alenajam.opendialer.core.common.ui.CallingCardFont
import dev.alenajam.opendialer.core.common.ui.CallingCardKey
import dev.alenajam.opendialer.core.common.ui.CallingCardStore
import dev.alenajam.opendialer.core.common.ui.CallingCardTestAccess
import dev.alenajam.opendialer.core.common.ui.CallingCardTextColor
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalCallingCardState
import dev.alenajam.opendialer.core.common.ui.ScallopedAvatar
import kotlinx.coroutines.launch

/**
 * Development-only calling-card editor.
 *
 * The screen refuses to open without [CallingCardTestAccess.TEST_KEY], so the unfinished feature
 * stays unreachable from regular navigation. Each card belongs to the picked contact and is
 * persisted immediately, which keeps both call surfaces in sync through
 * [dev.alenajam.opendialer.core.common.ui.LocalCallingCardState].
 */
@Composable
fun CallingCardScreen(
    onNavigateBack: () -> Unit,
    accessKey: String? = null,
) {
    if (!CallingCardTestAccess.isValid(accessKey)) {
        CallingCardBlockedScreen(onNavigateBack = onNavigateBack)
        return
    }
    CallingCardEditor(onNavigateBack = onNavigateBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallingCardEditor(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardState = LocalCallingCardState.current
    var selectedContact by remember { mutableStateOf<CallingCardContact?>(null) }
    var showContactPicker by remember { mutableStateOf(false) }
    var showStylePanel by remember { mutableStateOf(false) }
    var pendingCapture by remember { mutableStateOf<CallingCardCapture?>(null) }

    val contactKey = selectedContact?.let { CallingCardKey.forContact(it.id) }
    val config = contactKey?.let { cardState.cards[it] } ?: CallingCardConfig()

    fun updateConfig(transform: (CallingCardConfig) -> CallingCardConfig) {
        val key = contactKey ?: return
        scope.launch { CallingCardStore.updateCard(context, key, transform) }
    }

    fun saveArtwork(uri: Uri) {
        val key = contactKey ?: return
        scope.launch {
            val savedPath = CallingCardImageStore.copyToInternalStorage(context, uri) ?: return@launch
            val previousPath = cardState.cards[key]?.imagePath
            CallingCardStore.updateCard(context, key) { it.copy(imagePath = savedPath) }
            CallingCardImageStore.delete(context, previousPath)
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) saveArtwork(uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val capture = pendingCapture
        pendingCapture = null
        if (success && capture != null) {
            scope.launch {
                val savedPath = CallingCardImageStore.copyToInternalStorage(context, capture.uri)
                CallingCardImageStore.deleteCapture(capture)
                val key = contactKey
                if (savedPath != null && key != null) {
                    val previousPath = cardState.cards[key]?.imagePath
                    CallingCardStore.updateCard(context, key) { it.copy(imagePath = savedPath) }
                    CallingCardImageStore.delete(context, previousPath)
                }
            }
        } else {
            CallingCardImageStore.deleteCapture(capture)
        }
    }

    Scaffold(
        topBar = {
            CallingCardTopBar(
                showStylePanel = showStylePanel,
                canStyle = contactKey != null,
                onNavigateBack = onNavigateBack,
                onNext = { showStylePanel = !showStylePanel },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CallingCardWarning()
                Spacer(Modifier.height(16.dp))
                CallingCardEnableRow(
                    enabled = cardState.enabled,
                    onEnabledChange = { enabled ->
                        scope.launch { CallingCardStore.setEnabled(context, enabled) }
                    },
                )
                Spacer(Modifier.height(16.dp))
                CallingCardContactRow(
                    contact = selectedContact,
                    onClick = { showContactPicker = true },
                )
                Spacer(Modifier.height(20.dp))
                val contact = selectedContact
                if (contact != null) {
                    CallingCardPreview(
                        config = config,
                        contact = contact,
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .fillMaxWidth()
                            .aspectRatio(9f / 16f),
                    )
                    Spacer(Modifier.height(20.dp))
                    CallingCardMediaControls(
                        removeEnabled = config.hasCustomArtwork,
                        onCamera = {
                            val capture = CallingCardImageStore.createCameraCapture(context)
                            if (capture == null) {
                                Toast.makeText(
                                    context,
                                    R.string.calling_card_camera_unavailable,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                pendingCapture = capture
                                try {
                                    takePictureLauncher.launch(capture.uri)
                                } catch (_: Exception) {
                                    pendingCapture = null
                                    CallingCardImageStore.deleteCapture(capture)
                                    Toast.makeText(
                                        context,
                                        R.string.calling_card_camera_unavailable,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        onGallery = {
                            pickImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemove = {
                            val previousPath = config.imagePath
                            updateConfig { it.copy(imagePath = null) }
                            CallingCardImageStore.delete(context, previousPath)
                        },
                    )
                } else {
                    CallingCardEmptySelection()
                }
            }

            AnimatedVisibility(
                visible = showStylePanel && contactKey != null,
                enter = expandVertically(animationSpec = ExpressiveMotion.defaultSpatial()) +
                    fadeIn(animationSpec = ExpressiveMotion.fastEffects()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.defaultSpatial()),
            ) {
                CallingCardStylePanel(
                    config = config,
                    onFontSelected = { font ->
                        updateConfig { it.copy(font = font) }
                    },
                    onColorSelected = { color ->
                        updateConfig { it.copy(textColor = color) }
                    },
                )
            }
        }
    }

    if (showContactPicker) {
        CallingCardContactPickerSheet(
            onDismiss = { showContactPicker = false },
            onContactSelected = { contact ->
                selectedContact = contact
                showContactPicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallingCardBlockedScreen(onNavigateBack: () -> Unit) {
    val icons = LocalAppIcons.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calling_card)) },
                navigationIcon = {
                    ExpressiveIconButton(onClick = onNavigateBack) {
                        AppIcon(
                            icons.arrowLeft,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(
                icon = icons.block,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.calling_card_blocked_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.calling_card_blocked_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CallingCardWarning() {
    val colors = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            AppIcon(
                icon = icons.info,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.calling_card_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.calling_card_warning_message),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun CallingCardEnableRow(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.calling_card_show_on_calls),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.calling_card_show_on_calls_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
    }
}

@Composable
private fun CallingCardContactRow(
    contact: CallingCardContact?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    val context = LocalContext.current
    val number = remember(contact?.number) {
        contact?.let { PhoneNumbers.formatForDisplay(context, it.number) }
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (contact != null) {
                ScallopedAvatar(
                    name = contact.name,
                    photoUri = contact.photoUri,
                    size = 44.dp,
                    initialTextStyle = MaterialTheme.typography.titleMedium,
                    isActive = false,
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AppIcon(
                            icon = icons.person,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact?.name ?: stringResource(R.string.calling_card_select_contact),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = number ?: stringResource(R.string.calling_card_select_contact_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppIcon(
                icon = icons.arrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CallingCardEmptySelection() {
    val colors = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .widthIn(max = 300.dp)
            .fillMaxWidth()
            .height(240.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(
                icon = icons.person,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.calling_card_no_contact_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.calling_card_no_contact_description),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CallingCardTopBar(
    showStylePanel: Boolean,
    canStyle: Boolean,
    onNavigateBack: () -> Unit,
    onNext: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onNavigateBack,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = icons.arrowLeft,
                    contentDescription = stringResource(R.string.navigate_back),
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = stringResource(R.string.calling_card),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            onClick = onNext,
            enabled = canStyle,
            shape = ExpressiveShapes.pill,
            color = if (canStyle) colors.primary else colors.surfaceContainerHigh,
            contentColor = if (canStyle) colors.onPrimary else colors.onSurface.copy(alpha = 0.38f),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.height(44.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 22.dp),
            ) {
                Text(
                    text = stringResource(
                        if (showStylePanel) R.string.calling_card_done else R.string.calling_card_next
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CallingCardPreview(
    config: CallingCardConfig,
    contact: CallingCardContact,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val number = remember(contact.number) {
        PhoneNumbers.formatForDisplay(context, contact.number)
    }
    Surface(
        modifier = modifier.clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CallingCardBackdrop(
                config = config,
                fallbackImageUri = contact.photoUri,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.calling_card_preview_status),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.86f),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = contact.name,
                    style = config.nameTextStyle(MaterialTheme.typography.headlineMedium),
                    color = config.nameColor(),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                CallingCardAnswerBar()
            }
        }
    }
}

@Composable
private fun CallingCardAnswerBar() {
    val icons = LocalAppIcons.current
    Surface(
        shape = ExpressiveShapes.pill,
        color = Color.White.copy(alpha = 0.22f),
        contentColor = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            Text(
                text = stringResource(R.string.calling_card_preview_slide),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = ExpressiveShapes.pill,
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .aspectRatio(1f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppIcon(
                        icon = icons.phoneFilled,
                        contentDescription = null,
                        tint = CallAnswerGreen,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CallingCardMediaControls(
    removeEnabled: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        CallingCardMediaButton(
            icon = LocalAppIcons.current.camera,
            label = stringResource(R.string.calling_card_media_camera),
            description = stringResource(R.string.calling_card_media_camera_description),
            onClick = onCamera,
        )
        CallingCardMediaButton(
            icon = LocalAppIcons.current.gallery,
            label = stringResource(R.string.calling_card_media_gallery),
            description = stringResource(R.string.calling_card_media_gallery_description),
            onClick = onGallery,
        )
        CallingCardMediaButton(
            icon = LocalAppIcons.current.delete,
            label = stringResource(R.string.calling_card_media_remove),
            description = stringResource(R.string.calling_card_media_remove_description),
            onClick = onRemove,
            enabled = removeEnabled,
        )
    }
}

@Composable
private fun CallingCardMediaButton(
    icon: dev.alenajam.opendialer.core.common.ui.IconSource,
    label: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(60.dp)
                .semantics { contentDescription = description },
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CallingCardContactPickerSheet(
    onDismiss: () -> Unit,
    onContactSelected: (CallingCardContact) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hasPermission by remember {
        mutableStateOf(PermissionUtils.hasSearchPermission(context))
    }
    var query by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    val contacts = remember(hasPermission) {
        if (hasPermission) loadCallingCardContacts(context) else emptyList()
    }
    val filtered = remember(contacts, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            contacts
        } else {
            contacts.filter { contact ->
                contact.name.contains(trimmed, ignoreCase = true) ||
                    contact.number.contains(trimmed)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.calling_card_contact_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            when {
                !hasPermission -> {
                    Text(
                        text = stringResource(R.string.calling_card_contacts_permission_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.calling_card_contacts_permission_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                        shape = ExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.calling_card_contacts_permission_action),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }

                contacts.isEmpty() -> {
                    CallingCardPickerMessage(
                        title = stringResource(R.string.calling_card_no_contacts_title),
                        description = stringResource(R.string.calling_card_no_contacts_description),
                    )
                }

                else -> {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(stringResource(R.string.calling_card_contact_search_placeholder))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    if (filtered.isEmpty()) {
                        CallingCardPickerMessage(
                            title = stringResource(R.string.calling_card_no_search_results),
                            description = null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                        ) {
                            items(items = filtered, key = { it.id }) { contact ->
                                CallingCardPickerRow(
                                    contact = contact,
                                    onClick = { onContactSelected(contact) },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CallingCardPickerRow(
    contact: CallingCardContact,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ScallopedAvatar(
                name = contact.name,
                photoUri = contact.photoUri,
                size = 44.dp,
                initialTextStyle = MaterialTheme.typography.titleMedium,
                isActive = false,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = contact.number,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CallingCardPickerMessage(title: String, description: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CallingCardStylePanel(
    config: CallingCardConfig,
    onFontSelected: (CallingCardFont) -> Unit,
    onColorSelected: (CallingCardTextColor) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.calling_card_style_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.calling_card_style_font),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CallingCardFont.entries.forEach { font ->
                    CallingCardFontOption(
                        font = font,
                        selected = font == config.font,
                        onClick = { onFontSelected(font) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.calling_card_style_color),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CallingCardTextColor.entries.forEach { option ->
                    CallingCardColorOption(
                        option = option,
                        selected = option == config.textColor,
                        onClick = { onColorSelected(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CallingCardFontOption(
    font: CallingCardFont,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(font.labelRes)
    val description = stringResource(R.string.calling_card_font_option_description, label)
    val selectedState = stringResource(R.string.calling_card_option_selected)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(52.dp)
            .semantics {
                contentDescription = description
                role = Role.RadioButton
                if (selected) stateDescription = selectedState
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.calling_card_font_glyph),
                style = font.applyTo(MaterialTheme.typography.titleLarge),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CallingCardColorOption(
    option: CallingCardTextColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val icons = LocalAppIcons.current
    val label = stringResource(option.labelRes)
    val description = stringResource(R.string.calling_card_color_option_description, label)
    val selectedState = stringResource(R.string.calling_card_option_selected)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = option.color,
        contentColor = if (option.prefersDarkForeground) Color.Black else Color.White,
        border = BorderStroke(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant,
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(44.dp)
            .semantics {
                contentDescription = description
                role = Role.RadioButton
                if (selected) stateDescription = selectedState
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                AppIcon(
                    icon = icons.check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
