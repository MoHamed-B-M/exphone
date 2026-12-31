package dev.alenajam.opendialer.feature.calls

import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.alenajam.opendialer.core.common.ui.LocalFloatingNavBarBottomPadding
import dev.alenajam.opendialer.core.common.ui.animateListEntry
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.formatRelativeTime
import dev.alenajam.opendialer.core.common.telecom.CallAccount
import dev.alenajam.opendialer.core.common.telecom.CallPlacementResult
import dev.alenajam.opendialer.core.common.telecom.findForCall
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.CallAccountPicker
import dev.alenajam.opendialer.core.common.ui.CallAnswerGreen
import dev.alenajam.opendialer.core.common.ui.ContactAvatar
import dev.alenajam.opendialer.core.common.ui.ExpressiveCallAction
import dev.alenajam.opendialer.core.common.ui.ExpressiveFilterChip
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.SimBadge
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveButton
import dev.alenajam.opendialer.data.calls.CallLogFilter
import dev.alenajam.opendialer.data.calls.CallType
import dev.alenajam.opendialer.data.calls.ContactInfo
import dev.alenajam.opendialer.data.calls.DialerCall
import dev.alenajam.opendialer.data.contacts.DialerContact
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlin.math.roundToInt

private enum class CallFilter(val labelRes: Int, val query: CallLogFilter) {
    ALL(R.string.filter_all, CallLogFilter.ALL),
    MISSED(R.string.filter_missed, CallLogFilter.MISSED),
    CONTACTS(R.string.filter_contacts, CallLogFilter.CONTACTS),
}

