package dev.alenajam.opendialer.data.contactsSearch

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone

object SearchContactsDialpadData {
    private val URI: Uri = Phone.CONTENT_URI
    const val MAX_ENTRIES = 20

    private val projection = arrayOf(
        Phone._ID,
        Phone.TYPE,
        Phone.LABEL,
        Phone.NUMBER,
        Phone.CONTACT_ID,
        Phone.DISPLAY_NAME,
        Phone.PHOTO_THUMBNAIL_URI,
        Phone.IS_PRIMARY
    )

    private const val where =
        "${Phone.NUMBER} IS NOT NULL AND ${Phone.DISPLAY_NAME} IS NOT NULL"
    private const val sort = """
            ${Phone.STARRED} DESC,
            ${Phone.IS_SUPER_PRIMARY} DESC,
            ${Phone.DISPLAY_NAME_PRIMARY},
            ${Phone.IS_PRIMARY} DESC
        """

    fun getCursor(contentResolver: ContentResolver): Cursor? = contentResolver.query(
        URI,
        projection,
        where,
        null,
        sort
    )

    fun getData(cursor: Cursor): List<DialerSearchContactEntity> {
        val list = mutableListOf<DialerSearchContactEntity>()
        if (cursor.moveToFirst()) {
            do {
                list.add(
                    DialerSearchContactEntity(
                        dataId = cursor.getLong(cursor.getColumnIndexOrThrow(Phone._ID)),
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(Phone.CONTACT_ID)),
                        name = cursor.getString(cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)),
                        photoUri = cursor.getString(cursor.getColumnIndexOrThrow(Phone.PHOTO_THUMBNAIL_URI))
                            ?.takeIf { it.isNotBlank() },
                        phoneType = cursor.getInt(cursor.getColumnIndexOrThrow(Phone.TYPE)),
                        label = cursor.getString(cursor.getColumnIndexOrThrow(Phone.LABEL)),
                        contactId = cursor.getInt(cursor.getColumnIndexOrThrow(Phone.CONTACT_ID)),
                        number = cursor.getString(cursor.getColumnIndexOrThrow(Phone.NUMBER))
                    )
                )
            } while (cursor.moveToNext())
        }
        return list
    }
}
