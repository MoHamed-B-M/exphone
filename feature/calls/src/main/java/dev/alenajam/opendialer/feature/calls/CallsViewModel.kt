package dev.alenajam.opendialer.feature.calls

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.alenajam.opendialer.core.common.CommonUtils
import dev.alenajam.opendialer.core.common.ContactsHelper
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.SpeedDialWidget
import dev.alenajam.opendialer.core.common.functional.getOrElse
import dev.alenajam.opendialer.core.common.telecom.CallAccount
import dev.alenajam.opendialer.core.common.telecom.CallPlacementRepository
import dev.alenajam.opendialer.core.common.telecom.CallPlacementResult
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.core.common.telecom.PostCallSummary
import dev.alenajam.opendialer.core.common.telecom.PostCallSummaryStore
import dev.alenajam.opendialer.data.calls.CallLogFilter
import dev.alenajam.opendialer.data.calls.CallOption
import dev.alenajam.opendialer.data.calls.CallsRepository
import dev.alenajam.opendialer.data.calls.DialerCall
import dev.alenajam.opendialer.data.calls.DialerCallEntity
import dev.alenajam.opendialer.data.callsCache.CacheRepository
import dev.alenajam.opendialer.data.contacts.ContactsRepository
import dev.alenajam.opendialer.data.contacts.DialerContact
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CallsViewModel
@Inject constructor(
    private val callsRepository: CallsRepository,
    private val contactsRepository: ContactsRepository,
    private val app: Application,
    private val cacheRepository: CacheRepository,
    private val callPlacementRepository: CallPlacementRepository,
    private val callLogPreferences: CallLogPreferences,
    private val updateChecker: UpdateChecker,
    private val callScreeningPreferences: CallScreeningPreferences,
    private val postCallSummaryStore: PostCallSummaryStore,
) : ViewModel() {
    private val _calls = MutableStateFlow<List<DialerCall>>(emptyList())
    val calls: StateFlow<List<DialerCall>> = _calls.asStateFlow()
    private val _filter = MutableStateFlow(CallLogFilter.ALL)
    val filter: StateFlow<CallLogFilter> = _filter.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()
    private val _favorites = MutableStateFlow<List<DialerContact>>(emptyList())
    val favorites: StateFlow<List<DialerContact>> = _favorites.asStateFlow()
    private val _favoritesExpanded = MutableStateFlow(callLogPreferences.isFavoritesExpanded())
    val favoritesExpanded: StateFlow<Boolean> = _favoritesExpanded.asStateFlow()
    private val _hasRuntimePermission = MutableStateFlow(false)
    val hasRuntimePermission: StateFlow<Boolean> = _hasRuntimePermission
    private val _callAccounts = MutableStateFlow<List<CallAccount>>(emptyList())
    val callAccounts: StateFlow<List<CallAccount>> = _callAccounts.asStateFlow()
    private val _availableUpdate = MutableStateFlow<AppUpdate?>(null)
    val availableUpdate: StateFlow<AppUpdate?> = _availableUpdate.asStateFlow()
    private val _spamNumbers = MutableStateFlow(callScreeningPreferences.spamNumbers())
    val spamNumbers: StateFlow<Set<String>> = _spamNumbers.asStateFlow()
    private val _blockedNumbers = MutableStateFlow(callScreeningPreferences.blockedNumbers())
    val blockedNumbers: StateFlow<Set<String>> = _blockedNumbers.asStateFlow()
    val postCallSummary: StateFlow<PostCallSummary?> = postCallSummaryStore.summary
    private var hasContactsRuntimePermission = false
    private var isCacheRunning = false
    private var callsJob: Job? = null
    private var contactsJob: Job? = null
    private val loadedCalls = mutableListOf<DialerCallEntity>()
    private var loadedOffset = 0
    private var loadGeneration = 0

    init {
        _hasRuntimePermission.value = PermissionUtils.hasRecentsPermission(app)
        hasContactsRuntimePermission = PermissionUtils.hasContactsPermission(app)
        refreshCallAccounts()
        observeCalls()
        getContacts()
        viewModelScope.launch {
            callLogPreferences.observeUpdateCheckEnabled().collect { enabled ->
                if (enabled) {
                    checkForUpdate()
                } else {
                    _availableUpdate.value = null
                }
            }
        }
    }

    fun getCalls() {
        observeCalls()
    }

    fun setFilter(filter: CallLogFilter) {
        if (_filter.value == filter) return
        _filter.value = filter
        _calls.value = emptyList()
        observeCalls()
    }

    fun loadMore() {
        if (_isLoading.value || !_hasMore.value) return
        viewModelScope.launch { loadCalls(reset = false) }
    }

    private fun observeCalls() {
        if (!hasRuntimePermission.value) return

        callsJob?.cancel()
        callsJob = viewModelScope.launch {
            loadCalls(reset = true)
            callsRepository.observeCallLogChanges().collect {
                loadCalls(reset = true)
            }
        }
    }

    private suspend fun loadCalls(reset: Boolean) {
        if (!hasRuntimePermission.value) return

        if (reset) {
            loadGeneration++
            loadedCalls.clear()
            loadedOffset = 0
            _hasMore.value = true
            _isLoading.value = false
        } else if (_isLoading.value || !_hasMore.value) {
            return
        }

        val generation = loadGeneration
        _isLoading.value = true
        try {
            val page = callsRepository.getCallsPage(
                filter = _filter.value,
                limit = PAGE_SIZE,
                offset = loadedOffset,
            )
            if (generation != loadGeneration) return

            loadedCalls.addAll(page)
            loadedOffset += page.size
            val dialerCalls = DialerCall.mapList(loadedCalls)
            _calls.value = dialerCalls
            _hasMore.value = page.size == PAGE_SIZE
            if (isCacheRunning) refreshContactInfo(dialerCalls)
        } finally {
            if (generation == loadGeneration) _isLoading.value = false
        }
    }

    fun getContacts() {
        if (!hasContactsRuntimePermission) return

        contactsJob?.cancel()
        contactsJob = viewModelScope.launch {
            contactsRepository.getFavoriteContacts().collect { contacts ->
                _favorites.value = DialerContact.mapList(contacts).filter { it.starred }
                cacheRepository.invalidate()
                SpeedDialWidget.requestRefresh(app)
                if (isCacheRunning) refreshContactInfo()
            }
        }
    }

    fun handleRuntimePermissionGranted() {
        _hasRuntimePermission.value = true
        refreshCallAccounts()
        getCalls()
    }

    fun refreshCallAccounts() {
        _callAccounts.value = callPlacementRepository.availableCallAccounts()
    }

    fun sendMessage(number: String) =
        CommonUtils.makeSms(app, number)

    fun makeCall(number: String): CallPlacementResult = callPlacementRepository.placeCall(number)

    fun makeCall(number: String, account: CallAccount): CallPlacementResult =
        callPlacementRepository.placeCall(number, account)

    fun rememberSim(number: String, account: CallAccount, alwaysUse: Boolean) =
        callPlacementRepository.rememberAccount(number, account, alwaysUse)
    fun copyNumber(number: String) = CommonUtils.copyToClipobard(app, number)

    fun blockNumber(number: String) {
        viewModelScope.launch {
            callsRepository.blockCaller(number)
            refreshScreeningState()
        }
    }

    fun unblockNumber(number: String) {
        viewModelScope.launch {
            callsRepository.unblockCaller(number)
            refreshScreeningState()
        }
    }

    fun markSpam(number: String) {
        callScreeningPreferences.addSpam(number)
        refreshScreeningState()
    }

    fun unmarkSpam(number: String) {
        callScreeningPreferences.removeSpam(number)
        refreshScreeningState()
    }

    /** Re-reads the local block and spam lists after another screen edits them. */
    fun refreshScreeningState() {
        _spamNumbers.value = callScreeningPreferences.spamNumbers()
        _blockedNumbers.value = callScreeningPreferences.blockedNumbers()
    }

    fun getBlockStatus(call: DialerCall, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val isBlocked = withContext(Dispatchers.IO) {
                callsRepository.getDetailOptions(call)
                    .getOrElse(emptyList())
                    .any { it.id == CallOption.ID_UNBLOCK_CALLER }
            }
            onResult(isBlocked)
        }
    }

    fun deleteCall(call: DialerCall) {
        viewModelScope.launch { callsRepository.deleteCalls(call.childCalls) }
    }

    fun addToContact(number: String) =
        CommonUtils.addContactAsExisting(app, number)

    fun findContactId(call: DialerCall): Int? =
        ContactsHelper.getContactByPhoneNumber(app, call.contactInfo.number)?.id

    fun openContact(call: DialerCall) {
        findContactId(call)?.let { CommonUtils.showContactDetail(app, it) }
    }

    fun unstarContact(contactId: Int) {
        viewModelScope.launch {
            contactsRepository.toggleFavorite(contactId, false)
        }
    }

    fun toggleFavoritesExpanded() {
        _favoritesExpanded.value = !_favoritesExpanded.value
        callLogPreferences.setFavoritesExpanded(_favoritesExpanded.value)
    }

    fun dismissPostCallSummary() {
        postCallSummaryStore.dismiss()
    }

    fun dismissUpdate() {
        _availableUpdate.value?.let { update ->
            callLogPreferences.setDismissedUpdateVersion(update.version)
        }
        _availableUpdate.value = null
    }

    fun openUpdate() {
        val update = _availableUpdate.value ?: return
        runCatching {
            app.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun startCache() {
        cacheRepository.start()
        isCacheRunning = true
        refreshCallAccounts()
        refreshContactInfo()
    }

    fun stopCache() {
        isCacheRunning = false
        cacheRepository.stop()
    }

    private fun refreshContactInfo(calls: List<DialerCall> = _calls.value) {
        if (!hasContactsRuntimePermission) return

        calls.filterNot(DialerCall::isAnonymous).forEach { call ->
            val callLogInfo = call.contactInfo
            cacheRepository.requestUpdateContactInfo(
                number = call.number,
                countryIso = call.countryIso,
                callLogInfo = dev.alenajam.opendialer.data.callsCache.ContactInfo(
                    name = callLogInfo.name,
                    number = callLogInfo.number,
                    photoUri = callLogInfo.photoUri,
                    type = callLogInfo.type,
                    label = callLogInfo.label,
                    lookupUri = callLogInfo.lookupUri,
                    normalizedNumber = callLogInfo.normalizedNumber,
                    formattedNumber = callLogInfo.formattedNumber,
                    geoDescription = callLogInfo.geoDescription,
                    photoId = callLogInfo.photoId,
                ),
            )
        }
    }

    private fun checkForUpdate() {
        val cachedUpdate = callLogPreferences.getCachedAvailableUpdate()
        if (cachedUpdate != null && isNewerThanInstalledVersion(cachedUpdate)) {
            showUpdateUnlessDismissed(cachedUpdate)
        }
        if (System.currentTimeMillis() - callLogPreferences.getUpdateLastCheckMillis() < UPDATE_CHECK_INTERVAL_MILLIS) {
            return
        }

        viewModelScope.launch {
            when (val result = updateChecker.checkForUpdate(callLogPreferences.getUpdateEtag())) {
                is UpdateCheckResult.Success -> {
                    callLogPreferences.setUpdateLastCheckMillis(System.currentTimeMillis())
                    callLogPreferences.setUpdateEtag(result.etag)
                    callLogPreferences.setCachedAvailableUpdate(result.update)
                    result.update?.let(::showUpdateUnlessDismissed)
                }
                UpdateCheckResult.NotModified -> {
                    callLogPreferences.setUpdateLastCheckMillis(System.currentTimeMillis())
                }
                UpdateCheckResult.Failed -> Unit
            }
        }
    }

    private fun isNewerThanInstalledVersion(update: AppUpdate): Boolean {
        val installedVersion = runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull() ?: return false
        val updateSemanticVersion = update.version.toSemanticVersionOrNull() ?: return false
        val installedSemanticVersion = installedVersion.toSemanticVersionOrNull(allowSuffix = true)
            ?: return false
        return updateSemanticVersion > installedSemanticVersion
    }

    private fun showUpdateUnlessDismissed(update: AppUpdate) {
        if (callLogPreferences.getDismissedUpdateVersion() != update.version) {
            _availableUpdate.value = update
        }
    }

    private companion object {
        const val PAGE_SIZE = 30
        const val UPDATE_CHECK_INTERVAL_MILLIS = 24 * 60 * 60 * 1_000L
    }
}
