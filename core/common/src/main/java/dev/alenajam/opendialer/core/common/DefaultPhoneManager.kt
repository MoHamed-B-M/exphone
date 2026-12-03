package dev.alenajam.opendialer.core.common

import android.content.Intent

interface DefaultPhoneManager {
    fun isDefaultDialer(): Boolean
    fun createRequestDefaultDialerIntent(): Intent?

    /** Whether this device supports the call-screening role and it is held by this app. */
    fun isCallScreeningRoleHeld(): Boolean

    /** Intent that asks the user to grant the call-screening role, or null when unavailable. */
    fun createRequestCallScreeningRoleIntent(): Intent?
}
