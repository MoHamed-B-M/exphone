package dev.alenajam.opendialer.feature.appShell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ExpressiveMenuOption
import dev.alenajam.opendialer.core.common.ui.ExpressiveNavItem
import dev.alenajam.opendialer.core.common.ui.ExpressiveNavigationBar
import dev.alenajam.opendialer.core.common.ui.ExpressivePopupMenu
import dev.alenajam.opendialer.core.common.ui.ExpressiveSearchBar
import dev.alenajam.opendialer.core.common.ui.FloatingNavBarOverlayHeight
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalFloatingNavBarBottomPadding
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.LocalAnimationScale
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.LocalTransitionStyle
import dev.alenajam.opendialer.core.common.ui.MotionTransitionConfig
import dev.alenajam.opendialer.core.common.ui.tabContentTransform
import dev.alenajam.opendialer.feature.calls.CallsScreen
import dev.alenajam.opendialer.feature.contacts.ContactsScreen
import dev.alenajam.opendialer.feature.contacts.ContactRowTrailingContent
import dev.alenajam.opendialer.feature.contactsSearch.ContactsSearchScreen
import dev.alenajam.opendialer.feature.contactsSearch.ContactsTextSearchResults
import dev.alenajam.opendialer.feature.voicemail.VoicemailScreen

enum class HomeTab {
    HOME,
    KEYPAD,
    VOICEMAIL,
    CONTACTS,
    CUSTOM,
}

data class HomeNavigationItem(
    val label: @Composable () -> Unit,
    val icon: @Composable (selected: Boolean) -> Unit,
    val content: @Composable (onOpenSettingsSubpage: (String, String?) -> Unit) -> Unit,
)

data class HomeScreenConfiguration(
    val showVoicemailInNavigation: Boolean = false,
    val showVoicemailInOverflow: Boolean = true,
    val customNavigationItem: HomeNavigationItem? = null,
    val contactRowTrailingContent: ContactRowTrailingContent? = null,
)

private data class HomeNavEntry(
    val tab: HomeTab,
    val label: String,
    val icon: IconSource,
    val selectedIcon: IconSource,
)

