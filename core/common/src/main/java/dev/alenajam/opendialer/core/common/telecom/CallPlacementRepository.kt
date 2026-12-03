package dev.alenajam.opendialer.core.common.telecom

import android.telecom.PhoneAccountHandle

data class CallAccount(
    val handle: PhoneAccountHandle,
    val label: String,
    val number: String?,
    val iconTint: Int?,
    /** One-based SIM slot when the account comes from a subscription; `null` for other accounts. */
    val simSlot: Int? = null,
)

sealed interface CallPlacementResult {
    data object Placed : CallPlacementResult
    data object PermissionRequired : CallPlacementResult
    data object Unavailable : CallPlacementResult
    data class AccountSelectionRequired(
        val accounts: List<CallAccount>,
        val rememberedAccount: CallAccount? = null,
        val rememberAlwaysUse: Boolean = false,
    ) : CallPlacementResult
}

interface CallPlacementRepository {
    fun placeCall(number: String, account: CallAccount? = null): CallPlacementResult

    fun placeVoicemailCall(account: CallAccount? = null): CallPlacementResult

    /**
     * Records the SIM chosen for [number]. When [alwaysUse] is true the choice is pinned so
     * later calls keep using it even if another SIM is used for the same number.
     */
    fun rememberAccount(
        number: String,
        account: CallAccount,
        alwaysUse: Boolean = false,
    ) = Unit

    /** Accounts currently capable of placing calls, used by the chooser and SIM badges. */
    fun availableCallAccounts(): List<CallAccount> = emptyList()
}
