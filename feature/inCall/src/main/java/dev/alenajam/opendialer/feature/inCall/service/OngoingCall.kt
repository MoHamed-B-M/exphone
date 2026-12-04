package dev.alenajam.opendialer.feature.inCall.service

import android.content.Context
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.VideoProfile
import dev.alenajam.opendialer.core.common.CommonUtils
import dev.alenajam.opendialer.core.common.Contact
import dev.alenajam.opendialer.core.common.telecom.PostCallSummary
import dev.alenajam.opendialer.core.common.telecom.toCallAccount
import dev.alenajam.opendialer.feature.inCall.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OngoingCallState(
    val callerNumber: String = "",
    val callerNumberLabel: String = "",
    val callerName: String? = null,
    val callerImageUri: String? = null,
    val callerContactId: Int? = null,
    val startTime: Long = -1,
    val totalTime: Long = 0,
    val state: Int = Call.STATE_NEW,
    val isConference: Boolean = false,
    val isConferenced: Boolean = false,
    val canMerge: Boolean = false,
    val canHold: Boolean = false,
    val canSplit: Boolean = false,
    val isAnonymous: Boolean = false
)

class OngoingCall(
    private val context: Context,
    val call: Call,
    private val onRemoved: (Call) -> Unit,
    val sequence: Long
) {
    private val _state = MutableStateFlow(OngoingCallState())
    val stateFlow: StateFlow<OngoingCallState> = _state.asStateFlow()

    private var lastState = Call.STATE_NEW
    private val missedCallTracker = MissedCallTracker()
    private var resolvedContact: Contact? = null

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, newState: Int) {
            super.onStateChanged(call, newState)
            updateCallState(newState)
        }

        override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: List<Call>) {
            super.onConferenceableCallsChanged(call, conferenceableCalls)
            syncState()
        }

        override fun onParentChanged(call: Call, parent: Call?) {
            super.onParentChanged(call, parent)
            syncState()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            super.onDetailsChanged(call, details)
            syncState()
        }
    }

    init {
        call.registerCallback(callback)
        refreshIdentity()
        updateCallState(call.safeState)
    }

    fun refreshIdentity() {
        val isConf = call.details.hasProperty(Call.Details.PROPERTY_CONFERENCE)
        val handle = call.details.handle
        val isAnon = handle == null
        val isVoicemail = handle?.scheme.equals("voicemail", ignoreCase = true)
        val callerNumber = if (!isConf && !isAnon && !isVoicemail) {
            handle?.schemeSpecificPart ?: ""
        } else {
            ""
        }

        _state.update { state ->
            val identityChanged = state.callerNumber != callerNumber
            state.copy(
                isConference = isConf,
                isAnonymous = isAnon,
                callerName = when {
                    isConf -> context.getString(R.string.conference_call)
                    isVoicemail -> context.getString(R.string.voicemail)
                    !isAnon -> handle?.schemeSpecificPart
                    else -> null
                },
                callerNumber = callerNumber,
                callerNumberLabel = if (identityChanged) "" else state.callerNumberLabel,
                // Details updates arrive after the contact lookup. Only clear the photo and
                // contact id when the call handle actually changed so a resolved contact is
                // preserved.
                callerImageUri = if (identityChanged) null else state.callerImageUri,
                callerContactId = if (identityChanged) null else state.callerContactId
            )
        }
        syncState()
    }

    fun applyContact(contact: Contact?) {
        if (contact == null) return
        resolvedContact = contact
        _state.update {
            it.copy(
                callerName = contact.name,
                callerImageUri = contact.imageUri,
                callerContactId = contact.id,
                callerNumberLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                    context.resources,
                    contact.phoneType,
                    contact.phoneLabel
                ).toString()
            )
        }
    }

    private fun syncState() {
        _state.update {
            it.copy(
                isConferenced = call.parent != null,
                canMerge = call.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) || call.conferenceableCalls.isNotEmpty(),
                canHold = call.safeState == Call.STATE_HOLDING || call.details.can(Call.Details.CAPABILITY_HOLD),
                canSplit = call.details.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE),
                state = call.safeState
            )
        }
    }

    fun tearDown() {
        call.stopDtmfTone()
        call.unregisterCallback(callback)
    }

    private fun updateCallState(state: Int) {
        if (state == lastState) return
        missedCallTracker.onStateChanged(state)

        when (state) {
            Call.STATE_HOLDING -> {
                if (lastState == Call.STATE_ACTIVE) {
                    accumulateActiveTime()
                }
            }
            Call.STATE_DISCONNECTED -> {
                if (lastState == Call.STATE_ACTIVE) {
                    accumulateActiveTime()
                }
                lastState = state
                onRemoved(call)
                OngoingCallHelper.handleDisconnectCause(context, call)
                return
            }
            Call.STATE_ACTIVE -> {
                _state.update { it.copy(startTime = CommonUtils.getCurrentTime()) }
            }
        }
        lastState = state
        syncState()
    }

    private fun accumulateActiveTime() {
        val current = _state.value
        if (current.startTime < 0) return
        val newTotal = current.totalTime + (CommonUtils.getCurrentTime() - current.startTime)
        _state.update { it.copy(totalTime = newTotal, startTime = -1) }
    }

    // Direct access to state for legacy/convenience
    val state: Int get() = _state.value.state
    val callerNumber: String get() = _state.value.callerNumber
    val callerName: String? get() = _state.value.callerName
    val callerNumberLabel: String get() = _state.value.callerNumberLabel
    val callerImageUri: String? get() = _state.value.callerImageUri
    val callerContactId: Int? get() = _state.value.callerContactId
    val isConference: Boolean get() = _state.value.isConference
    val isConferenced: Boolean get() = _state.value.isConferenced
    val startTime: Long get() = _state.value.startTime
    val totalTime: Long get() = _state.value.totalTime
    val shouldNotifyMissedCall: Boolean get() = missedCallTracker.shouldNotify()

    /** Builds the snapshot shown on the home surface after this call disconnects. */
    fun buildPostCallSummary(): PostCallSummary? {
        val current = _state.value
        if (current.isConference) return null
        if (missedCallTracker.wasDeclined()) return null
        if (current.callerNumber.isBlank() && resolvedContact == null) return null
        val isIncoming = missedCallTracker.wasRinging()
        val isMissed = isIncoming && !missedCallTracker.wasAnswered()
        if (!isIncoming && current.totalTime <= 0L) return null
        val account = runCatching {
            call.details.accountHandle?.toCallAccount(context)
        }.getOrNull()
        return PostCallSummary(
            id = sequence,
            number = current.callerNumber.takeIf { it.isNotBlank() },
            name = resolvedContact?.name,
            photoUri = resolvedContact?.imageUri,
            durationMillis = current.totalTime,
            isMissed = isMissed,
            isIncoming = isIncoming,
            account = account,
            isContactSaved = resolvedContact != null,
        )
    }

    fun answer() {
        if (!CallActionPolicy.shouldAnswer(state)) return
        call.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun hangup(message: String? = null) {
        if (CallActionPolicy.shouldReject(state)) {
            missedCallTracker.markLocallyDeclined()
            call.reject(message != null, message)
        } else {
            call.disconnect()
        }
    }

    fun markLocallyDeclined() {
        missedCallTracker.markLocallyDeclined()
    }

    fun hold(hold: Boolean? = null) {
        when (CallActionPolicy.holdAction(state, canBeHeld(), hold)) {
            CallActionPolicy.HoldAction.HOLD -> call.hold()
            CallActionPolicy.HoldAction.UNHOLD -> call.unhold()
            CallActionPolicy.HoldAction.NONE -> Unit
        }
    }

    fun canBeHeld(): Boolean = _state.value.canHold
    fun canBeMerged(): Boolean = _state.value.canMerge

    fun startDtmf(digit: Char) {
        if (!CallActionPolicy.canPlayDtmf(state)) return
        call.stopDtmfTone()
        call.playDtmfTone(digit)
    }

    fun stopDtmf() {
        call.stopDtmfTone()
    }

    fun split() {
        if (!_state.value.canSplit) return
        call.splitFromConference()
    }

    fun merge() {
        if (!_state.value.canMerge) return
        val conferenceableCalls = call.conferenceableCalls
        if (conferenceableCalls.isNotEmpty()) {
            call.conference(conferenceableCalls[0])
        } else if (call.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE)) {
            call.mergeConference()
        }
    }
}
