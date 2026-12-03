package dev.alenajam.opendialer.feature.calls.widget

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccount
import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint
import dev.alenajam.opendialer.core.common.telecom.CallPlacementRepository
import dev.alenajam.opendialer.core.common.telecom.CallPlacementResult
import javax.inject.Inject

/**
 * Invisible trampoline behind the favorites widget.
 *
 * Widget taps land here instead of a raw `ACTION_CALL` so the remembered-SIM rules from call
 * placement apply. When the user still has to pick a SIM or grant calling permission we hand off
 * to the in-app dialer with the number prefilled instead of guessing.
 */
@AndroidEntryPoint
class SpeedDialCallActivity : ComponentActivity() {
    @Inject
    lateinit var callPlacementRepository: CallPlacementRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val number = intent?.getStringExtra(EXTRA_NUMBER)?.trim().orEmpty()
        if (number.isBlank()) {
            finish()
            return
        }

        val placed = runCatching { callPlacementRepository.placeCall(number) }
            .getOrNull() == CallPlacementResult.Placed
        if (!placed) openDialer(number)
        finish()
    }

    private fun openDialer(number: String) {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null),
        )
            .setPackage(packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
    }

    companion object {
        const val EXTRA_NUMBER = "dev.alenajam.opendialer.extra.SPEED_DIAL_NUMBER"
    }
}
