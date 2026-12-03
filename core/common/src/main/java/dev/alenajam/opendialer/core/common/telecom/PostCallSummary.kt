package dev.alenajam.opendialer.core.common.telecom

/**
 * Snapshot of a call that just ended, used by the home surface to show a one-tap summary.
 *
 * The summary is published by the in-call service when a call disconnects and read by the
 * call-log screen, so both sides share this immutable model instead of depending on each
 * other's modules.
 */
data class PostCallSummary(
    val id: Long,
    val number: String?,
    val name: String?,
    val photoUri: String?,
    val durationMillis: Long,
    val isMissed: Boolean,
    val isIncoming: Boolean,
    val account: CallAccount?,
    val isContactSaved: Boolean,
)
