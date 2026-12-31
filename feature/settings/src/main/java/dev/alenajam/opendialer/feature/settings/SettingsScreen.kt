package dev.alenajam.opendialer.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.provider.BlockedNumberContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.animateListEntry
import dev.alenajam.opendialer.core.common.ui.animateSettingsEntrance
import dev.alenajam.opendialer.core.common.ui.settingsMotionBlur
import dev.alenajam.opendialer.core.common.ui.settingsScrollHaptics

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
    onOpenSubpage: (String, String?) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val icons = LocalAppIcons.current
    var updateChecksEnabled by remember {
        mutableStateOf(SharedPreferenceHelper.isUpdateCheckEnabled(context))
    }
    var showCallScreening by remember { mutableStateOf(false) }
    var showAvatarShapePicker by remember { mutableStateOf(false) }
    val searchState = rememberTextFieldState()
    // Hidden development entry point: the editor stays out of Settings until the title is
    // tapped five times, and the route still requires a valid test key.
    var titleTapCount by remember { mutableIntStateOf(0) }

    val canManageBlockedNumbers = remember(context) {
        BlockedNumberContract.canCurrentUserBlockNumbers(context)
    }
    val appName = stringResource(R.string.app_name)
    val categoryInterface = stringResource(R.string.settings_category_interface)
    val categoryCallManagement = stringResource(R.string.settings_category_call_management)
    val categoryPersonalization = stringResource(R.string.settings_category_personalization)
    val categorySystemSupport = stringResource(R.string.settings_category_system_support)
    val categoryUpdates = stringResource(R.string.update_checks)

    val displayOptionsTitle = stringResource(R.string.display_options)
    val displayOptionsDescription = stringResource(R.string.display_options_description, appName)
    val callScreeningTitle = stringResource(R.string.call_screening)
    val callScreeningDescription = stringResource(R.string.call_screening_description)
    val manageBlockedNumbersTitle = stringResource(R.string.manageBlockedNumbers)
    val manageBlockedNumbersDescription = stringResource(R.string.manage_blocked_numbers_description)
    val quickResponsesTitle = stringResource(R.string.customize_quick_responses)
    val quickResponsesDescription = stringResource(R.string.customize_quick_responses_description)
    val avatarShapeTitle = stringResource(R.string.contact_avatar_shape)
    val avatarShapeDescription = stringResource(R.string.contact_avatar_shape_description)
    val callCustomizationTitle = stringResource(R.string.call_customization)
    val callCustomizationDescription = stringResource(R.string.call_customization_description)
    val relaunchOnboardingTitle = stringResource(R.string.relaunch_onboarding)
    val relaunchOnboardingDescription = stringResource(R.string.relaunch_onboarding_description)
    val checkForUpdatesTitle = stringResource(R.string.check_for_updates)
    val checkForUpdatesDescription = stringResource(R.string.check_for_updates_description)

    val categories = remember(
        categoryInterface,
        categoryCallManagement,
        categoryPersonalization,
        categorySystemSupport,
        categoryUpdates,
        displayOptionsTitle,
        displayOptionsDescription,
        callScreeningTitle,
        callScreeningDescription,
        manageBlockedNumbersTitle,
        manageBlockedNumbersDescription,
        quickResponsesTitle,
        quickResponsesDescription,
        avatarShapeTitle,
        avatarShapeDescription,
        callCustomizationTitle,
        callCustomizationDescription,
        relaunchOnboardingTitle,
        relaunchOnboardingDescription,
        checkForUpdatesTitle,
        checkForUpdatesDescription,
        canManageBlockedNumbers,
        updateChecksEnabled,
        icons,
        onOpenDisplayOptions,
        onOpenQuickResponses,
        onOpenCallCustomization,
        onOpenOnboarding,
    ) {
        listOf(
            SettingsCategory(
                key = "interface",
                title = categoryInterface,
                items = listOf(
                    SettingsListItem(
                        key = "display_options",
                        title = displayOptionsTitle,
                        description = displayOptionsDescription,
                        icon = icons.displayOptions,
                        badgeTone = SettingsBadgeTone.PRIMARY,
                        onClick = onOpenDisplayOptions,
                    ),
                ),
            ),
            SettingsCategory(
                key = "call_management",
                title = categoryCallManagement,
                items = buildList {
                    add(
                        SettingsListItem(
                            key = "call_screening",
                            title = callScreeningTitle,
                            description = callScreeningDescription,
                            icon = icons.callScreening,
                            badgeTone = SettingsBadgeTone.SECONDARY,
                            onClick = { showCallScreening = true },
                        ),
                    )
                    if (canManageBlockedNumbers) {
                        add(
                            SettingsListItem(
                                key = "blocked_numbers",
                                title = manageBlockedNumbersTitle,
                                description = manageBlockedNumbersDescription,
                                icon = icons.blockedNumbers,
                                badgeTone = SettingsBadgeTone.SECONDARY,
                                onClick = { openSystemBlockedNumbers(context) },
                            ),
                        )
                    }
                    add(
                        SettingsListItem(
                            key = "quick_responses",
                            title = quickResponsesTitle,
                            description = quickResponsesDescription,
                            icon = icons.messageEdit,
                            badgeTone = SettingsBadgeTone.SECONDARY,
                            onClick = onOpenQuickResponses,
                        ),
                    )
                },
            ),
            SettingsCategory(
                key = "personalization",
                title = categoryPersonalization,
                items = listOf(
                    SettingsListItem(
                        key = "avatar_shape",
                        title = avatarShapeTitle,
                        description = avatarShapeDescription,
                        icon = icons.avatarShape,
                        badgeTone = SettingsBadgeTone.TERTIARY,
                        onClick = { showAvatarShapePicker = true },
                    ),
                    SettingsListItem(
                        key = "call_customization",
                        title = callCustomizationTitle,
                        description = callCustomizationDescription,
                        icon = icons.callSparkle,
                        badgeTone = SettingsBadgeTone.TERTIARY,
                        onClick = onOpenCallCustomization,
                    ),
                ),
            ),
            SettingsCategory(
                key = "system_support",
                title = categorySystemSupport,
                items = listOf(
                    SettingsListItem(
                        key = "relaunch_onboarding",
                        title = relaunchOnboardingTitle,
                        description = relaunchOnboardingDescription,
                        icon = icons.relaunch,
                        badgeTone = SettingsBadgeTone.PRIMARY,
                        onClick = onOpenOnboarding,
                    ),
                ),
            ),
            SettingsCategory(
                key = "updates",
                title = categoryUpdates,
                items = emptyList(),
                toggles = listOf(
                    SettingsToggleItem(
                        key = "update_checks",
                        title = checkForUpdatesTitle,
                        description = checkForUpdatesDescription,
                        icon = icons.systemUpdate,
                        checked = updateChecksEnabled,
                        badgeTone = SettingsBadgeTone.PRIMARY,
                        onCheckedChange = { enabled ->
                            updateChecksEnabled = enabled
                            SharedPreferenceHelper.setUpdateCheckEnabled(context, enabled)
                        },
                    ),
                ),
            ),
        )
    }

    val extensionItems = remember(subpages, icons, onOpenSubpage) {
        subpages.mapNotNull { page ->
            if (!page.visibleInSettings) return@mapNotNull null
            SettingsListItem(
                key = "subpage_${page.id}",
                title = page.title,
                description = page.description,
                icon = icons.settings,
                badgeTone = SettingsBadgeTone.SECONDARY,
                onClick = { onOpenSubpage(page.id, null) },
            )
        }
    }

    val query by remember(searchState) { derivedStateOf { searchState.text.toString().trim() } }
    val visibleCategories by remember(categories) {
        derivedStateOf {
            categories.mapNotNull { category ->
                val matchingItems = category.items.matchingQuery(query)
                val matchingToggles = category.toggles.matchingToggleQuery(query)
                if (matchingItems.isEmpty() && matchingToggles.isEmpty()) {
                    null
                } else {
                    category.copy(items = matchingItems, toggles = matchingToggles)
                }
            }
        }
    }
    val visibleExtensionItems by remember(extensionItems) {
        derivedStateOf { extensionItems.matchingQuery(query) }
    }
    val hasNoResults by remember {
        derivedStateOf {
            query.isNotEmpty() && visibleCategories.isEmpty() && visibleExtensionItems.isEmpty()
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .settingsMotionBlur(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_settings_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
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
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().settingsScrollHaptics(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = navBarBottomPadding + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "search_bar", contentType = "search") {
                SettingsSearchBar(
                    state = searchState,
                    modifier = Modifier
                        .then(animateListEntry())
                        .animateSettingsEntrance(0),
                )
            }

            itemsIndexed(
                items = visibleCategories,
                key = { _, category -> category.key },
                contentType = { _, _ -> "category" },
            ) { index, category ->
                SettingsCategoryCard(
                    category = category,
                    modifier = Modifier
                        .then(animateListEntry())
                        .animateSettingsEntrance((index + 1) * 40),
                )
            }

            if (visibleExtensionItems.isNotEmpty()) {
                item(key = "extensions", contentType = "category") {
                    SettingsCategoryCard(
                        category = SettingsCategory(
                            key = "extensions",
                            title = appName,
                            items = visibleExtensionItems,
                        ),
                        modifier = Modifier
                            .then(animateListEntry())
                            .animateSettingsEntrance((visibleCategories.size + 1) * 40),
                    )
                }
            }

            if (hasNoResults) {
                item(key = "no_results", contentType = "empty") {
                    Text(
                        text = stringResource(R.string.settings_search_no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                    )
                }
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

private fun openSystemBlockedNumbers(context: Context) {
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
            Toast.LENGTH_SHORT,
        ).show()
    }
}

/** Case-insensitive title/description filter used by the settings search field. */
private fun List<SettingsListItem>.matchingQuery(query: String): List<SettingsListItem> {
    if (query.isEmpty()) return this
    return filter { item ->
        item.title.contains(query, ignoreCase = true) ||
            item.description?.contains(query, ignoreCase = true) == true
    }
}

/** Case-insensitive title/description filter for toggle rows inside settings cards. */
private fun List<SettingsToggleItem>.matchingToggleQuery(query: String): List<SettingsToggleItem> {
    if (query.isEmpty()) return this
    return filter { item ->
        item.title.contains(query, ignoreCase = true) ||
            item.description?.contains(query, ignoreCase = true) == true
    }
}

@Composable
private fun SettingsSearchBar(state: TextFieldState, modifier: Modifier = Modifier) {
    val icons = LocalAppIcons.current
    val hasQuery by remember(state) { derivedStateOf { state.text.isNotEmpty() } }
    TextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.settings_search_placeholder)) },
        leadingIcon = {
            AppIcon(
                icon = icons.search,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        },
        trailingIcon = if (hasQuery) {
            {
                IconButton(onClick = { state.clearText() }) {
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
        lineLimits = TextFieldLineLimits.SingleLine,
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
