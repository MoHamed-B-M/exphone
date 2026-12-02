package dev.alenajam.opendialer.data.contactsSearch

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import dev.alenajam.opendialer.core.aosp.SmartDialNameMatcher
import dev.alenajam.opendialer.core.common.phone.PhoneNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory index of contact phone entries used by the dialpad search.
 *
 * Names are converted to their dialpad digit representation once, when the index is built, so a
 * keystroke only filters lightweight strings instead of querying [ContactsContract] and
 * normalizing every display name again. The index is invalidated by a [ContentObserver] and rebuilt
 * lazily on the IO dispatcher the next time it is needed.
 */
@Singleton
class ContactSearchIndex
@Inject constructor(private val app: Application) {
    private val lock = Any()

    @Volatile
    private var cached: List<IndexedContact>? = null

    @Volatile
    private var generation = 0

    @Volatile
    private var observing = false

    suspend fun search(query: String): List<DialerSearchContactEntity> =
        withContext(Dispatchers.IO) {
            registerObservers()
            val contacts = entries()
            if (query.isBlank()) {
                return@withContext contacts
                    .take(SearchContactsDialpadData.MAX_ENTRIES)
                    .map(IndexedContact::contact)
            }

            val nameMatcher = SmartDialNameMatcher(query)
            val digitQuery = query.takeIf { value -> value.all(Char::isDigit) }
            val results = ArrayList<DialerSearchContactEntity>(
                minOf(contacts.size, SearchContactsDialpadData.MAX_ENTRIES)
            )

            for (indexed in contacts) {
                val mayMatch = indexed.nameMayMatch(query) ||
                    (digitQuery != null && indexed.numberDigits.contains(digitQuery))
                if (!mayMatch) continue

                val nameMatches = nameMatcher.matches(app, indexed.contact.name)
                val numberMatches =
                    nameMatcher.matchesNumber(app, indexed.contact.number, query) != null
                if (nameMatches || numberMatches) {
                    results.add(indexed.contact)
                    if (results.size == SearchContactsDialpadData.MAX_ENTRIES) break
                }
            }

            results
        }

    private fun entries(): List<IndexedContact> {
        cached?.let { return it }
        synchronized(lock) {
            cached?.let { return it }
            val snapshotGeneration = generation
            val loaded = load()
            if (snapshotGeneration == generation) {
                cached = loaded
            }
            return loaded
        }
    }

    private fun load(): List<IndexedContact> {
        val region = PhoneNumbers.region(app)
        val rows = SearchContactsDialpadData.getCursor(app.contentResolver)?.use { cursor ->
            SearchContactsDialpadData.getData(cursor)
        }.orEmpty()

        val seen = HashSet<Pair<Int, String>>(rows.size)
        val indexed = ArrayList<IndexedContact>(rows.size)
        for (contact in rows) {
            val dedupeKey = contact.contactId to PhoneNumbers.matchKey(app, contact.number, region)
            if (!seen.add(dedupeKey)) continue

            indexed.add(
                IndexedContact(
                    contact = contact,
                    dialpadName = SmartDialNameMatcher.getDialpadDigits(app, contact.name),
                    numberDigits = SmartDialNameMatcher.normalizeNumber(app, contact.number),
                )
            )
        }
        return indexed
    }

    private fun registerObservers() {
        if (observing) return
        synchronized(lock) {
            if (observing) return

            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) = invalidate()
            }
            app.contentResolver.registerContentObserver(Phone.CONTENT_URI, true, observer)
            app.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                observer,
            )
            observing = true
        }
    }

    private fun invalidate() {
        generation++
        cached = null
    }

    private data class IndexedContact(
        val contact: DialerSearchContactEntity,
        /** Dialpad digits for the display name, with spaces marking token boundaries. */
        val dialpadName: String,
        /** Dialable digits of the phone number, without formatting characters. */
        val numberDigits: String,
    ) {
        /**
         * Cheap superset check for [SmartDialNameMatcher.matches]. Every character of the query
         * must appear in order starting at the beginning of a name token.
         */
        fun nameMayMatch(query: String): Boolean {
            if (query.isEmpty()) return true

            for (start in dialpadName.indices) {
                val isTokenStart = dialpadName[start] != ' ' &&
                    (start == 0 || dialpadName[start - 1] == ' ')
                if (!isTokenStart) continue

                var queryIndex = 0
                var index = start
                while (index < dialpadName.length && queryIndex < query.length) {
                    if (dialpadName[index] == query[queryIndex]) queryIndex++
                    index++
                }
                if (queryIndex == query.length) return true
            }
            return false
        }
    }
}
