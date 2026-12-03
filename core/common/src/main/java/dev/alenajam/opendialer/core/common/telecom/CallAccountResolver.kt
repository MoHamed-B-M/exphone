package dev.alenajam.opendialer.core.common.telecom

import android.annotation.SuppressLint
import android.content.Context
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager

/**
 * Resolves a telecom account handle into the shared [CallAccount] model.
 *
 * Both call placement and the post-call summary need the same label, number and SIM slot
 * derivation, so the logic lives here instead of being duplicated per module.
 */
@SuppressLint("MissingPermission")
fun PhoneAccountHandle.toCallAccount(context: Context): CallAccount {
    val telecomManager = context.getSystemService(TelecomManager::class.java)
    val phoneAccount = runCatching { telecomManager?.getPhoneAccount(this) }.getOrNull()
    val subscription = runCatching {
        context.getSystemService(SubscriptionManager::class.java)
            ?.activeSubscriptionInfoList
            ?.firstOrNull { it.subscriptionId.toString() == id }
    }.getOrNull()
    return CallAccount(
        handle = this,
        label = phoneAccount?.label?.toString()
            ?: subscription?.carrierName?.toString()
            ?: "",
        number = phoneAccount?.address?.schemeSpecificPart ?: subscription?.number,
        iconTint = subscription?.iconTint,
        simSlot = subscription?.let { it.simSlotIndex + 1 },
    )
}
