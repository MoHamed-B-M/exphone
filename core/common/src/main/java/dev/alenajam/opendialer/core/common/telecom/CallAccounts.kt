package dev.alenajam.opendialer.core.common.telecom

/**
 * Finds the account that handled a historical call from the phone-account handle stored in the
 * call log. The component name is only compared when the call log provides it, so accounts from
 * providers that leave it empty still resolve by id.
 */
fun List<CallAccount>.findForCall(componentName: String?, id: String?): CallAccount? {
    if (id.isNullOrBlank()) return null
    return firstOrNull { account ->
        account.handle.id == id &&
            (componentName.isNullOrBlank() ||
                account.handle.componentName.flattenToString() == componentName)
    }
}
