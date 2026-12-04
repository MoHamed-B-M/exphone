package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "avatar_shape"
private val KEY_SHAPE = stringPreferencesKey("selected_shape")

private val Context.avatarShapeDataStore by preferencesDataStore(name = DATASTORE_NAME)

/**
 * Persists the chosen avatar silhouette with DataStore and exposes it as a reactive flow.
 *
 * The first read falls back to the legacy SharedPreferences value so upgrading users keep the
 * shape they picked before the preference moved to DataStore. [migrateLegacy] writes that value
 * into DataStore once, after which DataStore is the single source of truth.
 */
object AvatarShapeStore {

    fun shape(context: Context): Flow<ContactAvatarShape> {
        val appContext = context.applicationContext
        return appContext.avatarShapeDataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { preferences ->
                preferences[KEY_SHAPE]?.let { ContactAvatarShape.fromKey(it) }
                    ?: legacyAvatarShape(appContext)
            }
    }

    suspend fun setShape(context: Context, shape: ContactAvatarShape) {
        context.applicationContext.avatarShapeDataStore.edit { preferences ->
            preferences[KEY_SHAPE] = shape.key
        }
    }

    /** Copies the legacy SharedPreferences selection into DataStore the first time it is read. */
    suspend fun migrateLegacy(context: Context) {
        val appContext = context.applicationContext
        appContext.avatarShapeDataStore.edit { preferences ->
            if (KEY_SHAPE !in preferences) {
                preferences[KEY_SHAPE] = legacyAvatarShape(appContext).key
            }
        }
    }
}