@Composable
internal fun HomeScreen(
    onOpenDialpad: (String) -> Unit,
    onOpenHistory: (ids: List<Int>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onAddFavorite: () -> Unit = {},
    onOpenSettingsSubpage: (String, String?) -> Unit = { _, _ -> },
    onOpenVoicemail: () -> Unit = {},
    onOpenContact: (Int) -> Unit = {},
    configuration: HomeScreenConfiguration = HomeScreenConfiguration(),
) {
    var currentTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    val isSearchActive = searchQuery.isNotEmpty()
    // Text search only replaces the home and contacts lists. The keypad has its own query.
    val showSearchResults = isSearchActive &&
        (currentTab == HomeTab.HOME || currentTab == HomeTab.CONTACTS)
    val icons = LocalAppIcons.current

    BackHandler(enabled = isSearchActive || currentTab != HomeTab.HOME) {
        if (isSearchActive) {
            searchQuery = ""
        } else {
            currentTab = HomeTab.HOME
        }
    }

    val navEntries = buildList {
        add(
            HomeNavEntry(
                tab = HomeTab.HOME,
                label = stringResource(R.string.nav_home),
                icon = icons.recents,
                selectedIcon = icons.recentsSelected,
            )
        )
        add(
            HomeNavEntry(
                tab = HomeTab.KEYPAD,
                label = stringResource(R.string.nav_keypad),
                icon = icons.dialpad,
                selectedIcon = icons.dialpadActive,
            )
        )
        add(
            HomeNavEntry(
                tab = HomeTab.CONTACTS,
                label = stringResource(R.string.contacts),
                icon = icons.contacts,
                selectedIcon = icons.contactsSelected,
            )
        )
        if (configuration.showVoicemailInNavigation) {
            add(
                HomeNavEntry(
                    tab = HomeTab.VOICEMAIL,
                    label = stringResource(R.string.voicemail),
                    icon = icons.voicemail,
                    selectedIcon = icons.voicemailSelected,
                )
            )
        }
    }
    // Contacts occupies the old voicemail slot; voicemail remains available from the menu.
    val selectedEntryIndex = navEntries.indexOfFirst { it.tab == currentTab }

    fun selectTab(tab: HomeTab) {
        if (tab != HomeTab.HOME && tab != HomeTab.CONTACTS) searchQuery = ""
        currentTab = tab
    }

    val useFloatingNavBar = configuration.customNavigationItem == null
    val floatingNavBarBottomPadding = if (useFloatingNavBar) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            FloatingNavBarOverlayHeight
    } else {
        0.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (currentTab == HomeTab.HOME || currentTab == HomeTab.CONTACTS) {
                    HomeSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClear = { searchQuery = "" },
                        onBack = if (currentTab == HomeTab.CONTACTS) {
                            { currentTab = HomeTab.HOME }
                        } else {
                            null
                        },
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                        onOpenVoicemail = onOpenVoicemail,
                        showVoicemailInOverflow = configuration.showVoicemailInOverflow,
                        currentTab = currentTab,
                        onSelectTab = ::selectTab,
                    )
                }
            },
            bottomBar = {
                if (!useFloatingNavBar) {
                    LegacyNavigationBar(
                        entries = navEntries,
                        currentTab = currentTab,
                        customItem = configuration.customNavigationItem!!,
                        onTabSelected = {
                            if (it != HomeTab.HOME && it != HomeTab.CONTACTS) searchQuery = ""
                            currentTab = it
                        },
                    )
                }
            },
        ) { innerPadding ->
            val contentModifier = if (useFloatingNavBar) {
                Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            }
            CompositionLocalProvider(
                LocalFloatingNavBarBottomPadding provides floatingNavBarBottomPadding
            ) {
                Surface(modifier = contentModifier) {
                    if (showSearchResults) {
                        ContactsTextSearchResults(
                            query = searchQuery,
                            onOpenHistory = onOpenHistory,
                            onOpenContact = onOpenContact,
                        )
                    } else {
                        val motionConfig = MotionTransitionConfig(
                            reduceMotion = LocalReduceMotion.current,
                            animationScale = LocalAnimationScale.current,
                            transitionStyle = LocalTransitionStyle.current,
                        )
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                tabContentTransform(
                                    config = motionConfig,
                                    fromIndex = initialState.ordinal,
                                    toIndex = targetState.ordinal,
                                )
                            },
                            label = "home_tab_transition",
                            modifier = Modifier.fillMaxSize(),
                        ) { tab ->
                            when (tab) {
                                HomeTab.HOME -> CallsScreen(
                                    onOpenHistory = onOpenHistory,
                                    onOpenContacts = { currentTab = HomeTab.CONTACTS },
                                    onOpenContact = onOpenContact,
                                    onAddFavorite = onAddFavorite,
                                    onEditNumberBeforeCall = onOpenDialpad,
                                )
                                HomeTab.KEYPAD -> ContactsSearchScreen(
                                    onOpenHistory = onOpenHistory,
                                    embedded = true,
                                    onOpenContact = onOpenContact,
                                    onHideDialpad = { currentTab = HomeTab.HOME },
                                )
                                HomeTab.CONTACTS -> ContactsScreen(
                                    onOpenHistory = onOpenHistory,
                                    contactRowTrailingContent = configuration.contactRowTrailingContent,
                                    onOpenSettingsSubpage = onOpenSettingsSubpage,
                                    onOpenContact = onOpenContact,
                                )
                                HomeTab.VOICEMAIL -> VoicemailScreen()
                                HomeTab.CUSTOM -> configuration.customNavigationItem?.content(onOpenSettingsSubpage)
                            }
                        }
                    }
                }
            }
        }

        if (useFloatingNavBar) {
            ExpressiveNavigationBar(
                items = navEntries.map {
                    ExpressiveNavItem(
                        label = it.label,
                        icon = it.icon,
                        selectedIcon = it.selectedIcon,
                    )
                },
                selectedIndex = selectedEntryIndex,
                onSelected = { index ->
                    val tab = navEntries[index].tab
                    if (tab != HomeTab.HOME && tab != HomeTab.CONTACTS) searchQuery = ""
                    currentTab = tab
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(Color.Transparent),
            )
        }
    }
}

