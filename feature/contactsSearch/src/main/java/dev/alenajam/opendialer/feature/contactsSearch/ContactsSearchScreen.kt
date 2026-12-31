package dev.alenajam.opendialer.feature.contactsSearch

import android.app.Activity
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.CallAnswerGreen
import dev.alenajam.opendialer.core.common.ui.ContactAvatar
import dev.alenajam.opendialer.core.common.ui.ExpressiveCallAction
import dev.alenajam.opendialer.core.common.ui.ExpressiveShapes
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.core.common.ui.LocalAnimationScale
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalFloatingNavBarBottomPadding
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.rememberAppIsDarkTheme
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.getActivity
import dev.alenajam.opendialer.core.common.phone.PhoneNumbers
import dev.alenajam.opendialer.core.common.telecom.CallAccount
import dev.alenajam.opendialer.core.common.telecom.CallPlacementResult
import dev.alenajam.opendialer.core.common.ui.CallAccountPicker
import dev.alenajam.opendialer.core.common.ui.Dialpad
import dev.alenajam.opendialer.core.common.ui.DialpadTonePlayer
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveButton
import dev.alenajam.opendialer.core.common.ui.expressiveDialpadSheetColor
import dev.alenajam.opendialer.data.contactsSearch.DialerSearchContact

@Composable
fun ContactsSearchScreen(
    viewModel: SearchContactsViewModel = hiltViewModel(),
    onOpenHistory: (callIds: List<Int>) -> Unit = {},
    onDialpadCallStarted: () -> Unit = {},
    embedded: Boolean = false,
    onOpenContact: ((Int) -> Unit)? = null,
    onHideDialpad: (() -> Unit)? = null,
) {
    val icons = LocalAppIcons.current
    val result = viewModel.result.collectAsStateWithLifecycle()
    val hasPermission = viewModel.hasRuntimePermission.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(viewModel.prefilledNumber) }
    var selection by remember { mutableStateOf(TextRange(query.length)) }
    var openRowKey by remember { mutableStateOf<String?>(null) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var callAccounts by remember { mutableStateOf<List<CallAccount>?>(null) }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideDialpad: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onHideDialpad?.invoke()
    }
    val openContact = { contactId: Int ->
        if (onOpenContact != null) {
            onOpenContact(contactId)
        } else {
            viewModel.openContact(context.getActivity() as Activity, contactId)
        }
    }
    val requestCallPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (PermissionUtils.makeCallPermissions.all { result[it] == true }) {
                viewModel.handleCallRuntimePermissionGranted()
                pendingCallNumber?.let { number ->
                    when (val placementResult = viewModel.makeCall(number)) {
                        is CallPlacementResult.AccountSelectionRequired -> callAccounts = placementResult.accounts
                        else -> pendingCallNumber = null
                    }
                }
            } else {
                pendingCallNumber = null
            }
        }

    fun makeCall(number: String): Boolean {
        return when (val result = viewModel.makeCall(number)) {
            CallPlacementResult.Placed -> true
            CallPlacementResult.PermissionRequired -> {
                pendingCallNumber = number
                requestCallPermissions.launch(PermissionUtils.makeCallPermissions)
                false
            }
            is CallPlacementResult.AccountSelectionRequired -> {
                pendingCallNumber = number
                callAccounts = result.accounts
                false
            }
            CallPlacementResult.Unavailable -> false
        }
    }

    callAccounts?.let { accounts ->
        CallAccountPicker(
            accounts = accounts,
            onAccountSelected = { account ->
                val number = pendingCallNumber ?: return@CallAccountPicker
                callAccounts = null
                when (viewModel.makeCall(number, account)) {
                    CallPlacementResult.Placed -> onDialpadCallStarted()
                    is CallPlacementResult.AccountSelectionRequired -> Unit
                    else -> Unit
                }
            },
            onDismiss = {
                callAccounts = null
                pendingCallNumber = null
            },
        )
    }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0, 0, 0, 0)
        else ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            Footer(
                query = query,
                selection = selection,
                icons = icons,
                embedded = embedded,
                onQueryChange = { newQuery, newSelection ->
                    query = newQuery
                    selection = newSelection
                    viewModel.searchContactsByDialpad(newQuery)
                },
                onCall = {
                    if (query.isEmpty()) {
                        viewModel.getLastOutgoingNumber { lastNumber ->
                            if (lastNumber != null) {
                                query = lastNumber
                                selection = TextRange(lastNumber.length)
                                viewModel.searchContactsByDialpad(lastNumber)
                            }
                        }
                    } else {
                        if (makeCall(query)) onDialpadCallStarted()
                    }
                },
                onHide = hideDialpad,
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (!hasPermission.value) {
                PermissionPrompt(
                    onPermissionGranted = { viewModel.handleRuntimePermissionGranted(query = query) }
                )
                return@Surface
            }

            val searchResult = result.value
            val showActions = query.isNotBlank() &&
                searchResult?.isDialpadSearch == true &&
                searchResult.contacts.isEmpty()

            AnimatedContent(
                targetState = showActions,
                transitionSpec = {
                    (fadeIn() + expandVertically(expandFrom = Alignment.Top)) togetherWith
                        (fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top))
                },
                modifier = Modifier.fillMaxSize(),
                label = "dialpadSuggestions",
            ) { actionsVisible ->
                if (actionsVisible) {
                    ActionsList(
                        icons = icons,
                        onCreateNewContact = {
                            viewModel.createContact(
                                activity = context.getActivity() as Activity,
                                number = query
                            )
                        },
                        onAddToContact = {
                            viewModel.addToContact(
                                activity = context.getActivity() as Activity,
                                number = query
                            )
                        },
                        onSendMessage = {
                            viewModel.sendMessage(
                                activity = context.getActivity() as Activity,
                                number = query
                            )
                        }
                    )
                } else {
                    SearchList(
                        result = searchResult,
                        openRowKey = openRowKey,
                        icons = icons,
                        onRowClick = { key -> openRowKey = if (openRowKey == key) null else key },
                        onCall = { makeCall(it.number) },
                        onMessage = { viewModel.sendMessage(context.getActivity() as Activity, it.number) },
                        onAddContact = { viewModel.addToContact(context.getActivity() as Activity, it.number) },
                        onOpenContact = { contact -> openContact(contact.contactId) },
                        onHistory = {
                            viewModel.getHistoryIds(it.number) { ids ->
                                ids.takeIf { callIds -> callIds.isNotEmpty() }
                                    ?.let(onOpenHistory)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ContactsTextSearchResults(
    query: String,
    viewModel: SearchContactsViewModel = hiltViewModel(),
    onOpenHistory: (callIds: List<Int>) -> Unit = {},
    onOpenContact: ((Int) -> Unit)? = null,
) {
    val icons = LocalAppIcons.current
    val result = viewModel.result.collectAsStateWithLifecycle()
    val hasPermission = viewModel.hasRuntimePermission.collectAsStateWithLifecycle()
    var openRowKey by remember { mutableStateOf<String?>(null) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var callAccounts by remember { mutableStateOf<List<CallAccount>?>(null) }
    val context = LocalContext.current
    val openContact = { contactId: Int ->
        if (onOpenContact != null) {
            onOpenContact(contactId)
        } else {
            viewModel.openContact(context.getActivity() as Activity, contactId)
        }
    }
    val requestCallPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (PermissionUtils.makeCallPermissions.all { permissions[it] == true }) {
                viewModel.handleCallRuntimePermissionGranted()
                pendingCallNumber?.let { number ->
                    when (val placementResult = viewModel.makeCall(number)) {
                        CallPlacementResult.Placed -> pendingCallNumber = null
                        is CallPlacementResult.AccountSelectionRequired -> callAccounts = placementResult.accounts
                        else -> pendingCallNumber = null
                    }
                }
            } else {
                pendingCallNumber = null
            }
        }

    fun makeCall(number: String) {
        when (val placementResult = viewModel.makeCall(number)) {
            CallPlacementResult.PermissionRequired -> {
                pendingCallNumber = number
                requestCallPermissions.launch(PermissionUtils.makeCallPermissions)
            }
            is CallPlacementResult.AccountSelectionRequired -> {
                pendingCallNumber = number
                callAccounts = placementResult.accounts
            }
            else -> Unit
        }
    }

    LaunchedEffect(query, hasPermission.value) {
        if (hasPermission.value) viewModel.searchContacts(query)
    }

    callAccounts?.let { accounts ->
        CallAccountPicker(
            accounts = accounts,
            onAccountSelected = { account ->
                pendingCallNumber?.let { number -> viewModel.makeCall(number, account) }
                callAccounts = null
                pendingCallNumber = null
            },
            onDismiss = {
                callAccounts = null
                pendingCallNumber = null
            },
        )
    }

    if (!hasPermission.value) {
        PermissionPrompt(
            onPermissionGranted = { viewModel.handleTextSearchPermissionGranted(query) }
        )
        return
    }

    SearchList(
        result = result.value,
        openRowKey = openRowKey,
        icons = icons,
        contentPadding = PaddingValues(bottom = LocalFloatingNavBarBottomPadding.current + 16.dp),
        onRowClick = { key -> openRowKey = if (openRowKey == key) null else key },
        onCall = { makeCall(it.number) },
        onMessage = { viewModel.sendMessage(context.getActivity() as Activity, it.number) },
        onAddContact = { viewModel.addToContact(context.getActivity() as Activity, it.number) },
        onOpenContact = { contact -> openContact(contact.contactId) },
        onHistory = {
            viewModel.getHistoryIds(it.number) { ids ->
                ids.takeIf { callIds -> callIds.isNotEmpty() }
                    ?.let(onOpenHistory)
            }
        },
    )
}

@Composable
private fun PermissionPrompt(
    onPermissionGranted: () -> Unit
) {
    val requestPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (PermissionUtils.contactsPermissions.all { result[it] == true }) {
                onPermissionGranted()
            }
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            8.dp,
            alignment = Alignment.CenterVertically
        ),
        modifier = Modifier.padding(top = 16.dp)
    ) {
        Text(text = stringResource(R.string.placeholder_search_permissions))
        ExpressiveButton(
            onClick = { requestPermissions.launch(input = PermissionUtils.searchPermissions) }
        ) {
            Text(text = stringResource(R.string.turn_on))
        }
    }
}

@Composable
internal fun SearchList(
    result: SearchContactsViewModel.Result?,
    openRowKey: String?,
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons = LocalAppIcons.current,
    onRowClick: (key: String) -> Unit,
    onCall: (contact: DialerSearchContact) -> Unit,
    onMessage: (contact: DialerSearchContact) -> Unit,
    onAddContact: (contact: DialerSearchContact) -> Unit,
    onOpenContact: (contact: DialerSearchContact) -> Unit,
    onHistory: (contact: DialerSearchContact) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val contacts = result?.contacts.orEmpty()
    val header = when {
        contacts.isEmpty() || result == null -> null
        result.query.isBlank() -> stringResource(R.string.suggested)
        result.isDialpadSearch -> stringResource(R.string.dialpad_all_contacts)
        else -> null
    }

    LazyColumn(contentPadding = contentPadding) {
        if (header != null) {
            item(key = "dialpad-header", contentType = "header") {
                Text(
                    text = header,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
        itemsIndexed(
            items = contacts,
            key = { _, contact -> contact.dataId },
            contentType = { _, _ -> "contact" },
        ) { index, contact ->
            val rowKey = contact.dataId.toString()
            val isOpen = openRowKey == rowKey
            ResultRow(
                contact = contact,
                query = result?.query.orEmpty(),
                isDialpadSearch = result?.isDialpadSearch == true,
                isOpen = isOpen,
                isFirst = index == 0,
                isLast = index == contacts.lastIndex,
                icons = icons,
                onClick = { onRowClick(rowKey) },
                onCall = { onCall(contact) },
                onMessage = { onMessage(contact) },
                onAddContact = { onAddContact(contact) },
                onOpenContact = { onOpenContact(contact) },
                onHistory = { onHistory(contact) }
            )
        }
    }
}

@Composable
private fun ResultRow(
    contact: DialerSearchContact,
    query: String,
    isDialpadSearch: Boolean,
    isOpen: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onAddContact: () -> Unit,
    onOpenContact: () -> Unit,
    onHistory: () -> Unit
) {
    val context = LocalContext.current
    val region = remember(context) { PhoneNumbers.region(context) }
    val displayNumber = remember(contact.number, region) {
        PhoneNumbers.formatForDisplay(context, contact.number, region)
    }
    val phoneType = if (
        contact.phoneType == ContactsContract.CommonDataKinds.Phone.TYPE_CUSTOM &&
        !contact.label.isNullOrBlank()
    ) {
        contact.label.orEmpty()
    } else {
        stringResource(ContactsContract.CommonDataKinds.Phone.getTypeLabelResource(contact.phoneType))
    }
    val title = if (contact.name.isNotBlank()) contact.name else displayNumber
    val highlightedTitle = highlightSearchMatch(
        context = context,
        text = title,
        query = query,
        isDialpadSearch = isDialpadSearch,
        isPhoneNumber = contact.name.isBlank(),
    )
    val highlightedNumber = highlightSearchMatch(
        context = context,
        text = displayNumber,
        query = query,
        isDialpadSearch = isDialpadSearch,
        isPhoneNumber = true,
    )
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 1.dp),
        shape = RoundedCornerShape(
            topStart = if (isFirst) 24.dp else 4.dp,
            topEnd = if (isFirst) 24.dp else 4.dp,
            bottomStart = if (isLast) 24.dp else 4.dp,
            bottomEnd = if (isLast) 24.dp else 4.dp
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
            ) {
                ContactAvatar(
                    name = contact.name.takeIf { it.isNotBlank() },
                    photoUri = contact.image,
                    colorKey = contactAvatarColorKey(contact.name, contact.number),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = contact.contactId > 0,
                            onClick = onOpenContact
                        )
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = highlightedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = phoneType,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = highlightedNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                ExpressiveCallAction(
                    icon = icons.phone,
                    contentDescription = stringResource(R.string.call_contact),
                    onClick = onCall,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }

            AnimatedVisibility(visible = isOpen) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (contact.contactId <= 0) {
                        ResultActionRow(
                            icon = icons.personAdd,
                            label = stringResource(R.string.add_to_a_contact),
                            roundTop = true,
                            onClick = onAddContact
                        )
                    }

                    ResultActionRow(
                        icon = icons.message,
                        label = stringResource(R.string.send_message),
                        roundTop = contact.contactId > 0,
                        onClick = onMessage
                    )

                    ResultActionRow(
                        icon = icons.history,
                        label = stringResource(R.string.contact_history),
                        roundBottom = true,
                        onClick = onHistory
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultActionRow(
    icon: IconSource,
    label: String,
    roundTop: Boolean = false,
    roundBottom: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(
            topStart = if (roundTop) 12.dp else 2.dp,
            topEnd = if (roundTop) 12.dp else 2.dp,
            bottomStart = if (roundBottom) 12.dp else 2.dp,
            bottomEnd = if (roundBottom) 12.dp else 2.dp,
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

@Composable
private fun ActionsList(
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons,
    onCreateNewContact: () -> Unit,
    onAddToContact: () -> Unit,
    onSendMessage: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ActionRow(
            icon = icons.personAdd,
            label = stringResource(R.string.create_new_contact),
            onClick = onCreateNewContact
        )

        ActionRow(
            icon = icons.personAdd,
            label = stringResource(R.string.add_to_a_contact),
            onClick = onAddToContact
        )

        ActionRow(
            icon = icons.message,
            label = stringResource(R.string.send_message),
            onClick = onSendMessage
        )
    }
}

@Composable
private fun ActionRow(
    icon: IconSource,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Footer(
    query: String,
    selection: TextRange,
    icons: dev.alenajam.opendialer.core.common.ui.AppIcons,
    embedded: Boolean = false,
    onQueryChange: (query: String, selection: TextRange) -> Unit,
    onCall: () -> Unit,
    onHide: () -> Unit,
) {
    var overflowExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val tonePlayer = remember(context) { DialpadTonePlayer(context) }
    val darkTheme = rememberAppIsDarkTheme()
    val colors = MaterialTheme.colorScheme
    val animationScale = LocalAnimationScale.current
    val motionEnabled = !LocalReduceMotion.current && animationScale > 0f

    // Ever-Dialer style responsive dialed-number display: spring shrink for long numbers
    // and a brief scale/fade pop each time the digit count changes.
    val numberScale by animateFloatAsState(
        targetValue = when {
            query.length > 12 -> 0.82f
            query.length > 8 -> 0.91f
            else -> 1f
        },
        animationSpec = if (motionEnabled) spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium * animationScale,
        ) else spring(),
        label = "dialedNumberScale"
    )
    val digitPop = remember { Animatable(1f) }
    LaunchedEffect(query.length, motionEnabled, animationScale) {
        if (motionEnabled && query.isNotEmpty()) {
            digitPop.snapTo(1.07f)
            digitPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium * animationScale,
                )
            )
        } else {
            digitPop.snapTo(1f)
        }
    }

    DisposableEffect(tonePlayer) {
        onDispose(tonePlayer::release)
    }

    fun handleButtonClick(digit: Char) {
        val edit = replaceDialpadSelection(query, selection, digit.toString())
        onQueryChange(edit.text, edit.selection)
    }

    fun insertDialModifier(modifier: Char) {
        val edit = replaceDialpadSelection(query, selection, modifier.toString())
        onQueryChange(edit.text, edit.selection)
        overflowExpanded = false
    }

    // The sheet keeps a soft cream-peach warmth in light mode and a faint warm
    // charcoal in dark mode. Keys sit slightly above the sheet so they stay visible.
    val sheetColor = expressiveDialpadSheetColor()
    val keyColor = lerp(sheetColor, Color.White, if (darkTheme) 0.06f else 0.8f)
    val keySubtitleColor = colors.onSurfaceVariant.copy(alpha = 0.7f)
    val isTyping = query.isNotEmpty()
    val region = remember(context) { PhoneNumbers.region(context) }
    val numberTransformation = remember(query, region) {
        DialpadNumberVisualTransformation(
            original = query,
            formatted = PhoneNumbers.formatAsYouType(context, query, region),
        )
    }

    val floatingBottom = LocalFloatingNavBarBottomPadding.current
    val contentBottomPadding = if (embedded && floatingBottom > 0.dp) {
        floatingBottom + 14.dp
    } else {
        16.dp
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = sheetColor,
        shape = ExpressiveShapes.sheet,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .then(if (embedded && floatingBottom > 0.dp) Modifier else Modifier.navigationBarsPadding())
                .padding(top = 4.dp, bottom = contentBottomPadding, start = 16.dp, end = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(64.dp),
            ) {
                if (isTyping) {
                    Box {
                        ExpressiveIconButton(onClick = { overflowExpanded = true }) {
                            AppIcon(
                                icon = icons.more,
                                contentDescription = stringResource(R.string.dialpad_more_options)
                            )
                        }

                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_2_second_pause)) },
                                onClick = { insertDialModifier(',') }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_wait)) },
                                onClick = { insertDialModifier(';') }
                            )
                        }
                    }
                }

                BasicTextField(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .graphicsLayer {
                            val scale = numberScale * digitPop.value
                            scaleX = scale
                            scaleY = scale
                        },
                    value = TextFieldValue(text = query, selection = selection),
                    onValueChange = { onQueryChange(it.text, it.selection) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        fontSize = MaterialTheme.typography.headlineMedium.fontSize
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    visualTransformation = numberTransformation,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            innerTextField()
                        }
                    },
                )

                if (isTyping) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    val edit = deleteDialpadSelection(query, selection)
                                    onQueryChange(edit.text, edit.selection)
                                },
                                onLongClick = {
                                    onQueryChange("", TextRange.Zero)
                                }
                            )
                    ) {
                        AppIcon(
                            icon = icons.backspace,
                            contentDescription = stringResource(R.string.backspace)
                        )
                    }
                } else {
                    Surface(
                        onClick = onHide,
                        shape = RoundedCornerShape(18.dp),
                        color = lerp(sheetColor, colors.onSurface, 0.05f),
                        contentColor = colors.onSurfaceVariant,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(
                                icon = icons.arrowDown,
                                contentDescription = stringResource(R.string.dialpad_hide),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Dialpad(
                onDigitClick = ::handleButtonClick,
                onDigitPress = tonePlayer::start,
                onDigitRelease = tonePlayer::stop,
                onZeroLongClick = { handleButtonClick('+') },
                keyContainerColor = keyColor,
                keyContentColor = colors.onSurface,
                keySubtitleColor = keySubtitleColor,
            )

            Surface(
                onClick = onCall,
                shape = ExpressiveShapes.pill,
                color = CallAnswerGreen,
                contentColor = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize()
                ) {
                    AppIcon(
                        icon = icons.phoneFilled,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.dialpad_button_call_label),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}
