package dev.alenajam.opendialer.core.common.telecom

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide holder for the most recent finished call.
 *
 * A single instance is injected into the in-call service (writer) and the call-log screen
 * (reader). Only one summary is kept at a time; a newer finished call replaces the previous one.
 */
@Singleton
class PostCallSummaryStore @Inject constructor() {
    private val _summary = MutableStateFlow<PostCallSummary?>(null)
    val summary: StateFlow<PostCallSummary?> = _summary.asStateFlow()

    fun publish(summary: PostCallSummary) {
        _summary.value = summary
    }

    fun dismiss() {
        _summary.value = null
    }
}
