package dev.alenajam.opendialer.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import dev.alenajam.opendialer.core.common.ContactsHelper
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.data.calls.BlockedNumbersData
import javax.inject.Inject

/**
 * Screens incoming calls against the user's local block and spam lists, plus the optional
 * "block unknown callers" rule. Only fast local lookups run here so the telecom stack gets
 * an answer well inside its response window.
 */
@AndroidEntryPoint
class CallScreeningServiceImpl : CallScreeningService() {
    @Inject
    lateinit var callScreeningPreferences: CallScreeningPreferences

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
        val blocked = isBlocked(number) || callScreeningPreferences.isSpam(number)
        val unknown = !blocked && shouldBlockUnknownCaller(number)

        val response = if (blocked || unknown) {
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSilenceCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build()
        } else {
            CallResponse.Builder().build()
        }

        runCatching { respondToCall(callDetails, response) }
            .onFailure { Log.w(TAG, "Unable to respond to screened call", it) }
    }

    private fun isBlocked(number: String?): Boolean {
        if (number.isNullOrBlank()) return false
        if (callScreeningPreferences.isBlocked(number)) return true
        return runCatching { BlockedNumbersData.isBlocked(this, number) }.getOrDefault(false)
    }

    private fun shouldBlockUnknownCaller(number: String?): Boolean {
        if (!callScreeningPreferences.isBlockUnknownCallersEnabled()) return false
        // Without contacts access every number looks unknown, so do not block anything.
        if (!PermissionUtils.hasContactsPermission(this)) return false
        if (number.isNullOrBlank()) return true
        return ContactsHelper.getContactByPhoneNumber(this, number) == null
    }

    private companion object {
        const val TAG = "CallScreeningService"
    }
}
