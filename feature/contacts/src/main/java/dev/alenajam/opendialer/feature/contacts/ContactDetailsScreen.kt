package dev.alenajam.opendialer.feature.contacts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.alenajam.opendialer.core.common.CommonUtils
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppIcons
import dev.alenajam.opendialer.core.common.ui.ContactAvatar
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.ScallopedCircleShape
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.core.common.ui.expressiveButtonShape
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import kotlinx.serialization.Serializable
import kotlin.math.min

/**
 * Screen roles derived from the Google Contacts Material You reference. They are grouped here
 * so the lavender identity stays consistent instead of being scattered through the composables.
 */
private object ContactDetailsPalette {
    val background = Color(0xFFF7F5FA)
    val card = Color(0xFFEFEDF4)
    val action = Color(0xFFE8E1F2)
    val chipBorder = Color(0xFFE3E1EC)
    val avatarOuter = Color(0xFF1A3B47)
    val avatarInner = Color(0xFF123A5C)
    val markGreen = Color(0xFF8BC34A)
    val markYellow = Color(0xFFF4C542)
    val markBlue = Color(0xFF3F7FD1)
}

@Serializable
data class ContactDetailsRoute(val contactId: Int)

data class ContactDetailsCallbacks(
    val onNavigateBack: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onEdit: () -> Unit,
    val onShare: () -> Unit,
    val onCopyNumber: () -> Unit,
    val onCall: () -> Unit,
    val onText: () -> Unit,
    val onVideo: () -> Unit,
    val onEmail: () -> Unit,
    val onDirections: (String) -> Unit,
    val onCopyWeather: (String) -> Unit,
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
    val callbacks = ContactDetailsCallbacks(
        onNavigateBack = onNavigateBack,
        onToggleFavorite = viewModel::toggleFavorite,
        onEdit = { ContactDetailsActions.edit(context, contactId) },
        onShare = { ContactDetailsActions.share(context, contactId) },
        onCopyNumber = { CommonUtils.copyToClipobard(context, primaryNumber) },
        onCall = { ContactDetailsActions.call(context, primaryNumber) },
        onText = { ContactDetailsActions.text(context, primaryNumber) },
        onVideo = { ContactDetailsActions.video(context, primaryNumber) },
        onEmail = { ContactDetailsActions.email(context, state.email.orEmpty()) },
        onDirections = { query -> ContactDetailsActions.directions(context, query) },
        onCopyWeather = { summary -> CommonUtils.copyToClipobard(context, summary) },
    )

    ContactDetailsContent(state = state, callbacks = callbacks)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactDetailsContent(
    state: ContactDetailsUiState,
    callbacks: ContactDetailsCallbacks,
    modifier: Modifier = Modifier,
    city: String? = null,
    localTime: String? = null,
    temperature: Int = 21,
) {
    val icons = LocalAppIcons.current
    val resolvedCity = city ?: stringResource(R.string.contact_details_city)
    val resolvedTime = localTime ?: stringResource(R.string.contact_details_sample_time)
    val formattedTemperature = stringResource(R.string.contact_details_temperature, temperature)
    val weatherSummary = stringResource(
        R.string.contact_details_weather_description,
        formattedTemperature
    )
    val displayName = state.name.ifBlank {
        stringResource(R.string.contact_details_unknown_contact)
    }

    var contactMenuExpanded by remember { mutableStateOf(false) }
    var weatherMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = ContactDetailsPalette.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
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
                    ExpressiveIconButton(onClick = callbacks.onEdit) {
                        AppIcon(
                            icon = icons.edit,
                            contentDescription = stringResource(R.string.contact_details_edit),
                        )
                    }
                    ExpressiveIconButton(onClick = callbacks.onToggleFavorite) {
                        AppIcon(
                            icon = if (state.starred) icons.favorite else icons.favoriteBorder,
                            contentDescription = stringResource(
                                if (state.starred) {
                                    R.string.contact_details_remove_favorite
                                } else {
                                    R.string.contact_details_add_favorite
                                }
                            ),
                        )
                    }
                    Box {
                        ExpressiveIconButton(onClick = { contactMenuExpanded = true }) {
                            AppIcon(
                                icon = icons.more,
                                contentDescription = stringResource(R.string.contact_details_more_options),
                            )
                        }
                        DropdownMenu(
                            expanded = contactMenuExpanded,
                            onDismissRequest = { contactMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.contact_details_share)) },
                                onClick = {
                                    contactMenuExpanded = false
                                    callbacks.onShare()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.contact_details_copy_number)) },
                                onClick = {
                                    contactMenuExpanded = false
                                    callbacks.onCopyNumber()
                                },
                            )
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
            ContactDetailsAvatar(name = displayName, photoUri = state.photoUri)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            EmergencyBadge()
            Spacer(modifier = Modifier.height(28.dp))
            QuickActionRow(
                icons = icons,
                onCall = callbacks.onCall,
                onText = callbacks.onText,
                onVideo = callbacks.onVideo,
                onEmail = callbacks.onEmail,
                onDirections = { callbacks.onDirections(resolvedCity) },
            )
            Spacer(modifier = Modifier.height(24.dp))
            WeatherCard(
                header = stringResource(
                    R.string.contact_details_local_time,
                    resolvedCity,
                    resolvedTime
                ),
                temperature = formattedTemperature,
                description = weatherSummary,
                weatherMenuExpanded = weatherMenuExpanded,
                onWeatherMenuToggle = { weatherMenuExpanded = it },
                onCopyWeather = { callbacks.onCopyWeather(weatherSummary) },
            )
            if (state.phoneNumbers.isNotEmpty() || state.email != null) {
                Spacer(modifier = Modifier.height(16.dp))
                ContactInfoCard(
                    state = state,
                    onCall = callbacks.onCall,
                    onEmail = callbacks.onEmail,
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ContactDetailsAvatar(
    name: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
) {
    val sampleName = stringResource(R.string.contact_details_name)
    val hasPhoto = !photoUri.isNullOrBlank()
    val usesSampleMark = !hasPhoto && name.equals(sampleName, ignoreCase = true)

    Box(
        modifier = modifier
            .size(132.dp)
            .clip(ScallopedCircleShape(lobes = 20, amplitude = 0.04f))
            .background(ContactDetailsPalette.avatarOuter),
        contentAlignment = Alignment.Center,
    ) {
        if (usesSampleMark) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(ContactDetailsPalette.avatarInner),
                contentAlignment = Alignment.Center,
            ) {
                GeometricNMark(modifier = Modifier.size(84.dp))
            }
        } else {
            ContactAvatar(
                name = name,
                photoUri = photoUri,
                colorKey = contactAvatarColorKey(name),
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun GeometricNMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val scale = min(size.width, size.height) / 100f
        fun polygon(vararg coordinates: Float): Path = Path().apply {
            moveTo(coordinates[0] * scale, coordinates[1] * scale)
            for (index in 2 until coordinates.size step 2) {
                lineTo(coordinates[index] * scale, coordinates[index + 1] * scale)
            }
            close()
        }

        drawPath(
            path = polygon(20f, 26f, 34f, 26f, 34f, 74f, 20f, 74f),
            color = ContactDetailsPalette.markGreen,
        )
        drawPath(
            path = polygon(34f, 26f, 48f, 26f, 80f, 74f, 64f, 74f),
            color = ContactDetailsPalette.markYellow,
        )
        drawPath(
            path = polygon(66f, 26f, 80f, 26f, 80f, 74f, 66f, 74f),
            color = ContactDetailsPalette.markBlue,
        )
    }
}

@Composable
private fun EmergencyBadge() {
    Surface(
        shape = ExpressiveShapes.pill,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = ContactDetailsPalette.chipBorder,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            AppIcon(
                icon = LocalAppIcons.current.emergency,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = stringResource(R.string.contact_details_emergency_contact),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    icons: AppIcons,
    onCall: () -> Unit,
    onText: () -> Unit,
    onVideo: () -> Unit,
    onEmail: () -> Unit,
    onDirections: () -> Unit,
) {
    val actions = listOf(
        ContactQuickAction(icons.phone, stringResource(R.string.contact_details_call), onCall),
        ContactQuickAction(icons.message, stringResource(R.string.contact_details_text), onText),
        ContactQuickAction(icons.video, stringResource(R.string.contact_details_video), onVideo),
        ContactQuickAction(icons.email, stringResource(R.string.contact_details_email), onEmail),
        ContactQuickAction(
            icons.directions,
            stringResource(R.string.contact_details_directions),
            onDirections,
        ),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        actions.forEach { action -> QuickActionButton(action = action) }
    }
}

private data class ContactQuickAction(
    val icon: IconSource,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionButton(action: ContactQuickAction) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = action.onClick,
        modifier = Modifier
            .width(64.dp)
            .expressivePressScale(interactionSource, pressedScale = 0.92f)
            .semantics(mergeDescendants = true) { contentDescription = action.label },
        interactionSource = interactionSource,
        shape = expressiveButtonShape(
            interactionSource = interactionSource,
            defaultRadius = 32.dp,
            pressedRadius = 22.dp,
        ),
        color = ContactDetailsPalette.action,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    icon = action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherCard(
    header: String,
    temperature: String,
    description: String,
    weatherMenuExpanded: Boolean,
    onWeatherMenuToggle: (Boolean) -> Unit,
    onCopyWeather: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        colors = CardDefaults.cardColors(containerColor = ContactDetailsPalette.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = header,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    ExpressiveIconButton(onClick = { onWeatherMenuToggle(true) }) {
                        AppIcon(
                            icon = LocalAppIcons.current.more,
                            contentDescription = stringResource(R.string.contact_details_weather_options),
                        )
                    }
                    DropdownMenu(
                        expanded = weatherMenuExpanded,
                        onDismissRequest = { onWeatherMenuToggle(false) },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.contact_details_copy_weather)) },
                            onClick = {
                                onWeatherMenuToggle(false)
                                onCopyWeather()
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = temperature,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppIcon(
                    icon = LocalAppIcons.current.weather,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ContactInfoCard(
    state: ContactDetailsUiState,
    onCall: () -> Unit,
    onEmail: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        colors = CardDefaults.cardColors(containerColor = ContactDetailsPalette.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.contact_details_info),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            state.phoneNumbers.forEach { number ->
                InfoRow(
                    icon = LocalAppIcons.current.phone,
                    label = stringResource(R.string.contact_details_phone),
                    value = number,
                    onClick = onCall,
                )
            }
            state.email?.let { email ->
                InfoRow(
                    icon = LocalAppIcons.current.email,
                    label = stringResource(R.string.contact_details_email),
                    value = email,
                    onClick = onEmail,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: IconSource,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = ContactDetailsPalette.action,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContactDetailsPreview() {
    ContactDetailsContent(
        state = ContactDetailsUiState(
            name = stringResource(R.string.contact_details_name),
            starred = true,
            phoneNumbers = listOf(stringResource(R.string.contact_details_sample_phone)),
            email = stringResource(R.string.contact_details_sample_email),
        ),
        callbacks = ContactDetailsCallbacks(
            onNavigateBack = {},
            onToggleFavorite = {},
            onEdit = {},
            onShare = {},
            onCopyNumber = {},
            onCall = {},
            onText = {},
            onVideo = {},
            onEmail = {},
            onDirections = {},
            onCopyWeather = {},
        ),
    )
}
