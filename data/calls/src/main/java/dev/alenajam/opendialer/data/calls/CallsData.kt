package dev.alenajam.opendialer.data.calls

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CallLog.Calls
import android.telephony.PhoneNumberUtils
import android.util.Log
import dev.alenajam.opendialer.core.common.phone.PhoneNumbers

object CallsData {
    private val TAG = CallsData::class.simpleName

    /**
     * Includes carrier-provided visual voicemail when the app holds the default dialer
     * voicemail role. Other installations continue to read the regular call log.
     */
    fun getUri(context: Context): Uri = if (
        context.checkSelfPermission(Manifest.permission.READ_VOICEMAIL) == PackageManager.PERMISSION_GRANTED
    ) {
        Calls.CONTENT_URI_WITH_VOICEMAIL
    } else {
        Calls.CONTENT_URI
    }

    private val projection = arrayOf(
        Calls._ID,
        Calls.NUMBER,
        Calls.CACHED_NORMALIZED_NUMBER,
        Calls.CACHED_NAME,
        Calls.DATE,
        Calls.DURATION,
        Calls.TYPE,
        Calls.NEW,
        Calls.CACHED_PHOTO_URI,
        Calls.COUNTRY_ISO,
        Calls.CACHED_NUMBER_LABEL,
        Calls.CACHED_PHOTO_ID,
        Calls.GEOCODED_LOCATION,
        Calls.CACHED_FORMATTED_NUMBER,
        Calls.CACHED_LOOKUP_URI,
        Calls.POST_DIAL_DIGITS,
        Calls.CACHED_MATCHED_NUMBER,
        Calls.CACHED_NUMBER_TYPE,
        Calls.PHONE_ACCOUNT_COMPONENT_NAME,
        Calls.PHONE_ACCOUNT_ID
    )

    /** Filter out blocked calls and non-video Duo calls. */
    private val baseSelection = """
            ${Calls.TYPE} != ${Calls.BLOCKED_TYPE}
            AND (
                ${Calls.PHONE_ACCOUNT_COMPONENT_NAME} IS NULL
                OR ${Calls.PHONE_ACCOUNT_COMPONENT_NAME} NOT LIKE 'com.google.android.apps.tachyon%'
                OR ${Calls.FEATURES} & ${Calls.FEATURES_VIDEO} == ${Calls.FEATURES_VIDEO}
            )
        """.trimIndent()

    private fun getSelection(filter: CallLogFilter): String = when (filter) {
        CallLogFilter.ALL -> baseSelection
        CallLogFilter.MISSED -> """
            $baseSelection
            AND (${Calls.TYPE} = ${Calls.MISSED_TYPE} OR ${Calls.TYPE} = ${Calls.REJECTED_TYPE})
        """.trimIndent()
        CallLogFilter.CONTACTS -> """
            $baseSelection
            AND ${Calls.CACHED_NAME} IS NOT NULL
            AND ${Calls.CACHED_NAME} != ''
        """.trimIndent()
    }

    /**
     * Reads a single window of the call log. Both the limit and offset parameters are
     * part of the public CallLog contract and are resolved by the system provider.
     */
    fun getPageCursor(
        contentResolver: ContentResolver,
        uri: Uri,
        filter: CallLogFilter,
        limit: Int,
        offset: Int,
    ): Cursor? = contentResolver.query(
        uri
            .buildUpon()
            .appendQueryParameter(Calls.LIMIT_PARAM_KEY, limit.toString())
            .appendQueryParameter(Calls.OFFSET_PARAM_KEY, offset.toString())
            .build(),
        projection,
        getSelection(filter),
        null,
        Calls.DEFAULT_SORT_ORDER
    )

