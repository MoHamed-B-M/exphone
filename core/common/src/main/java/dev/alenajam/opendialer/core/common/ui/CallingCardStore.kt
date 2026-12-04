package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "calling_card"
private val KEY_ENABLED = booleanPreferencesKey("enabled")
private val KEY_CARDS = stringPreferencesKey("cards")

private val Context.callingCardDataStore by preferencesDataStore(name = DATASTORE_NAME)

/**
 * Persists the calling-card development gate and every per-contact card with DataStore.
 *
 * Cards are stored as a JSON map keyed by [CallingCardKey], so one contact's artwork and text
 * style can never be rendered for a different caller. The single global card from the first
 * iteration has no safe contact to belong to and is intentionally ignored.
 */
object CallingCardStore {
    private val gson = Gson()
    private val cardsType = object : TypeToken<Map<String, StoredCallingCard>>() {}.type

    fun state(context: Context): Flow<CallingCardState> {
        val appContext = context.applicationContext
        return appContext.callingCardDataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map(Preferences::toCallingCardState)
    }

    /** Updates the persistent gate that decides whether cards reach real call screens. */
    suspend fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.callingCardDataStore.edit { preferences ->
            preferences[KEY_ENABLED] = enabled
        }
    }

    /** Reads, transforms, and saves the card saved for [contactKey]. */
    suspend fun updateCard(
        context: Context,
        contactKey: String,
        transform: (CallingCardConfig) -> CallingCardConfig,
    ) {
        if (contactKey.isBlank()) return
        context.applicationContext.callingCardDataStore.edit { preferences ->
            val cards = preferences.readCards().toMutableMap()
            cards[contactKey] = transform(cards[contactKey]?.toConfig() ?: CallingCardConfig()).toStored()
            preferences[KEY_CARDS] = gson.toJson(cards, cardsType)
        }
    }
}

/** JSON-friendly mirror of [CallingCardConfig] that survives preference format changes. */
private data class StoredCallingCard(
    val imagePath: String? = null,
    val font: String? = null,
    val textColor: String? = null,
)

private fun Preferences.toCallingCardState(): CallingCardState = CallingCardState(
    enabled = this[KEY_ENABLED] ?: false,
    cards = readCards().mapValues { (_, stored) -> stored.toConfig() },
)

private fun Preferences.readCards(): Map<String, StoredCallingCard> {
    val json = this[KEY_CARDS]?.takeIf { it.isNotBlank() } ?: return emptyMap()
    return try {
        val cards = Gson().fromJson<Map<String, StoredCallingCard>>(
            json,
            object : TypeToken<Map<String, StoredCallingCard>>() {}.type,
        )
        cards.orEmpty()
    } catch (_: Exception) {
        // A partially written or outdated blob must not break the call UI.
        emptyMap()
    }
}

private fun CallingCardConfig.toStored(): StoredCallingCard = StoredCallingCard(
    imagePath = imagePath,
    font = font.name,
    textColor = textColor.name,
)

private fun StoredCallingCard.toConfig(): CallingCardConfig = CallingCardConfig(
    imagePath = imagePath,
    font = CallingCardFont.fromKey(font),
    textColor = CallingCardTextColor.fromKey(textColor),
)
