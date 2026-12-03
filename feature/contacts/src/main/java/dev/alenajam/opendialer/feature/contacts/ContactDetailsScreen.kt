package dev.alenajam.opendialer.feature.contacts

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppIcons
import dev.alenajam.opendialer.core.common.ui.AppProviders
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalAppThemeExtension
import dev.alenajam.opendialer.core.common.ui.LocalInCallScreen
import dev.alenajam.opendialer.core.common.ui.expressiveButtonShape
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class ContactDetailsRoute(val contactId: Int)

data class ContactDetailsCallbacks(
    val onNavigateBack: () -> Unit,
    val onEditClick: () -> Unit,
    val onShareClick: () -> Unit,
    val onCallClick: () -> Unit,
    val onMessageClick: () -> Unit,
    val onVideoClick: () -> Unit,
    val onEmailClick: () -> Unit,
    val onHelpClick: () -> Unit,
    val onBlockToggleClick: () -> Unit,
    val onSpamToggleClick: () -> Unit,
)

@Composable
fun ContactDetailsScreen(
    contactId: Int,
    onNavigateBack: () -> Unit,
    viewModel: ContactDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val primaryNumber = state.phoneNumbers.firstOrNull().orEmpty()
    // Preserve the app's injected icons and in-call overlay while this screen opts into
    // Material You dynamic color, matching the in-call experience.
    val icons = LocalAppIcons.current
    val themeExtension = LocalAppThemeExtension.current
    val inCallScreen = LocalInCallScreen.current

    val callbacks = ContactDetailsCallbacks(
        onNavigateBack = onNavigateBack,
        onEditClick = { ContactDetailsActions.edit(context, contactId) },
        onShareClick = { ContactDetailsActions.share(context, contactId) },
        onCallClick = { ContactDetailsActions.call(context, primaryNumber) },
        onMessageClick = { ContactDetailsActions.text(context, primaryNumber) },
        onVideoClick = { ContactDetailsActions.video(context, primaryNumber) },
        onEmailClick = { ContactDetailsActions.email(context, state.email.orEmpty()) },
        onHelpClick = { ContactDetailsActions.help(context) },
        onBlockToggleClick = {
            state.phoneNumbers.firstOrNull()?.let(viewModel::toggleBlock)
        },
        onSpamToggleClick = {
            state.phoneNumbers.firstOrNull()?.let(viewModel::toggleSpam)
        },
    )

    AppProviders(
        icons = icons,
        themeExtension = themeExtension,
        inCallScreen = inCallScreen,
    ) {
        ContactDetailsContent(state = state, callbacks = callbacks)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactDetailsContent(
    state: ContactDetailsUiState,
    callbacks: ContactDetailsCallbacks,
    modifier: Modifier = Modifier,
) {
    val icons = LocalAppIcons.current
    val displayName = state.name.ifBlank {
        stringResource(R.string.contact_details_unknown_contact)
    }
    val hasPhoneNumber = state.phoneNumbers.firstOrNull()?.isNotBlank() == true
    var showScreeningMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                title = {},
                navigationIcon = {
                    ExpressiveIconButton(onClick = callbacks.onNavigateBack) {
                        AppIcon(
                            icon = icons.arrowLeft,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    ExpressiveIconButton(onClick = callbacks.onEditClick) {
                        AppIcon(
                            icon = icons.edit,
                            contentDescription = stringResource(R.string.contact_details_edit),
                        )
                    }
                    ExpressiveIconButton(onClick = callbacks.onShareClick) {
                        AppIcon(
                            icon = icons.share,
                            contentDescription = stringResource(R.string.share_contact),
                        )
                    }
                    if (hasPhoneNumber) {
                        Box {
                            ExpressiveIconButton(onClick = { showScreeningMenu = true }) {
                                AppIcon(
                                    icon = icons.more,
                                    contentDescription = stringResource(
                                        R.string.contact_details_more_options
                                    ),
                                )
                            }
                            DropdownMenu(
                                expanded = showScreeningMenu,
                                onDismissRequest = { showScreeningMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (state.isBlocked) {
                                                    R.string.contact_details_unblock
                                                } else {
                                                    R.string.contact_details_block
                                                }
                                            )
                                        )
                                    },
                                    onClick = {
                                        showScreeningMenu = false
                                        callbacks.onBlockToggleClick()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (state.isSpam) {
                                                    R.string.contact_details_not_spam
                                                } else {
                                                    R.string.contact_details_mark_spam
                                                }
                                            )
                                        )
                                    },
                                    onClick = {
                                        showScreeningMenu = false
                                        callbacks.onSpamToggleClick()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            ContactHeroAvatar(name = displayName, photoUri = state.photoUri)
            Spacer(modifier = Modifier.height(12.dp))
            ContactBadge(isProfile = state.isProfile)
            if (state.isBlocked || state.isSpam) {
                Spacer(modifier = Modifier.height(8.dp))
                ContactScreeningBadge(isBlocked = state.isBlocked, isSpam = state.isSpam)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(28.dp))
            QuickActionRow(state = state, callbacks = callbacks)
            Spacer(modifier = Modifier.height(28.dp))
            ContactDetailsCard(state = state, callbacks = callbacks)
            Spacer(modifier = Modifier.height(24.dp))
            ExpressiveTextButton(onClick = callbacks.onHelpClick) {
                AppIcon(
                    icon = icons.help,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.contact_details_help_feedback),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ContactHeroAvatar(
    name: String,
    photoUri: String?,
) {
    Box(
        modifier = Modifier
            .size(144.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!photoUri.isNullOrBlank()) {
            val context = LocalContext.current
            val sizePx = with(LocalDensity.current) { 144.dp.roundToPx() }
            val request = remember(context, photoUri, sizePx) {
                ImageRequest.Builder(context)
                    .data(photoUri)
                    .size(sizePx)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initial = name.trim().take(1).uppercase(Locale.ROOT)
            if (initial.isEmpty()) {
                AppIcon(
                    icon = LocalAppIcons.current.person,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ContactBadge(isProfile: Boolean) {
    val label = if (isProfile) {
        stringResource(R.string.your_info)
    } else {
        stringResource(R.string.contact_details_mobile)
    }
    Surface(
        shape = ExpressiveShapes.pill,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            AppIcon(
                icon = LocalAppIcons.current.info,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun ContactScreeningBadge(isBlocked: Boolean, isSpam: Boolean) {
    val icons = LocalAppIcons.current
    Surface(
        shape = ExpressiveShapes.pill,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            AppIcon(
                icon = if (isBlocked) icons.block else icons.spam,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(
                    if (isBlocked) {
                        R.string.contact_details_blocked_badge
                    } else {
                        R.string.contact_details_spam_badge
                    }
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    state: ContactDetailsUiState,
    callbacks: ContactDetailsCallbacks,
) {
    val icons = LocalAppIcons.current
    val hasNumber = state.phoneNumbers.firstOrNull().orEmpty().isNotBlank()
    val hasEmail = !state.email.isNullOrBlank()
    val actions = listOf(
        ContactQuickAction(
            icon = icons.phone,
            label = stringResource(R.string.contact_details_call),
            enabled = hasNumber,
            onClick = callbacks.onCallClick,
        ),
        ContactQuickAction(
            icon = icons.message,
            label = stringResource(R.string.contact_details_text),
            enabled = hasNumber,
            onClick = callbacks.onMessageClick,
        ),
        ContactQuickAction(
            icon = icons.video,
            label = stringResource(R.string.contact_details_video),
            enabled = hasNumber,
            onClick = callbacks.onVideoClick,
        ),
        ContactQuickAction(
            icon = icons.email,
            label = stringResource(R.string.contact_details_email),
            enabled = hasEmail,
            onClick = callbacks.onEmailClick,
        ),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.forEach { action ->
            QuickActionButton(action = action, modifier = Modifier.weight(1f))
        }
    }
}

private data class ContactQuickAction(
    val icon: IconSource,
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionButton(
    action: ContactQuickAction,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = action.onClick,
            enabled = action.enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .expressivePressScale(interactionSource, pressedScale = 0.94f),
            interactionSource = interactionSource,
            shape = expressiveButtonShape(
                interactionSource = interactionSource,
                defaultRadius = 28.dp,
                pressedRadius = 20.dp,
            ),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(
                    icon = action.icon,
                    contentDescription = action.label,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ContactDetailsCard(
    state: ContactDetailsUiState,
    callbacks: ContactDetailsCallbacks,
) {
    val primaryNumber = state.phoneNumbers.firstOrNull().orEmpty()
    val email = state.email?.takeIf { it.isNotBlank() }
    val icons = LocalAppIcons.current
    val mobileLabel = stringResource(R.string.contact_details_mobile)
    val deviceLabel = stringResource(R.string.contact_details_this_device)
    val phoneSubtitle = stringResource(
        R.string.contact_details_detail_subtitle,
        mobileLabel,
        deviceLabel,
    )
    val emailSource = stringResource(R.string.contact_details_email_source)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (primaryNumber.isNotBlank()) {
                PhoneDetailRow(
                    number = primaryNumber,
                    subtitle = phoneSubtitle,
                    icon = icons.phone,
                    videoIcon = icons.video,
                    messageIcon = icons.message,
                    onCallClick = callbacks.onCallClick,
                    onVideoClick = callbacks.onVideoClick,
                    onMessageClick = callbacks.onMessageClick,
                )
            }
            if (email != null) {
                if (primaryNumber.isNotBlank()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                DetailInfoRow(
                    icon = icons.email,
                    value = email,
                    subtitle = emailSource,
                    onClick = callbacks.onEmailClick,
                    trailingContent = null,
                )
            }
            if (primaryNumber.isBlank() && email == null) {
                Text(
                    text = stringResource(R.string.contact_details_no_details),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PhoneDetailRow(
    number: String,
    subtitle: String,
    icon: IconSource,
    videoIcon: IconSource,
    messageIcon: IconSource,
    onCallClick: () -> Unit,
    onVideoClick: () -> Unit,
    onMessageClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DetailInfoRow(
            icon = icon,
            value = number,
            subtitle = subtitle,
            onClick = onCallClick,
            trailingContent = null,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(4.dp))
        ExpressiveIconButton(onClick = onVideoClick) {
            AppIcon(
                icon = videoIcon,
                contentDescription = stringResource(R.string.contact_details_video),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        ExpressiveIconButton(onClick = onMessageClick) {
            AppIcon(
                icon = messageIcon,
                contentDescription = stringResource(R.string.message_contact),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: IconSource,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            trailingContent?.invoke()
        }
    }
}

@Composable
private fun ContactDetailsPreviewContent() {
    AppProviders {
        ContactDetailsContent(
            state = ContactDetailsUiState(
                name = stringResource(R.string.contact_details_name),
                phoneNumbers = listOf(stringResource(R.string.contact_details_sample_phone)),
                email = stringResource(R.string.contact_details_sample_email),
            ),
            callbacks = ContactDetailsCallbacks(
                onNavigateBack = {},
                onEditClick = {},
                onShareClick = {},
                onCallClick = {},
                onMessageClick = {},
                onVideoClick = {},
                onEmailClick = {},
                onHelpClick = {},
                onBlockToggleClick = {},
                onSpamToggleClick = {},
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ContactDetailsPreview() {
    ContactDetailsPreviewContent()
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ContactDetailsDarkPreview() {
    ContactDetailsPreviewContent()
}
