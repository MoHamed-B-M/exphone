package dev.alenajam.opendialer.feature.inCall.ui

import android.app.Activity
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.alenajam.opendialer.core.common.InCallAppearancePreferences
import dev.alenajam.opendialer.core.common.getActivity
import dev.alenajam.opendialer.core.common.ui.AppProviders
import dev.alenajam.opendialer.core.common.ui.CallBackgroundLayer
import dev.alenajam.opendialer.core.common.ui.CallingCardBackdrop
import dev.alenajam.opendialer.core.common.ui.CallingCardConfig
import dev.alenajam.opendialer.core.common.ui.CallingCardKey
import dev.alenajam.opendialer.core.common.ui.LocalCallingCardState
import dev.alenajam.opendialer.core.common.ui.contactAvatarColorKey
import dev.alenajam.opendialer.core.common.ui.contactAvatarColors
import dev.alenajam.opendialer.core.common.ui.rememberContactGradientPalette
import dev.alenajam.opendialer.core.common.ui.resolveCustomCallBackgroundUri
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InCallScreen(
    viewModel: InCallViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val durationMillis by viewModel.activeCallDuration.collectAsStateWithLifecycle(0L)
    val appearanceState by InCallAppearancePreferences.state.collectAsStateWithLifecycle()

    // Ever-Dialer's answer transition: incoming content settles from 0.97 scale / 0.88 alpha
    // once the ringing call connects, giving a tactile "answered" moment.
    var wasRinging by remember { mutableStateOf(false) }
    var callAnswered by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.status) {
        if (uiState.status == CallStatus.RINGING) wasRinging = true
        if (wasRinging && uiState.status == CallStatus.ACTIVE) callAnswered = true
    }
    val answerProgress by animateFloatAsState(
        targetValue = if (wasRinging && !callAnswered) 0f else 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "call_answer_transition",
    )

    val context = LocalContext.current
    val contactAccent = Color(
        contactAvatarColors(
            contactAvatarColorKey(uiState.callerName, uiState.callerNumber)
        ).background
    )

    val canMerge = uiState.canMerge
    val telecomCanHold = uiState.canHold
    val hasSecondaryCall = uiState.hasSecondaryCall
    val secondaryCallerName = uiState.secondaryCallerName
    val canSwap = hasSecondaryCall
    // Add call uses the telecom-provided capability. It is hidden once a
    // secondary call is present (two independent calls or a conference plus a
    // held call), since the map size check is unreliable for conferences where
    // the parent call inflates the count.
    val canAddCall = uiState.canAddCall && !hasSecondaryCall
    // When two calls are present, Swap replaces Hold in the More panel (they
    // would otherwise both toggle the same primary/secondary state).
    val canHold = telecomCanHold && !canSwap
    // In a conference with a secondary call, splitting a participant would
    // produce three independent calls, so the split affordance is hidden.
    val canManageConference = uiState.canManageConference
    val showSplitInManage = canManageConference && !hasSecondaryCall

    var showManageSheet by remember { mutableStateOf(false) }
    var isControlsExpanded by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val compactHeader = !uiState.isIncoming && (
        isControlsExpanded ||
            uiState.status == CallStatus.DISCONNECTING ||
            uiState.status == CallStatus.DISCONNECTED
        )

    // Dismiss the sheet when there is no longer a conference to manage, so a
    // stale `showManageSheet = true` can't re-open it when a new conference forms.
    LaunchedEffect(canManageConference) {
        if (!canManageConference) showManageSheet = false
    }

    AppProviders {
        val callingCardState = LocalCallingCardState.current
        val callingCardKey = remember(uiState.callerContactId, uiState.callerNumber, context) {
            uiState.callerContactId?.let(CallingCardKey::forContact)
                ?: CallingCardKey.fromNumber(context, uiState.callerNumber)
        }
        // Null while the feature is disabled/undeveloped or when this caller has no saved card,
        // which is the signal to keep the normal call UI untouched.
        val callingCard = callingCardState.cardForCall(callingCardKey)
        val callerPhotoUri = remember(uiState.callerImageUri) {
            uiState.callerImageUri
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        }
        val useContactGradient = (appearanceState.showContactPhoto || appearanceState.useContactImageBlur) &&
            callerPhotoUri != null
        val contactPalette = rememberContactGradientPalette(
            if (useContactGradient) callerPhotoUri else null
        )
        val customBackgroundUri = remember(appearanceState.customBackgroundImagePath) {
            resolveCustomCallBackgroundUri(appearanceState.customBackgroundImagePath)
        }
        val fallbackImageUri = if (contactPalette == null) customBackgroundUri else null
        val hasRenderedImageBackground = remember(
            callingCard,
            uiState.callerImageUri,
            contactPalette,
            fallbackImageUri,
        ) {
            contactPalette != null ||
                fallbackImageUri != null ||
                hasRenderableCallBackground(callingCard, uiState.callerImageUri)
        }
        val hasActiveImageBackground = hasRenderedImageBackground || callingCard != null
        val useLightForeground = hasActiveImageBackground
        val lightSystemBarIcons = if (hasActiveImageBackground) {
            false
        } else {
            MaterialTheme.colorScheme.background.luminance() > 0.5f
        }
        val view = LocalView.current
        if (!view.isInEditMode) {
            DisposableEffect(view, lightSystemBarIcons) {
                val window = (view.context as? Activity)?.window
                val controller = window?.let { WindowCompat.getInsetsController(it, view) }
                val previousStatus = controller?.isAppearanceLightStatusBars
                val previousNav = controller?.isAppearanceLightNavigationBars
                if (controller != null) {
                    controller.isAppearanceLightStatusBars = lightSystemBarIcons
                    controller.isAppearanceLightNavigationBars = lightSystemBarIcons
                }
                onDispose {
                    if (controller != null) {
                        if (previousStatus != null) controller.isAppearanceLightStatusBars = previousStatus
                        if (previousNav != null) controller.isAppearanceLightNavigationBars = previousNav
                    }
                }
            }
        }

        if (showManageSheet && canManageConference) {
            ModalBottomSheet(
                onDismissRequest = { showManageSheet = false },
                sheetState = sheetState
            ) {
                ManageConferenceSheet(
                    participants = uiState.conferenceParticipants,
                    showSplit = showSplitInManage,
                    onSplit = { call -> viewModel.split(call) },
                    onHangup = { call -> viewModel.hangup(call) }
                )
            }
        }

        val colors = MaterialTheme.colorScheme
        val backgroundAccent = remember(colors.primary, contactAccent) {
            if (contactAccent == Color.Unspecified) {
                colors.primary
            } else {
                lerp(colors.primary, contactAccent, 0.18f)
            }
        }
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (callingCard != null) {
                CallingCardBackdrop(
                    config = callingCard,
                    modifier = Modifier.fillMaxSize(),
                    fallbackImageUri = uiState.callerImageUri,
                    blurRadius = appearanceState.sanitizedBlurDp.dp,
                    dimAlpha = appearanceState.sanitizedDimAlpha,
                )
            } else {
                CallBackgroundLayer(
                    imageUri = fallbackImageUri,
                    blurDp = appearanceState.sanitizedBlurDp.dp,
                    dimAlpha = appearanceState.sanitizedDimAlpha,
                    contactPalette = contactPalette,
                    defaultAccent = backgroundAccent,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = lerpFloat(0.97f, 1f, answerProgress)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerpFloat(0.88f, 1f, answerProgress)
                    }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    InCallDetails(
                        callerName = uiState.callerName,
                        callerNumber = uiState.callerNumber,
                        callerNumberLabel = uiState.callerNumberLabel,
                        status = uiState.status,
                        durationMillis = durationMillis,
                        callerImageUri = if (appearanceState.showContactPhoto) {
                            uiState.callerImageUri
                        } else {
                            null
                        },
                        callingCard = callingCard,
                        isConference = canManageConference,
                        showCallerImage = !compactHeader,
                        useCompactCallerText = compactHeader,
                        useLightForeground = useLightForeground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = if (compactHeader) 16.dp else 32.dp)
                    )
                }

                if (hasSecondaryCall && secondaryCallerName != null && !uiState.isIncoming) {
                    SecondaryCallBanner(
                        callerName = secondaryCallerName,
                        modifier = Modifier
                            .statusBarsPadding()
                            .align(Alignment.TopCenter)
                    )
                }

                if (uiState.isIncoming) {
                    IncomingCallControls(
                        onHangup = viewModel::hangup,
                        onAnswer = viewModel::answer,
                        onMessage = { viewModel.hangup(it) },
                        buttonSize = appearanceState.buttonSize,
                        useLightForeground = useLightForeground,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                } else {
                    InCallControls(
                        isMuted = uiState.isMuted,
                        isSpeaker = uiState.isSpeaker,
                        audioRoutes = uiState.audioRoutes,
                        isHolding = uiState.isHolding,
                        canManageConference = canManageConference,
                        canMerge = canMerge,
                        canSwap = canSwap,
                        canHold = canHold,
                        showAddCall = !hasSecondaryCall,
                        canAddCall = canAddCall,
                        controlsEnabled = uiState.status != CallStatus.CONNECTING &&
                            uiState.status != CallStatus.DISCONNECTING &&
                            uiState.status != CallStatus.DISCONNECTED,
                        canHangup = uiState.status != CallStatus.DISCONNECTING &&
                            uiState.status != CallStatus.DISCONNECTED,
                        onHangup = viewModel::hangup,
                        onMute = viewModel::turnMute,
                        onSpeaker = viewModel::turnSpeaker,
                        onAudioRouteSelected = viewModel::selectAudioRoute,
                        onHold = viewModel::hold,
                        onAddCall = { viewModel.addCall(activity = context.getActivity() as Activity) },
                        onMerge = { viewModel.merge() },
                        onSwap = { viewModel.swap() },
                        onManageConference = { showManageSheet = true },
                        onDigitPress = viewModel::startDtmf,
                        onDigitRelease = viewModel::stopDtmf,
                        onExpandedChange = { isControlsExpanded = it },
                        maxHeight = maxHeight * 0.68f,
                        buttonSize = appearanceState.buttonSize,
                        useTransparentBackground = useLightForeground,
                        useLightForeground = useLightForeground,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

private fun hasRenderableCallBackground(
    callingCard: CallingCardConfig?,
    fallbackImageUri: String?,
): Boolean {
    if (callingCard == null) return false
    val customArtwork = callingCard.imagePath
        ?.takeIf { it.isNotBlank() }
        ?.let(::File)
        ?.exists() == true
    if (customArtwork) return true
    return !fallbackImageUri.isNullOrBlank()
}

enum class OpenSection {
    ADDITIONAL_ACTIONS,
    DIALPAD
}