@Composable
fun CallsScreen(
    viewModel: CallsViewModel = hiltViewModel(),
    onOpenHistory: (callIds: List<Int>) -> Unit,
    onOpenContacts: () -> Unit = {},
    onOpenContact: (Int) -> Unit = {},
    onAddFavorite: () -> Unit = {},
    onEditNumberBeforeCall: (String) -> Unit = {},
) {
    val requestPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (PermissionUtils.recentsPermissions.all { result[it] == true }) {
                viewModel.handleRuntimePermissionGranted()
            }
        }

    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var callAccounts by remember { mutableStateOf<List<CallAccount>?>(null) }
    var pendingRememberedAccount by remember { mutableStateOf<CallAccount?>(null) }
    var pendingAlwaysUse by remember { mutableStateOf(false) }
    val requestCallPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (PermissionUtils.makeCallPermissions.all { result[it] == true }) {
            pendingCallNumber?.let { number ->
                when (val placementResult = viewModel.makeCall(number)) {
                    is CallPlacementResult.AccountSelectionRequired -> {
                        callAccounts = placementResult.accounts
                        pendingRememberedAccount = placementResult.rememberedAccount
                        pendingAlwaysUse = placementResult.rememberAlwaysUse
                    }
                    else -> pendingCallNumber = null
                }
            }
        } else {
            pendingCallNumber = null
        }
    }

    fun placeCall(number: String) {
        when (val result = viewModel.makeCall(number)) {
            CallPlacementResult.PermissionRequired -> {
                pendingCallNumber = number
                requestCallPermissions.launch(PermissionUtils.makeCallPermissions)
            }
            is CallPlacementResult.AccountSelectionRequired -> {
                pendingCallNumber = number
                callAccounts = result.accounts
                pendingRememberedAccount = result.rememberedAccount
                pendingAlwaysUse = result.rememberAlwaysUse
            }
            else -> Unit
        }
    }

    val calls = viewModel.calls.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.filter.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val favorites = viewModel.favorites.collectAsStateWithLifecycle()
    val favoritesExpanded by viewModel.favoritesExpanded.collectAsStateWithLifecycle()
    val hasPermission = viewModel.hasRuntimePermission.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val spamNumbers by viewModel.spamNumbers.collectAsStateWithLifecycle()
    val blockedNumbers by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val postCallSummary by viewModel.postCallSummary.collectAsStateWithLifecycle()
    val callAccountsState = viewModel.callAccounts.collectAsStateWithLifecycle()
    var openRowId by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedFilter) {
        listState.scrollToItem(0)
    }

    val icons = LocalAppIcons.current
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index
                ?: return@derivedStateOf false
            layoutInfo.totalItemsCount > 0 && lastVisible >= layoutInfo.totalItemsCount - 4
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoading) {
        if (shouldLoadMore && hasMore && !isLoading) {
            viewModel.loadMore()
        }
    }

    callAccounts?.let { accounts ->
        CallAccountPicker(
            accounts = accounts,
            rememberedAccount = pendingRememberedAccount,
            alwaysUse = pendingAlwaysUse,
            onAlwaysUseChanged = { pendingAlwaysUse = it },
            onAccountSelected = { account ->
                val number = pendingCallNumber ?: return@CallAccountPicker
                callAccounts = null
                viewModel.rememberSim(number, account, pendingAlwaysUse)
                when (val result = viewModel.makeCall(number, account)) {
                    is CallPlacementResult.AccountSelectionRequired -> callAccounts = result.accounts
                    else -> Unit
                }
            },
            onDismiss = {
                callAccounts = null
                pendingCallNumber = null
                pendingRememberedAccount = null
                pendingAlwaysUse = false
            },
        )
    }

    val callsByDate = remember(calls.value) {
        calls.value.groupBy { call ->
            call.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
        }
    }
    val today = LocalDate.now()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshScreeningState()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.startCache()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.stopCache()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        if (!hasPermission.value) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    8.dp,
                    alignment = Alignment.CenterVertically
                ),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.placeholder_call_log),
                    textAlign = TextAlign.Center,
                )
                ExpressiveButton(
                    onClick = { requestPermissions.launch(input = PermissionUtils.recentsPermissions) }
                ) {
                    Text(text = stringResource(R.string.turn_on))
                }
            }
            return@Surface
        }

        Column(modifier = Modifier.fillMaxSize()) {
            FilterChips(
                selectedFilter = selectedFilter,
                onFilterSelected = viewModel::setFilter
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp + LocalFloatingNavBarBottomPadding.current)
            ) {
                postCallSummary?.let { summary ->
                    item(key = "post-call-summary", contentType = "summary") {
                        val number = summary.number
                        val isBlocked = number != null &&
                            blockedNumbers.any { PhoneNumberUtils.compare(it, number) }
                        val isSpam = number != null &&
                            spamNumbers.any { PhoneNumberUtils.compare(it, number) }
                        PostCallSummaryCard(
                            summary = summary,
                            isBlocked = isBlocked,
                            isSpam = isSpam,
                            onDismiss = viewModel::dismissPostCallSummary,
                            onCallBack = {
                                summary.number?.let(::placeCall)
                                viewModel.dismissPostCallSummary()
                            },
                            onMessage = {
                                summary.number?.let(viewModel::sendMessage)
                                viewModel.dismissPostCallSummary()
                            },
                            onAddContact = {
                                summary.number?.let(viewModel::addToContact)
                                viewModel.dismissPostCallSummary()
                            },
                            onBlock = {
                                summary.number?.let { number ->
                                    if (isBlocked) {
                                        viewModel.unblockNumber(number)
                                    } else {
                                        viewModel.blockNumber(number)
                                    }
                                }
                                viewModel.dismissPostCallSummary()
                            },
                            onSpam = {
                                summary.number?.let { number ->
                                    if (isSpam) {
                                        viewModel.unmarkSpam(number)
                                    } else {
                                        viewModel.markSpam(number)
                                    }
                                }
                                viewModel.dismissPostCallSummary()
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                availableUpdate?.let { update ->
                    item(key = "update-banner", contentType = "update") {
                        UpdateAvailableBanner(
                            update = update,
                            onUpdateClick = viewModel::openUpdate,
                            onDismiss = viewModel::dismissUpdate,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                item(key = "favorites", contentType = "favorites") {
                    FavoritesSection(
                        favorites = favorites.value,
                        expanded = favoritesExpanded,
                        onToggleExpand = viewModel::toggleFavoritesExpanded,
                        onAddClick = onAddFavorite,
                        onViewContactsClick = onOpenContacts,
                        onFavoriteClick = { placeCall(it.number) },
                        onRemoveFavorite = { viewModel.unstarContact(it.id) }
                    )
                }

                if (calls.value.isEmpty() && !isLoading) {
                    item(key = "empty-call-log", contentType = "empty") {
                        EmptyCallLog(onOpenContacts = onOpenContacts)
                    }
                }

                callsByDate.forEach { (date, callsForDate) ->
                    item(key = "header-$date", contentType = "date-header") {
                        Box(modifier = Modifier.fillMaxWidth().then(animateListEntry())) {
                            CallDateHeader(date, today)
                        }
                    }
                    itemsIndexed(
                        items = callsForDate,
                        key = { _, call -> call.id },
                        contentType = { _, _ -> "call" },
                    ) { index, call ->
                        val isOpen = openRowId == call.id
                        val isNumberBlocked = call.contactInfo.number?.let { number ->
                            blockedNumbers.any { blockedNumber ->
                                PhoneNumberUtils.compare(blockedNumber, number)
                            }
                        } == true
                        val isNumberSpam = call.contactInfo.number?.let { number ->
                            spamNumbers.any { spamNumber ->
                                PhoneNumberUtils.compare(spamNumber, number)
                            }
                        } == true
                        val simAccount = callAccountsState.value
                            .takeIf { it.size > 1 }
                            ?.findForCall(call.phoneAccountComponentName, call.phoneAccountId)
                        val number = call.contactInfo.number

                        Box(modifier = Modifier.fillMaxWidth().then(animateListEntry())) {
                            CallRow(call = call,
                                isOpen = isOpen,
                                isBlocked = isNumberBlocked,
                                isSpam = isNumberSpam,
                                today = today,
                                roundTop = index == 0,
                                roundBottom = index == callsForDate.lastIndex,
                                icons = icons,
                                simAccount = simAccount,
                                onClick = { openRowId = if (isOpen) null else call.id },
                                makeCall = { number?.let { placeCall(it) } },
                                sendMessage = { number?.let(viewModel::sendMessage) },
                                addContact = { number?.let(viewModel::addToContact) },
                                openContact = {
                                    val contactId = viewModel.findContactId(call)
                                    if (contactId != null) {
                                        onOpenContact(contactId)
                                    } else {
                                        viewModel.openContact(call)
                                    }
                                },
                                openHistory = { onOpenHistory(call.childCalls.map { it.id }) },
                                copyNumber = { number?.let(viewModel::copyNumber) },
                                editNumberBeforeCall = { number?.let(onEditNumberBeforeCall) },
                                blockNumber = { number?.let(viewModel::blockNumber) },
                                unblockNumber = { number?.let(viewModel::unblockNumber) },
                                refreshBlockStatus = { onResult -> viewModel.getBlockStatus(call, onResult) },
                                onBlockStatusChanged = { viewModel.refreshScreeningState() },
                                markSpam = { number?.let(viewModel::markSpam) },
                                unmarkSpam = { number?.let(viewModel::unmarkSpam) },
                                deleteCall = { viewModel.deleteCall(call) }
                            )
                        }
                    }
                }

                if (isLoading) {
                    item(key = "calls-loading", contentType = "loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChips(
    selectedFilter: CallLogFilter,
    onFilterSelected: (CallLogFilter) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        CallFilter.entries.forEach { filter ->
            ExpressiveFilterChip(
                selected = selectedFilter == filter.query,
                label = stringResource(filter.labelRes),
                onClick = { onFilterSelected(filter.query) },
            )
        }
    }
}

@Composable
private fun EmptyCallLog(onOpenContacts: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp)
    ) {
        Text(
            text = stringResource(R.string.no_calls),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Surface(
            onClick = onOpenContacts,
            shape = ExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = stringResource(R.string.view_contacts),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun FavoritesSection(
    favorites: List<DialerContact>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddClick: () -> Unit,
    onViewContactsClick: () -> Unit,
    onFavoriteClick: (DialerContact) -> Unit,
    onRemoveFavorite: (DialerContact) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.favorites),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            ExpressiveIconButton(onClick = onToggleExpand) {
                AppIcon(
                    icon = if (expanded) LocalAppIcons.current.arrowUp else LocalAppIcons.current.arrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.collapse_favorites else R.string.expand_favorites
                    ),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                onClick = onViewContactsClick,
                shape = ExpressiveShapes.pill,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.view_all),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(
                    items = favorites,
                    key = { favorite -> favorite.dataId },
                ) { favorite ->
                    FavoriteItem(
                        favorite = favorite,
                        onClick = { onFavoriteClick(favorite) },
                        onRemove = { onRemoveFavorite(favorite) }
                    )
                }

                item(key = "add-favorite") {
                    AddFavoriteItem(onClick = onAddClick)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteItem(
    favorite: DialerContact,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val icons = LocalAppIcons.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ContactAvatar(
                name = favorite.name,
                photoUri = favorite.image,
                colorKey = contactAvatarColorKey(favorite.name, favorite.number),
                modifier = Modifier
                    .size(64.dp)
                    .semantics { contentDescription = favorite.name }
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { showMenu = true }
                    )
            )

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                modifier = Modifier.size(22.dp),
                shadowElevation = 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppIcon(
                        icon = icons.phone,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.remove)) },
                    onClick = {
                        onRemove()
                        showMenu = false
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = favorite.name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddFavoriteItem(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppIcon(LocalAppIcons.current.personAdd, contentDescription = null)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.add),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CallDateHeader(date: LocalDate, today: LocalDate) {
    val locale = LocalConfiguration.current.locales[0]
    val label = when (date) {
        today -> stringResource(R.string.call_log_date_today)
        today.minusDays(1) -> stringResource(R.string.call_log_date_yesterday)
        else -> formatCallLogDateHeader(date, today, locale)
    }

    Text(
        text = label,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CallRow(
    call: DialerCall,
    isOpen: Boolean,
    isBlocked: Boolean,
    isSpam: Boolean,
    today: LocalDate = LocalDate.now(),
    roundTop: Boolean,
    roundBottom: Boolean,
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons,
    simAccount: CallAccount? = null,
    onClick: () -> Unit,
    makeCall: () -> Unit,
    sendMessage: () -> Unit,
    addContact: () -> Unit,
    openContact: () -> Unit,
    openHistory: () -> Unit,
    copyNumber: () -> Unit,
    editNumberBeforeCall: () -> Unit,
    blockNumber: () -> Unit,
    unblockNumber: () -> Unit,
    refreshBlockStatus: ((Boolean) -> Unit) -> Unit,
    onBlockStatusChanged: (Boolean) -> Unit,
    markSpam: () -> Unit,
    unmarkSpam: () -> Unit,
    deleteCall: () -> Unit,
) {
    var contextMenuExpanded by remember { mutableStateOf(false) }
    var showBlockConfirmation by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var isNumberBlocked by remember(call.id) { mutableStateOf(isBlocked) }
    var isNumberSpam by remember(call.id) { mutableStateOf(isSpam) }
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val callDate = call.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    val relativeTime = if (callDate == today) formatRelativeTime(call.date)
    else formatCallLogTime(call.date, locale)
    LaunchedEffect(call.id) {
        refreshBlockStatus { blocked ->
            isNumberBlocked = blocked
            onBlockStatusChanged(blocked)
        }
    }
    LaunchedEffect(isBlocked) {
        isNumberBlocked = isBlocked
    }
    LaunchedEffect(isSpam) {
        isNumberSpam = isSpam
    }
    val callLabel = if (isNumberBlocked) {
        stringResource(R.string.blocked)
    } else if (isNumberSpam) {
        stringResource(R.string.spam)
    } else {
        call.contactInfo.type
            ?.takeIf { call.isContactSaved() }
            ?.let {
                ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                    resources,
                    it,
                    call.contactInfo.label,
                ).toString()
            }
            .orEmpty()
    }
    val displayNumber = call.contactInfo.formattedNumber
        ?.takeIf { it.isNotBlank() }
        ?: call.contactInfo.number.orEmpty()
    val title = if (call.isVoicemailNumber) stringResource(R.string.filter_voicemail)
    else if (call.isAnonymous()) stringResource(id = R.string.anonymous)
    else call.contactInfo.name?.takeIf { it.isNotBlank() } ?: displayNumber
    val cardShape = RoundedCornerShape(
        topStart = if (roundTop) 24.dp else 4.dp,
        topEnd = if (roundTop) 24.dp else 4.dp,
        bottomStart = if (roundBottom) 24.dp else 4.dp,
        bottomEnd = if (roundBottom) 24.dp else 4.dp,
    )
    val callActionLabel = stringResource(R.string.call_back)
    val swipeMessageLabel = stringResource(R.string.swipe_message)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val offsetX = remember { Animatable(0f) }
    val maxSwipePx = with(density) { SwipeRevealWidth.toPx() }
    val triggerSwipePx = maxSwipePx * SwipeTriggerFraction
    var isSettling by remember { mutableStateOf(false) }
    val swipeEnabled = !call.isAnonymous()

    fun settleBack() {
        scope.launch {
            if (reduceMotion) offsetX.snapTo(0f)
            else offsetX.animateTo(0f, ExpressiveMotion.defaultSpatial())
        }
    }

    fun triggerSwipe(forward: Boolean) {
        if (!swipeEnabled || isSettling) return
        isSettling = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val target = if (forward) maxSwipePx else -maxSwipePx
            if (reduceMotion) offsetX.snapTo(target)
            else offsetX.animateTo(target, ExpressiveMotion.fastSpatial())
            if (forward) makeCall() else sendMessage()
            if (reduceMotion) offsetX.snapTo(0f)
            else offsetX.animateTo(0f, ExpressiveMotion.defaultSpatial())
            isSettling = false
        }
    }

    LaunchedEffect(isOpen) {
        if (isOpen && offsetX.value != 0f) {
            if (reduceMotion) offsetX.snapTo(0f)
            else offsetX.animateTo(0f, ExpressiveMotion.defaultSpatial())
        }
    }

    Box {
        SwipeActionBackground(
            offsetX = offsetX,
            maxSwipePx = maxSwipePx,
            icons = icons,
            callLabel = callActionLabel,
            messageLabel = swipeMessageLabel,
            enabled = swipeEnabled,
            modifier = Modifier.matchParentSize(),
        )

        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 1.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(cardShape)
                .semantics {
                    if (swipeEnabled) {
                        customActions = listOf(
                            CustomAccessibilityAction(callActionLabel) {
                                triggerSwipe(forward = true)
                                true
                            },
                            CustomAccessibilityAction(swipeMessageLabel) {
                                triggerSwipe(forward = false)
                                true
                            },
                        )
                    }
                }
                .draggable(
                    enabled = swipeEnabled && !isOpen && !isSettling,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (!isSettling) {
                            val newOffset = (offsetX.value + delta)
                                .coerceIn(-maxSwipePx, maxSwipePx)
                            scope.launch { offsetX.snapTo(newOffset) }
                        }
                    },
                    onDragStarted = {
                        scope.launch { offsetX.stop() }
                    },
                    onDragStopped = { velocity ->
                        val value = offsetX.value
                        when {
                            value >= triggerSwipePx || velocity >= SwipeVelocityThreshold ->
                                triggerSwipe(forward = true)
                            value <= -triggerSwipePx || velocity <= -SwipeVelocityThreshold ->
                                triggerSwipe(forward = false)
                            else -> settleBack()
                        }
                    },
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        refreshBlockStatus { isBlocked ->
                            isNumberBlocked = isBlocked
                            onBlockStatusChanged(isBlocked)
                            contextMenuExpanded = true
                        }
                    }
                ),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
        ) {
            Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                ) {
                    ContactAvatar(
                        name = call.contactInfo.name.takeUnless { call.isVoicemailNumber },
                        photoUri = call.contactInfo.photoUri.takeUnless { call.isVoicemailNumber },
                        colorKey = contactAvatarColorKey(call.contactInfo.name, call.contactInfo.number),
                        fallbackIcon = if (call.isVoicemailNumber) {
                            icons.voicemail
                        } else {
                            icons.person
                        },
                        avatarIcon = when {
                            isNumberBlocked -> icons.block
                            isNumberSpam -> icons.spam
                            else -> null
                        },
                        contentDescription = if (call.isVoicemailNumber) {
                            stringResource(R.string.filter_voicemail)
                        } else if (call.isContactSaved()) {
                            stringResource(R.string.open_contact)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = call.isContactSaved() && !call.isVoicemailNumber,
                                onClick = openContact,
                            )
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = title,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            if (call.childCalls.size > 1) {
                                Text(
                                    text = stringResource(R.string.call_log_call_count, call.childCalls.size),
                                    modifier = Modifier.padding(start = 4.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val isMissed = call.type == CallType.MISSED || call.type == CallType.REJECTED
                            val subtitleColor = if (isMissed) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            AppIcon(
                                icon = when (call.type) {
                                    CallType.INCOMING, CallType.ANSWERED_EXTERNALLY -> icons.callReceived
                                    CallType.OUTGOING -> icons.callMade
                                    CallType.MISSED, CallType.REJECTED -> icons.callMissed
                                    CallType.VOICEMAIL -> icons.voicemail
                                    CallType.BLOCKED -> icons.blockCall
                                },
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier.size(14.dp)
                            )

                            Text(
                                text = if (callLabel.isBlank()) {
                                    relativeTime
                                } else {
                                    stringResource(R.string.call_log_type_time, callLabel, relativeTime)
                                },
                                modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.bodyMedium,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (simAccount != null) {
                                SimBadge(account = simAccount)
                            }
                        }
                    }

                    if (!call.isAnonymous()) {
                        ExpressiveCallAction(
                            icon = icons.phone,
                            contentDescription = callActionLabel,
                            onClick = makeCall,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                AnimatedVisibility(visible = isOpen) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        val showUnblock = !call.isAnonymous() && isNumberBlocked
                        if (showUnblock) {
                            CallRowButton(
                                label = stringResource(R.string.unblockThisCaller),
                                icon = icons.block,
                                roundTop = true,
                                onClick = {
                                    unblockNumber()
                                    isNumberBlocked = false
                                    onBlockStatusChanged(false)
                                },
                            )
                        }

                        if (!call.isAnonymous()) {
                            CallRowButton(
                                label = stringResource(
                                    if (isNumberSpam) R.string.not_spam else R.string.mark_as_spam
                                ),
                                icon = icons.spam,
                                roundTop = !showUnblock,
                                onClick = {
                                    if (isNumberSpam) {
                                        unmarkSpam()
                                        isNumberSpam = false
                                    } else {
                                        markSpam()
                                        isNumberSpam = true
                                    }
                                },
                            )

                            if (!call.isContactSaved()) {
                                CallRowButton(
                                    label = stringResource(R.string.add_to_a_contact),
                                    icon = icons.personAdd,
                                    roundTop = false,
                                    onClick = addContact
                                )
                            }

                            CallRowButton(
                                label = stringResource(R.string.send_message),
                                icon = icons.message,
                                roundTop = false,
                                onClick = sendMessage,
                            )
                        }

                        CallRowButton(
                            label = stringResource(R.string.history),
                            icon = icons.history,
                            roundTop = call.isAnonymous(),
                            roundBottom = true,
                            onClick = openHistory,
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = contextMenuExpanded,
            onDismissRequest = { contextMenuExpanded = false }
        ) {
            if (!call.isAnonymous()) {
                DropdownMenuItem(text = { Text(stringResource(R.string.copy_number)) }, onClick = {
                    contextMenuExpanded = false
                    copyNumber()
                })
                DropdownMenuItem(text = { Text(stringResource(R.string.edit_number_before_call)) }, onClick = {
                    contextMenuExpanded = false
                    editNumberBeforeCall()
                })
                if (isNumberBlocked) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.unblockThisCaller)) }, onClick = {
                        contextMenuExpanded = false
                        unblockNumber()
                        isNumberBlocked = false
                        onBlockStatusChanged(false)
                    })
                } else {
                    DropdownMenuItem(text = { Text(stringResource(R.string.blockThisCaller)) }, onClick = {
                        contextMenuExpanded = false
                        showBlockConfirmation = true
                    })
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isNumberSpam) R.string.not_spam else R.string.mark_as_spam
                            )
                        )
                    },
                    onClick = {
                        contextMenuExpanded = false
                        if (isNumberSpam) {
                            unmarkSpam()
                            isNumberSpam = false
                        } else {
                            markSpam()
                            isNumberSpam = true
                        }
                    },
                )
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = {
                contextMenuExpanded = false
                showDeleteConfirmation = true
            })
        }
    }

    if (showBlockConfirmation) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmation = false },
            title = { Text(stringResource(R.string.block_confirmation_title, call.contactInfo.number.orEmpty())) },
            text = { Text(stringResource(R.string.block_confirmation_message)) },
            confirmButton = {
                ExpressiveTextButton(onClick = {
                    showBlockConfirmation = false
                    blockNumber()
                    isNumberBlocked = true
                    onBlockStatusChanged(true)
                }) { Text(stringResource(R.string.blockThisCaller)) }
            },
            dismissButton = { ExpressiveTextButton(onClick = { showBlockConfirmation = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.delete_call_title)) },
            text = { Text(stringResource(R.string.delete_call_message)) },
            confirmButton = {
                ExpressiveTextButton(onClick = { showDeleteConfirmation = false; deleteCall() }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { ExpressiveTextButton(onClick = { showDeleteConfirmation = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

private val SwipeRevealWidth = 88.dp
private const val SwipeTriggerFraction = 0.55f
private const val SwipeVelocityThreshold = 900f

@Composable
private fun SwipeActionBackground(
    offsetX: Animatable<Float, AnimationVector1D>,
    maxSwipePx: Float,
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons,
    callLabel: String,
    messageLabel: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val messageColor = MaterialTheme.colorScheme.primary
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val callAlignment = if (isRtl) Alignment.CenterEnd else Alignment.CenterStart
    val messageAlignment = if (isRtl) Alignment.CenterStart else Alignment.CenterEnd
    val callPadding = if (isRtl) PaddingValues(end = 20.dp) else PaddingValues(start = 20.dp)
    val messagePadding = if (isRtl) PaddingValues(start = 20.dp) else PaddingValues(end = 20.dp)

    Box(modifier = modifier.padding(horizontal = 16.dp, vertical = 1.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(callAlignment)
                .padding(callPadding)
                .graphicsLayer {
                    // Read the drag state inside the layer so only this label redraws,
                    // never the whole row, while the finger is moving.
                    alpha = (offsetX.value / maxSwipePx).coerceIn(0f, 1f)
                },
        ) {
            AppIcon(
                icon = icons.phone,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = CallAnswerGreen,
            )
            Text(
                text = callLabel,
                style = MaterialTheme.typography.labelLarge,
                color = CallAnswerGreen,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(messageAlignment)
                .padding(messagePadding)
                .graphicsLayer {
                    alpha = (-offsetX.value / maxSwipePx).coerceIn(0f, 1f)
                },
        ) {
            Text(
                text = messageLabel,
                style = MaterialTheme.typography.labelLarge,
                color = messageColor,
            )
            AppIcon(
                icon = icons.message,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = messageColor,
            )
        }
    }
}

@Composable
private fun CallRowButton(
    label: String,
    icon: IconSource,
    roundTop: Boolean = false,
    roundBottom: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(
            topStart = if (roundTop) 16.dp else 4.dp,
            topEnd = if (roundTop) 16.dp else 4.dp,
            bottomStart = if (roundBottom) 16.dp else 4.dp,
            bottomEnd = if (roundBottom) 16.dp else 4.dp,
        ),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(text = label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private val incomingCallMock = DialerCall(
    id = 1,
    number = "3331234567",
    date = Date(),
    type = CallType.INCOMING,
    options = listOf(),
    childCalls = listOf(),
    contactInfo = ContactInfo(
        number = "3331234567"
    )
)
private val outgoingCallMock = incomingCallMock.copy(type = CallType.OUTGOING)
private val anonymousCallMock = incomingCallMock.copy(
    number = null, contactInfo = ContactInfo(number = null)
)

@Preview(showBackground = true)
@Composable
private fun IncomingCallPreview() {
    CallRow(call = incomingCallMock,
        isOpen = false,
        isBlocked = false,
        isSpam = false,
        roundTop = true,
        roundBottom = true,
        icons = dev.alenajam.opendialer.core.common.ui.DefaultAppIcons,
        onClick = {},
        makeCall = {},
        addContact = {},
        openContact = {},
        sendMessage = {},
        openHistory = {},
        copyNumber = {},
        editNumberBeforeCall = {},
        blockNumber = {},
        unblockNumber = {},
        refreshBlockStatus = {},
        onBlockStatusChanged = {},
        markSpam = {},
        unmarkSpam = {},
        deleteCall = {})
}

@Preview(showBackground = true)
@Composable
private fun OutgoingCallPreview() {
    CallRow(call = outgoingCallMock,
        isOpen = false,
        isBlocked = false,
        isSpam = false,
        roundTop = true,
        roundBottom = true,
        icons = dev.alenajam.opendialer.core.common.ui.DefaultAppIcons,
        onClick = {},
        makeCall = {},
        addContact = {},
        openContact = {},
        sendMessage = {},
        openHistory = {},
        copyNumber = {},
        editNumberBeforeCall = {},
        blockNumber = {},
        unblockNumber = {},
        refreshBlockStatus = {},
        onBlockStatusChanged = {},
        markSpam = {},
        unmarkSpam = {},
        deleteCall = {})
}

@Preview(showBackground = true)
@Composable
private fun AnonymousCallPreview() {
    CallRow(call = anonymousCallMock,
        isOpen = false,
        isBlocked = false,
        isSpam = false,
        roundTop = true,
        roundBottom = true,
        icons = dev.alenajam.opendialer.core.common.ui.DefaultAppIcons,
        onClick = {},
        makeCall = {},
        addContact = {},
        openContact = {},
        sendMessage = {},
        openHistory = {},
        copyNumber = {},
        editNumberBeforeCall = {},
        blockNumber = {},
        unblockNumber = {},
        refreshBlockStatus = {},
        onBlockStatusChanged = {},
        markSpam = {},
        unmarkSpam = {},
        deleteCall = {})
}
