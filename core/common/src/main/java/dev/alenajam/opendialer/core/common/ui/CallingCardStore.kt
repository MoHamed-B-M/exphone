package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "calling_card"
private val KEY_IMAGE_PATH = stringPreferencesKey("image_path")
private val KEY_FONT = stringPreferencesKey("font")
private val KEY_TEXT_COLOR = stringPreferencesKey("text_color")

private val Context.callingCardDataStore by preferencesDataStore(name = DATASTORE_NAME)

/** Persists the calling-card artwork and text style with DataStore. */
object CallingCardStore {

    fun config(context: Context): Flow<CallingCardConfig> {
        val appContext = context.applicationContext
        return appContext.callingCardDataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map(Preferences::toCallingCardConfig)
    }

    suspend fun update(
        context: Context,
        transform: (CallingCardConfig) -> CallingCardConfig,
    ) {
        context.applicationContext.callingCardDataStore.edit { preferences ->
            val updated = transform(preferences.toCallingCardConfig())
            if (updated.imagePath.isNullOrBlank()) {
                preferences.remove(KEY_IMAGE_PATH)
            } else {
                preferences[KEY_IMAGE_PATH] = updated.imagePath.orEmpty()
            }
            preferences[KEY_FONT] = updated.font.name
            preferences[KEY_TEXT_COLOR] = updated.textColor.name
        }
    }
}

private fun Preferences.toCallingCardConfig(): CallingCardConfig = CallingCardConfig(
    imagePath = this[KEY_IMAGE_PATH],
    font = CallingCardFont.fromKey(this[KEY_FONT]),
    textColor = CallingCardTextColor.fromKey(this[KEY_TEXT_COLOR]),
)
