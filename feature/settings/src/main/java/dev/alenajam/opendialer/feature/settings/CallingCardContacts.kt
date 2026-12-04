package dev.alenajam.opendialer.feature.settings

import android.content.Context
import android.provider.ContactsContract
import java.util.LinkedHashMap

/** One phone number the calling-card editor can assign a card to. */
data class CallingCardContact(
    val id: Int,
    val name: String,
    val number: String,
    val photoUri: String?,
)

/**
 * Reads contacts that have a dialable phone number for the calling-card picker.
 *
 * Entries without a number cannot be matched on the call screen and are dropped. The caller is
 * responsible for checking [dev.alenajam.opendialer.core.common.PermissionUtils.hasSearchPermission]
 * first; a query failure returns an empty list instead of crashing the editor.
 */
fun loadCallingCardContacts(context: Context): List<CallingCardContact> {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
    )
    val contacts = LinkedHashMap<Int, CallingCardContact>()
    runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex =
                cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numberIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIndex =
                cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)

            while (cursor.moveToNext()) {
                val id = cursor.getInt(idIndex)
                val number = cursor.getString(numberIndex)?.trim().orEmpty()
                if (id <= 0 || number.isEmpty() || contacts.containsKey(id)) continue
                val name = cursor.getString(nameIndex)?.trim().orEmpty()
                contacts[id] = CallingCardContact(
                    id = id,
                    name = name.ifEmpty { number },
                    number = number,
                    photoUri = cursor.getString(photoIndex),
                )
            }
        }
    }
    return contacts.values.toList()
}