@Composable
private fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onBack: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenVoicemail: () -> Unit,
    showVoicemailInOverflow: Boolean,
    currentTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
) {
    val icons = LocalAppIcons.current
    val isSearchActive = query.isNotEmpty()
    var menuExpanded by remember { mutableStateOf(false) }
    val viewOptions = buildList {
        add(
            ExpressiveMenuOption(
                label = stringResource(R.string.recents),
                icon = icons.recents,
                selected = currentTab == HomeTab.HOME,
                onClick = { onSelectTab(HomeTab.HOME) },
            )
        )
        add(
            ExpressiveMenuOption(
                label = stringResource(R.string.contacts),
                icon = icons.contacts,
                selected = currentTab == HomeTab.CONTACTS,
                onClick = { onSelectTab(HomeTab.CONTACTS) },
            )
        )
        if (showVoicemailInOverflow) {
            add(
                ExpressiveMenuOption(
                    label = stringResource(R.string.voicemail),
                    icon = icons.voicemail,
                    onClick = onOpenVoicemail,
                )
            )
        }
    }
    val actionOptions = listOf(
        ExpressiveMenuOption(
            label = stringResource(R.string.screen_settings_title),
            icon = icons.settings,
            onClick = onOpenSettings,
        ),
        ExpressiveMenuOption(
            label = stringResource(R.string.screen_about_title),
            icon = icons.info,
            onClick = onOpenAbout,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
    ) {
        val showsBack = isSearchActive || onBack != null
        ExpressiveSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.search_contacts),
            leadingIcon = if (showsBack) icons.arrowLeft else icons.menu,
            onLeadingClick = {
                when {
                    isSearchActive -> onClear()
                    onBack != null -> onBack()
                    else -> menuExpanded = true
                }
            },
            leadingContentDescription = when {
                isSearchActive -> stringResource(R.string.clear_search)
                onBack != null -> stringResource(R.string.navigate_back)
                else -> stringResource(R.string.open_menu)
            },
            trailingContent = {
                if (isSearchActive) {
                    ExpressiveIconButton(onClick = onClear) {
                        AppIcon(
                            icon = icons.close,
                            contentDescription = stringResource(R.string.clear_search),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        )

        // A small zero-touch anchor keeps the popup aligned with the hamburger instead of
        // letting it drift to the screen edge or cover the search field.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 4.dp, top = 4.dp)
                .size(48.dp)
        ) {
            ExpressivePopupMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                selectedOptions = viewOptions,
                actionOptions = actionOptions,
            )
        }
    }
}

@Composable
private fun LegacyNavigationBar(
    entries: List<HomeNavEntry>,
    currentTab: HomeTab,
    customItem: HomeNavigationItem,
    onTabSelected: (HomeTab) -> Unit,
) {
    NavigationBar {
        entries.forEach { entry ->
            val selected = currentTab == entry.tab
            NavigationBarItem(
                selected = selected,
                icon = {
                    AppIcon(
                        icon = if (selected) entry.selectedIcon else entry.icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                },
                label = { Text(entry.label) },
                onClick = { onTabSelected(entry.tab) },
            )
        }
        NavigationBarItem(
            selected = currentTab == HomeTab.CUSTOM,
            icon = { customItem.icon(currentTab == HomeTab.CUSTOM) },
            label = customItem.label,
            onClick = { onTabSelected(HomeTab.CUSTOM) },
        )
    }
}
