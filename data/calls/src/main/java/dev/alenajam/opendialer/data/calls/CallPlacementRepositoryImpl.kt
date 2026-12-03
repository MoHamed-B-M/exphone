package dev.alenajam.opendialer.data.calls

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.telecom.CallAccount
import dev.alenajam.opendialer.core.common.telecom.CallPlacementRepository
import dev.alenajam.opendialer.core.common.telecom.CallPlacementResult
import dev.alenajam.opendialer.core.common.telecom.SimPreferenceStore
import dev.alenajam.opendialer.core.common.telecom.findForCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallPlacementRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val simPreferenceStore: SimPreferenceStore,
) : CallPlacementRepository {
    @SuppressLint("MissingPermission")
    override fun placeCall(number: String, account: CallAccount?): CallPlacementResult =
        place(
            address = Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null),
            selectedAccount = account,
            preferenceNumber = number,
        )

    @SuppressLint("MissingPermission")
    override fun placeVoicemailCall(account: CallAccount?): CallPlacementResult =
        place(
            address = Uri.fromParts("voicemail", "", null),
            selectedAccount = account,
            preferenceNumber = null,
        )

    override fun rememberAccount(number: String, account: CallAccount, alwaysUse: Boolean) {
        simPreferenceStore.remember(number, account, alwaysUse = alwaysUse)
    }

    override fun availableCallAccounts(): List<CallAccount> {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: return emptyList()
        return accountsFor(telecomManager)
    }

    @SuppressLint("MissingPermission")
    private fun place(
        address: Uri,
        selectedAccount: CallAccount?,
        preferenceNumber: String?,
    ): CallPlacementResult {
        if (!PermissionUtils.hasMakeCallPermission(context)) {
            return CallPlacementResult.PermissionRequired
        }

        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: return CallPlacementResult.Unavailable
        val accounts = accountsFor(telecomManager)
        if (accounts.isEmpty()) return CallPlacementResult.Unavailable

        val preference = preferenceNumber?.let(simPreferenceStore::get)
        val rememberedAccount = preference?.let { saved ->
            accounts.findForCall(saved.accountComponentName, saved.accountId)
        }
        val pinned = preference?.alwaysUse == true
        val defaultAccount = telecomManager
            .getDefaultOutgoingPhoneAccount(address.scheme)
            ?.let { handle ->
                accounts.firstOrNull { it.handle == handle }
                    ?: handle.toCallAccount(telecomManager)
            }

        // A remembered SIM is used directly only when the user pinned it or it is the only
        // option. Otherwise the chooser opens with that SIM preselected, so an unpinned memory
        // never silently overrides the user's choice. The global default fills in when there is
        // no per-number memory at all.
        val chosenAccount = when {
            selectedAccount != null -> selectedAccount
            rememberedAccount != null && (pinned || accounts.size == 1) -> rememberedAccount
            rememberedAccount != null -> null
            defaultAccount != null -> defaultAccount
            accounts.size == 1 -> accounts.single()
            else -> null
        }
        if (chosenAccount != null) {
            telecomManager.placeCall(address, chosenAccount.handle.extras())
            val persistsChoice = selectedAccount != null ||
                (rememberedAccount != null && pinned)
            if (preferenceNumber != null && persistsChoice) {
                simPreferenceStore.remember(
                    number = preferenceNumber,
                    account = chosenAccount,
                    alwaysUse = pinned,
                )
            }
            return CallPlacementResult.Placed
        }

        return CallPlacementResult.AccountSelectionRequired(
            accounts = accounts,
            rememberedAccount = rememberedAccount,
            rememberAlwaysUse = pinned,
        )
    }

    @SuppressLint("MissingPermission")
    private fun accountsFor(telecomManager: TelecomManager): List<CallAccount> {
        if (!PermissionUtils.hasMakeCallPermission(context)) return emptyList()

        return runCatching {
            telecomManager.callCapablePhoneAccounts.map { handle ->
                handle.toCallAccount(telecomManager)
            }
        }.getOrDefault(emptyList())
    }

    private fun PhoneAccountHandle.extras(): Bundle = Bundle().apply {
        putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, this@extras)
    }

    @SuppressLint("MissingPermission")
    private fun PhoneAccountHandle.toCallAccount(
        telecomManager: TelecomManager,
    ): CallAccount {
        val phoneAccount = runCatching { telecomManager.getPhoneAccount(this) }.getOrNull()
        val subscription = context.getSystemService(SubscriptionManager::class.java)
            ?.activeSubscriptionInfoList
            ?.firstOrNull { it.subscriptionId.toString() == id }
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
}
