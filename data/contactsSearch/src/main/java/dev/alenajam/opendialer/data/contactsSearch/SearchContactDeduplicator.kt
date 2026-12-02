package dev.alenajam.opendialer.data.contactsSearch

import android.content.Context
import dev.alenajam.opendialer.core.common.phone.PhoneNumbers

internal object SearchContactDeduplicator {
    fun deduplicate(
        context: Context,
        contacts: List<DialerSearchContactEntity>,
        region: String = PhoneNumbers.region(context),
    ): List<DialerSearchContactEntity> =
        contacts.distinctBy { contact ->
            contact.contactId to PhoneNumbers.matchKey(context, contact.number, region)
        }
}