    fun getData(
        cursor: Cursor,
        voicemailNumbers: Set<String> = emptySet(),
        contactPhoneTypes: ContactPhoneTypes = ContactPhoneTypes.Empty,
    ): List<DialerCallEntity> {
        val start = System.currentTimeMillis()

        val list = mutableListOf<DialerCallEntity>()
        if (cursor.moveToFirst()) {
            do {
                val number = cursor.getString(cursor.getColumnIndexOrThrow(Calls.NUMBER))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(Calls.TYPE))
                val phoneType = contactPhoneTypes.findForNumber(number)
                list.add(
                    DialerCallEntity(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(Calls._ID)),
                        number = number,
                        name = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_NAME)),
                        date = cursor.getLong(cursor.getColumnIndexOrThrow(Calls.DATE)),
                        duration = cursor.getLong(cursor.getColumnIndexOrThrow(Calls.DURATION)),
                        type = type,
                        isNew = cursor.getInt(cursor.getColumnIndexOrThrow(Calls.NEW)),
                        photoUri = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_PHOTO_URI))
                            ?.takeIf { it.isNotBlank() },
                        countryIso = cursor.getString(cursor.getColumnIndexOrThrow(Calls.COUNTRY_ISO)),
                        label = phoneType?.label
                            ?: cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_NUMBER_LABEL)),
                        photoId = cursor.getLong(cursor.getColumnIndexOrThrow(Calls.CACHED_PHOTO_ID)),
                        geoDescription = cursor.getString(cursor.getColumnIndexOrThrow(Calls.GEOCODED_LOCATION)),
                        formattedNumber = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_FORMATTED_NUMBER)),
                        normalizedNumber = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_NORMALIZED_NUMBER)),
                        lookupUri = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_LOOKUP_URI)),
                        postDialDigits = cursor.getString(cursor.getColumnIndexOrThrow(Calls.POST_DIAL_DIGITS)),
                        matchedNumber = cursor.getString(cursor.getColumnIndexOrThrow(Calls.CACHED_MATCHED_NUMBER)),
                        numberType = phoneType?.type
                            ?: cursor.getInt(cursor.getColumnIndexOrThrow(Calls.CACHED_NUMBER_TYPE)),
                        isVoicemailNumber = type == Calls.OUTGOING_TYPE && voicemailNumbers.any {
                            PhoneNumberUtils.compare(number, it)
                        },
                        phoneAccountComponentName = cursor.getString(
                            cursor.getColumnIndexOrThrow(Calls.PHONE_ACCOUNT_COMPONENT_NAME)
                        ),
                        phoneAccountId = cursor.getString(
                            cursor.getColumnIndexOrThrow(Calls.PHONE_ACCOUNT_ID)
                        ),
                    )
                )
            } while (cursor.moveToNext())
        }

        val time = (System.currentTimeMillis() - start) / 1000f
        Log.d(TAG, "Call log query time: $time seconds")
        return list
    }

    fun getCallIdsByNumber(context: Context, uri: Uri, number: String): List<Int> {
        val normalizedNumber = PhoneNumberUtils.normalizeNumber(number)
        val suffix = normalizedNumber.takeLast(MATCH_SUFFIX_LENGTH)
        val selection = buildString {
            append("(")
            append(baseSelection)
            append(") AND (")
            append("${Calls.NUMBER} = ?")
            append(" OR ${Calls.CACHED_MATCHED_NUMBER} = ?")
            append(" OR ${Calls.CACHED_NORMALIZED_NUMBER} = ?")
            if (suffix.length == MATCH_SUFFIX_LENGTH) {
                append(" OR ${Calls.NUMBER} LIKE ?")
                append(" OR ${Calls.CACHED_NORMALIZED_NUMBER} LIKE ?")
            }
            append(")")
        }
        val selectionArgs = buildList {
            add(number)
            add(number)
            add(normalizedNumber)
            if (suffix.length == MATCH_SUFFIX_LENGTH) {
                add("%$suffix")
                add("%$suffix")
            }
        }.toTypedArray()

        val ids = mutableListOf<Int>()
        context.contentResolver.query(
            uri,
            arrayOf(Calls._ID, Calls.NUMBER),
            selection,
            selectionArgs,
            Calls.DEFAULT_SORT_ORDER,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(Calls._ID)
            val numberIndex = cursor.getColumnIndexOrThrow(Calls.NUMBER)
            while (cursor.moveToNext()) {
                val candidate = cursor.getString(numberIndex)
                if (PhoneNumbers.sameNumber(context, candidate, number)) {
                    ids.add(cursor.getInt(idIndex))
                }
            }
        }
        return ids
    }

    fun getLastOutgoingNumber(contentResolver: ContentResolver, uri: Uri): String? =
        contentResolver.query(
            uri.buildUpon()
                .appendQueryParameter(Calls.LIMIT_PARAM_KEY, "1")
                .build(),
            arrayOf(Calls.NUMBER),
            "${baseSelection} AND ${Calls.TYPE} = ${Calls.OUTGOING_TYPE}" +
                " AND ${Calls.NUMBER} IS NOT NULL",
            null,
            Calls.DEFAULT_SORT_ORDER,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(Calls.NUMBER))
                    ?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        }

    fun delete(contentResolver: ContentResolver, id: Int): Int {
        return contentResolver.delete(
            Calls.CONTENT_URI,
            "${Calls._ID} = ?",
            arrayOf(id.toString())
        )
    }

    private const val MATCH_SUFFIX_LENGTH = 7
}
