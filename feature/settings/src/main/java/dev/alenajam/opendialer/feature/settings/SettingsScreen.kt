package dev.alenajam.opendialer.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.provider.BlockedNumberContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.copy
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenQuickResponses: () -> Unit = {},
    onOpenDisplayOptions: () -> Unit = {},
    onOpenCallCustomization: () -> Unit = {},
    onOpenCallingCard: () -> Unit = {},
    onOpenOnboarding: () -> Unit = {},
    subpages: List<SettingsSubpage> = emptyList(),
    onOpenSubpage: (String, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    var updateChecksEnabled by remember {
        mutableStateOf(SharedPreferenceHelper.isUpdateCheckEnabled(context))
    }
    var showCallScreening by remember { mutableStateOf(false) }
    var showAvatarShapePicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    // Hidden development entry point: the editor stays out of Settings until the title is
    // tapped five times, and the route still requires a valid test key.
    var titleTapCount by remember { mutableIntStateOf(0) }

    val canManageBlockedNumbers = BlockedNumberContract.canCurrentUserBlockNumbers(context)
    val appName = stringResource(R.string.app_name)
    val displayOptionsTitle = stringResource(R.string.display_options)
    val displayOptionsDescription = stringResource(R.string.display_options_description, appName)
    val quickResponsesTitle = stringResource(R.string.customize_quick_responses)
    val quickResponsesDescription = stringResource(R.string.customize_quick_responses_description)
    val manageBlockedNumbersTitle = stringResource(R.string.manageBlockedNumbers)
    val manageBlockedNumbersDescription = stringResource(R.string.manage_blocked_numbers_description)
    val callScreeningTitle = stringResource(R.string.call_screening)
    val callScreeningDescription = stringResource(R.string.call_screening_description)

    val categories = listOf(
        SettingsCategory(
            title = stringResource(R.string.settings_category_interface),
            items = listOf(
                SettingsListItem(
                    title = displayOptionsTitle,
                    description = displayOptionsDescription,
                    icon = icons.displayOptions,
                    onClick = onOpenDisplayOptions,
                )
            )
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_category_call_management),
            items = buildList {
                add(
                    SettingsListItem(
                        title = callScreeningTitle,
                        description = callScreeningDescription,
                        icon = icons.callScreening,
                        onClick = { showCallScreening = true },
                    )
                )
                if (canManageBlockedNumbers) {
                    add(
                        SettingsListItem(
                            title = manageBlockedNumbersTitle,
                            description = manageBlockedNumbersDescription,
                            icon = icons.blockedNumbers,
                            onClick = {
                                try {
                                    val telecomManager =
                                        context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                                    val intent = telecomManager?.createManageBlockedNumbersIntent()
                                        ?: throw ActivityNotFoundException()
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(
                                        context,
                                        R.string.manage_blocked_numbers_unavailable,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                        )
                    )
                }
                add(
                    SettingsListItem(
                        title = quickResponsesTitle,
                        description = quickResponsesDescription,
                        icon = icons.messageEdit,
                        onClick = onOpenQuickResponses,
                    )
                )
            }
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_category_personalization),
            items = listOf(
                SettingsListItem(
                    title = stringResource(R.string.contact_avatar_shape),
                    description = stringResource(R.string.contact_avatar_shape_description),
                    icon = icons.avatarShape,
                    onClick = { showAvatarShapePicker = true },
                ),
                SettingsListItem(
                    title = stringResource(R.string.call_customization),
                    description = stringResource(R.string.call_customization_description),
                    icon = icons.callSparkle,
                    onClick = onOpenCallCustomization,
                ),
            )
        ),
        SettingsCategory(
            title = stringResource(R.string.settings_category_system_support),
            items = listOf(
                SettingsListItem(
                    title = stringResource(R.string.relaunch_onboarding),
                    description = stringResource(R.string.relaunch_onboarding_description),
                    icon = icons.relaunch,
                    onClick = onOpenOnboarding,
                )
            )
        ),
    )

    val extensionItems = subpages.mapNotNull { page ->
        if (!page.visibleInSettings) return@mapNotNull null
        SettingsListItem(page.title, page.description, icons.settings) {
            onOpenSubpage(page.id, null)
        }
    }

    val query = searchQuery.trim()
    val visibleCategories = categories.mapNotNull { category ->
        val matchingItems = category.items.matchingQuery(query)
        if (matchingItems.isEmpty()) null else category.copy(items = matchingItems)
    }
    val visibleExtensionItems = extensionItems.matchingQuery(query)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_settings_title),
                        modifier = Modifier.pointerInput(onOpenCallingCard) {
                            detectTapGestures {
                                titleTapCount += 1
                                if (titleTapCount >= CALLING_CARD_UNLOCK_TAPS) {
                                    titleTapCount = 0
                                    onOpenCallingCard()
                                }
                            }
                        },
                    )
                },
                navigationIcon = {
                    ExpressiveIconButton(onClick = onNavigateBack) {
                        AppIcon(
                            icons.arrowLeft,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(
                    innerPadding.copy(
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
                )
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            SettingsSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
            )
            Spacer(Modifier.height(20.dp))
            visibleCategories.forEach { category ->
                SettingsCategoryCard(category = category)
                Spacer(Modifier.height(16.dp))
            }
            if (query.isNotEmpty() && visibleCategories.isEmpty() && visibleExtensionItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                )
            }
            if (query.isEmpty()) {
                UpdateChecksSection(
                    enabled = updateChecksEnabled,
                    onEnabledChange = { enabled ->
                        updateChecksEnabled = enabled
                        SharedPreferenceHelper.setUpdateCheckEnabled(context, enabled)
                    },
                )
                Spacer(Modifier.height(16.dp))
            }
            if (visibleExtensionItems.isNotEmpty()) {
                SettingsCategoryCard(
                    category = SettingsCategory(title = appName, items = visibleExtensionItems)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCallScreening) {
        CallScreeningBottomSheet(onDismissRequest = { showCallScreening = false })
    }

    if (showAvatarShapePicker) {
        AvatarShapePickerSheet(onDismiss = { showAvatarShapePicker = false })
    }
}

/** Number of taps on the Settings title that reveal the calling-card editor test entry. */
private const val CALLING_CARD_UNLOCK_TAPS = 5

/** Case-insensitive title/description filter used by the settings search field. */
private fun List<SettingsListItem>.matchingQuery(query: String): List<SettingsListItem> {
    if (query.isEmpty()) return this
    return filter { item ->
        item.title.contains(query, ignoreCase = true) ||
            item.description?.contains(query, ignoreCase = true) == true
    }
}

@Composable
private fun SettingsSearchBar(query: String, onQueryChange: (String) -> Unit) {
    val icons = LocalAppIcons.current
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.settings_search_placeholder)) },
        leadingIcon = {
            AppIcon(
                icon = icons.search,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    AppIcon(
                        icon = icons.close,
                        contentDescription = stringResource(R.string.settings_search_clear),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        } else {
            null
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
}

@Composable
private fun UpdateChecksSection(enabled: Boolean, onEnabledChange: (Boolean) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsCategoryHeader(title = stringResource(R.string.update_checks))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.check_for_updates),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.check_for_updates_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onEnabledChange)
            }
        }
    }
}
