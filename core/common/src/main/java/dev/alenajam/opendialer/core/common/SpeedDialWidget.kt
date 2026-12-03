package dev.alenajam.opendialer.core.common

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Bridge used by code that does not depend on the widget module to ask the home-screen
 * favorites widget to refresh. The receiver lives in the calls feature; the explicit
 * component keeps the broadcast working under Android's implicit-broadcast restrictions.
 */
object SpeedDialWidget {
    const val ACTION_REFRESH = "dev.alenajam.opendialer.action.REFRESH_SPEED_DIAL"
    const val RECEIVER_CLASS =
        "dev.alenajam.opendialer.feature.calls.widget.FavoritesSpeedDialWidgetReceiver"

    fun requestRefresh(context: Context) {
        runCatching {
            context.sendBroadcast(
                Intent(ACTION_REFRESH).setComponent(
                    ComponentName(context.packageName, RECEIVER_CLASS)
                )
            )
        }
    }
}
