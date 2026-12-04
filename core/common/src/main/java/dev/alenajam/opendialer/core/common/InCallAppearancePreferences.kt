package dev.alenajam.opendialer.core.common

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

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

/** Snapshot of every in-call appearance setting, observed by both settings and call screens. */
data class InCallAppearanceState(
    val buttonSize: InCallButtonSize = InCallButtonSize.MEDIUM,
    val useContactImageBlur: Boolean = false,
    val backgroundImagePath: String? = null,
    val blurRadiusDp: Float = 0f,
    val dimAlpha: Float = 0f,
) {
    val hasCustomBackgroundImage: Boolean get() = !backgroundImagePath.isNullOrBlank()
    val hasImageBackground: Boolean get() = useContactImageBlur || hasCustomBackgroundImage

    /**
     * Resolves the image the call UI should render. Contact photos take priority so the
     * caller's own picture wins when both sources are configured.
     */
    fun resolveBackgroundImageUri(callerImageUri: String?): Uri? {
        if (useContactImageBlur && !callerImageUri.isNullOrBlank()) {
            return runCatching { Uri.parse(callerImageUri) }.getOrNull()
        }
        if (hasCustomBackgroundImage) {
            return runCatching {
                val file = File(backgroundImagePath.orEmpty())
                if (file.exists()) Uri.fromFile(file) else null
            }.getOrNull()
        }
        return null
    }
}

/**
 * Reactive source of truth for in-call appearance.
 *
 * Preferences stay in [SharedPreferences] for compatibility, but are exposed as a [StateFlow]
 * so a call UI launched directly by `InCallService` always observes the latest saved values,
 * even when the process was started without going through `MainActivity`.
 */
object InCallAppearancePreferences {
    private val mutableState = MutableStateFlow(InCallAppearanceState())
    val state: StateFlow<InCallAppearanceState> = mutableState.asStateFlow()

    private val lock = Any()
    private var appContext: Context? = null
    private var listening = false
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> publish() }

    /** Registers the preference listener and loads the current values. Safe to call repeatedly. */
    @JvmStatic
    fun initialize(context: Context) {
        val applicationContext = context.applicationContext
        synchronized(lock) {
            if (!listening) {
                appContext = applicationContext
                SharedPreferenceHelper.getSharedPreferences(applicationContext)
                    .registerOnSharedPreferenceChangeListener(listener)
                listening = true
            }
            publish()
        }
    }

    /** Persists a complete snapshot in one edit and publishes it back to all collectors. */
    fun update(context: Context, transform: (InCallAppearanceState) -> InCallAppearanceState) {
        initialize(context)
        val updated = transform(mutableState.value)
        SharedPreferenceHelper.setInCallAppearance(context, updated)
        publish()
    }

    private fun publish() {
        val context = synchronized(lock) { appContext } ?: return
        mutableState.value = InCallAppearanceState(
            buttonSize = SharedPreferenceHelper.getInCallButtonSize(context),
            useContactImageBlur = SharedPreferenceHelper.isInCallBackgroundUseContactImage(context),
            backgroundImagePath = SharedPreferenceHelper.getInCallBackgroundImagePath(context),
            blurRadiusDp = SharedPreferenceHelper.getInCallBackgroundBlur(context),
            dimAlpha = SharedPreferenceHelper.getInCallBackgroundDim(context),
        )
    }
}
