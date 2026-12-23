package dev.alenajam.opendialer.core.common

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val DATASTORE_NAME = "in_call_appearance"
private val KEY_BUTTON_SIZE = stringPreferencesKey("in_call_button_size")
private val KEY_BACKGROUND_BLUR_DP = floatPreferencesKey("in_call_background_blur_dp")
private val KEY_BACKGROUND_DIM_ALPHA = floatPreferencesKey("in_call_background_dim_alpha")
private val KEY_SHOW_CONTACT_PHOTO = booleanPreferencesKey("in_call_show_contact_photo")
private val KEY_USE_CONTACT_IMAGE_BLUR = booleanPreferencesKey("in_call_use_contact_image_blur")
private val KEY_CUSTOM_BACKGROUND_IMAGE_PATH = stringPreferencesKey("in_call_custom_background_image_path")

private val Context.inCallAppearanceDataStore by preferencesDataStore(name = DATASTORE_NAME)

/**
 * Call-control scale shared by the settings preview and the real call screens.
 *
 * Values are layout tokens, not user-visible labels; screens provide translated labels.
 */
enum class InCallButtonSize(
    val circularButtonSize: Dp,
    val iconSize: Dp,
    val labelSpacing: Dp,
    val groupSpacing: Dp,
    val pillButtonHeight: Dp,
) {
    SMALL(
        circularButtonSize = 52.dp,
        iconSize = 22.dp,
        labelSpacing = 6.dp,
        groupSpacing = 10.dp,
        pillButtonHeight = 52.dp,
    ),
    MEDIUM(
        circularButtonSize = 64.dp,
        iconSize = 28.dp,
        labelSpacing = 8.dp,
        groupSpacing = 16.dp,
        pillButtonHeight = 64.dp,
    ),
    LARGE(
        circularButtonSize = 76.dp,
        iconSize = 32.dp,
        labelSpacing = 10.dp,
        groupSpacing = 20.dp,
        pillButtonHeight = 76.dp,
    );

    companion object {
        fun fromStoredValue(value: String?): InCallButtonSize =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

/** Snapshot of the in-call appearance settings, observed by both settings and call screens. */
@Immutable
data class InCallAppearanceState(
    val buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    val backgroundBlurDp: Float = DEFAULT_BACKGROUND_BLUR_DP,
    val backgroundDimAlpha: Float = DEFAULT_BACKGROUND_DIM_ALPHA,
    val showContactPhoto: Boolean = true,
    val useContactImageBlur: Boolean = false,
    val customBackgroundImagePath: String? = null,
) {
    val sanitizedBlurDp: Float
        get() = backgroundBlurDp.coerceIn(MIN_BACKGROUND_BLUR_DP, MAX_BACKGROUND_BLUR_DP)

    val sanitizedDimAlpha: Float
        get() = backgroundDimAlpha.coerceIn(MIN_BACKGROUND_DIM_ALPHA, MAX_BACKGROUND_DIM_ALPHA)

    companion object {
        const val MIN_BACKGROUND_BLUR_DP = 0f
        const val MAX_BACKGROUND_BLUR_DP = 32f
        const val DEFAULT_BACKGROUND_BLUR_DP = 12f

        const val MIN_BACKGROUND_DIM_ALPHA = 0f
        const val MAX_BACKGROUND_DIM_ALPHA = 0.8f
        const val DEFAULT_BACKGROUND_DIM_ALPHA = 0.35f
    }
}

/**
 * Reactive DataStore-backed source of truth for in-call layout, blur, dimming, and photo display.
 *
 * Exposes a [StateFlow] so a call UI launched directly by `InCallService` always observes the
 * latest saved values, even when the process started without going through `MainActivity`.
 */
object InCallAppearancePreferences {
    private val mutableState = MutableStateFlow(InCallAppearanceState())
    val state: StateFlow<InCallAppearanceState> = mutableState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private var initialized = false

    /** Starts collecting DataStore updates and migrates the legacy button-size preference once. */
    @JvmStatic
    fun initialize(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
        }
        scope.launch {
            migrateLegacyIfNeeded(appContext)
            appContext.inCallAppearanceDataStore.data
                .catch { error ->
                    if (error is IOException) emit(emptyPreferences()) else throw error
                }
                .map { preferences -> preferences.toState(appContext) }
                .collect { updated ->
                    mutableState.value = updated
                }
        }
    }

    /**
     * Optimistically publishes the transformed state so sliders stay responsive, then persists
     * the full snapshot in a single DataStore transaction.
     */
    fun update(context: Context, transform: (InCallAppearanceState) -> InCallAppearanceState) {
        val appContext = context.applicationContext
        initialize(appContext)
        val updated = transform(mutableState.value).sanitized()
        mutableState.value = updated
        scope.launch {
            persist(appContext, updated)
        }
    }

    /** Persists a transformed snapshot synchronously on the caller's coroutine. */
    suspend fun updateAsync(
        context: Context,
        transform: (InCallAppearanceState) -> InCallAppearanceState,
    ) {
        val appContext = context.applicationContext
        initialize(appContext)
        val updated = transform(mutableState.value).sanitized()
        mutableState.value = updated
        persist(appContext, updated)
    }

    private suspend fun migrateLegacyIfNeeded(context: Context) {
        context.inCallAppearanceDataStore.edit { preferences ->
            if (KEY_BUTTON_SIZE !in preferences) {
                preferences[KEY_BUTTON_SIZE] = SharedPreferenceHelper.getInCallButtonSize(context).name
            }
        }
    }

    private suspend fun persist(context: Context, state: InCallAppearanceState) {
        context.inCallAppearanceDataStore.edit { preferences ->
            preferences[KEY_BUTTON_SIZE] = state.buttonSize.name
            preferences[KEY_BACKGROUND_BLUR_DP] = state.sanitizedBlurDp
            preferences[KEY_BACKGROUND_DIM_ALPHA] = state.sanitizedDimAlpha
            preferences[KEY_SHOW_CONTACT_PHOTO] = state.showContactPhoto
            preferences[KEY_USE_CONTACT_IMAGE_BLUR] = state.useContactImageBlur
            val customPath = state.customBackgroundImagePath?.takeIf { it.isNotBlank() }
            if (customPath != null) {
                preferences[KEY_CUSTOM_BACKGROUND_IMAGE_PATH] = customPath
            } else {
                preferences.remove(KEY_CUSTOM_BACKGROUND_IMAGE_PATH)
            }
        }
        SharedPreferenceHelper.setInCallButtonSize(context, state.buttonSize)
    }

    private fun Preferences.toState(context: Context): InCallAppearanceState =
        InCallAppearanceState(
            buttonSize = this[KEY_BUTTON_SIZE]
                ?.let(InCallButtonSize::fromStoredValue)
                ?: SharedPreferenceHelper.getInCallButtonSize(context),
            backgroundBlurDp = this[KEY_BACKGROUND_BLUR_DP]
                ?: InCallAppearanceState.DEFAULT_BACKGROUND_BLUR_DP,
            backgroundDimAlpha = this[KEY_BACKGROUND_DIM_ALPHA]
                ?: InCallAppearanceState.DEFAULT_BACKGROUND_DIM_ALPHA,
            showContactPhoto = this[KEY_SHOW_CONTACT_PHOTO] ?: true,
            useContactImageBlur = this[KEY_USE_CONTACT_IMAGE_BLUR] ?: false,
            customBackgroundImagePath = this[KEY_CUSTOM_BACKGROUND_IMAGE_PATH]
                ?.takeIf { it.isNotBlank() },
        ).sanitized()

    private fun InCallAppearanceState.sanitized(): InCallAppearanceState = copy(
        backgroundBlurDp = sanitizedBlurDp,
        backgroundDimAlpha = sanitizedDimAlpha,
        customBackgroundImagePath = customBackgroundImagePath?.takeIf { it.isNotBlank() },
    )
}
